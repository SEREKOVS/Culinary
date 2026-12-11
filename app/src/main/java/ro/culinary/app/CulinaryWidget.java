package ro.culinary.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;
import org.json.*;
import java.util.*;

/** Home screen widget. Uses a validated local plan snapshot, never generates meals or calls the network. */
public class CulinaryWidget extends AppWidgetProvider {
 static final String SNAPSHOT="widgetMenuSnapshotV1", MIDNIGHT="ro.culinary.app.WIDGET_MIDNIGHT";
 static final int[] ROWS={R.id.widget_row0,R.id.widget_row1,R.id.widget_row2,R.id.widget_row3};
 static final int[] LABELS={R.id.widget_label0,R.id.widget_label1,R.id.widget_label2,R.id.widget_label3};
 static final int[] TITLES={R.id.widget_title0,R.id.widget_title1,R.id.widget_title2,R.id.widget_title3};
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("culinary",Context.MODE_PRIVATE);}
 static ComponentName component(Context c){return new ComponentName(c,CulinaryWidget.class);}
 static int[] widgetIds(Context c){return AppWidgetManager.getInstance(c).getAppWidgetIds(component(c));}
 static void refresh(Context c){
  try{AppWidgetManager manager=AppWidgetManager.getInstance(c);int[] ids=widgetIds(c);for(int id:ids)manager.updateAppWidget(id,views(c,id));schedule(c,ids.length>0);}
  catch(RuntimeException e){android.util.Log.w("CulinaryWidget","Widget refresh",e);}
 }
 static PendingIntent midnight(Context c){Intent i=new Intent(c,CulinaryWidget.class).setAction(MIDNIGHT);return PendingIntent.getBroadcast(c,71,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static void schedule(Context c,boolean active){
  AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);PendingIntent p=midnight(c);am.cancel(p);if(active)am.set(AlarmManager.RTC,WidgetMath.nextMidnight(System.currentTimeMillis()),p);
 }
 static PendingIntent open(Context c,int widgetId,String target,int tab,int slot,String recipe,String date){
  Intent i=new Intent(c,MainActivity.class).setAction("ro.culinary.app.WIDGET_OPEN").setData(Uri.parse("culinary://widget/"+widgetId+"/"+target)).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("reminderTab",tab).putExtra("widgetToday",true);
  if(recipe!=null)i.putExtra("reminderRecipe",recipe).putExtra("widgetSlot",slot).putExtra("widgetDate",date);
  return PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }
 static RemoteViews views(Context c,int id){
  RemoteViews rv=new RemoteViews(c.getPackageName(),R.layout.culinary_widget);
  SharedPreferences p=prefs(c);long now=System.currentTimeMillis();String date=WidgetMath.date(now);String display=new java.text.SimpleDateFormat("EEEE, d MMMM",Locale.forLanguageTag("ro-RO")).format(new Date(now));
  rv.setTextViewText(R.id.widget_date,display);
  rv.setOnClickPendingIntent(R.id.widget_header,open(c,id,"menu",2,-1,null,date));rv.setOnClickPendingIntent(R.id.widget_menu,open(c,id,"menu",2,-1,null,date));rv.setOnClickPendingIntent(R.id.widget_shopping,open(c,id,"shopping",3,-1,null,date));rv.setOnClickPendingIntent(R.id.widget_pantry,open(c,id,"pantry",5,-1,null,date));rv.setOnClickPendingIntent(R.id.widget_message,open(c,id,"menu",2,-1,null,date));
  for(int i=0;i<4;i++){rv.setViewVisibility(ROWS[i],View.GONE);rv.setOnClickPendingIntent(ROWS[i],open(c,id,"meal"+i,2,-1,null,date));}
  String message="Deschide Culinary pentru a configura meniul.";boolean show=false;
  try{
   if(p.getBoolean("onboarding_v6",false)){
    long start=p.getLong("planStartDate",0);int days=p.getInt("days",7),meals=p.getInt("mealsPerDay",4);String raw=p.getString("manualPlan","[]");int day=WidgetMath.dayIndex(start,now,days);
    if(day<0)message="Nu ai un meniu planificat pentru astăzi.";
    else{
     JSONObject snapshot=new JSONObject(p.getString(SNAPSHOT,"{}"));JSONArray slots=new JSONArray(raw),names=snapshot.optJSONArray("titles");
     if((meals!=3&&meals!=4)||slots.length()!=days*meals||names==null||names.length()!=slots.length()||!raw.equals(snapshot.optString("slots"))||snapshot.optLong("start")!=start||snapshot.optInt("meals")!=meals||!p.getString("planKey","").equals(snapshot.optString("key")))message="Deschide Culinary pentru a actualiza meniul.";
     else{
      String[] labels=meals==3?new String[]{"Mic dejun","Prânz","Cină"}:new String[]{"Mic dejun","Gustare","Prânz","Cină"};Set<String> cooked=p.getStringSet("cookedSlotsV1",Collections.emptySet());boolean hasMeal=false;
      for(int m=0;m<meals;m++){int slot=WidgetMath.slot(day,m,meals,slots.length());if(slot<0)continue;String recipe=slots.isNull(slot)?null:slots.optString(slot,null),title=names.isNull(slot)?"":names.optString(slot,"");boolean done=recipe!=null&&cooked.contains(slot+":"+recipe);
       if(recipe!=null&&!title.isEmpty())hasMeal=true;rv.setViewVisibility(ROWS[m],View.VISIBLE);rv.setTextViewText(LABELS[m],labels[m]);rv.setTextViewText(TITLES[m],recipe==null||title.isEmpty()?"Neplanificată":(done?"✓ ":"")+title);rv.setTextColor(TITLES[m],done?0xff65746a:0xff173e30);rv.setOnClickPendingIntent(ROWS[m],open(c,id,"meal"+m,2,slot,recipe==null||title.isEmpty()?null:recipe,date));}
      show=hasMeal;if(!hasMeal){for(int i=0;i<4;i++)rv.setViewVisibility(ROWS[i],View.GONE);message="Nu sunt mese disponibile pentru astăzi.";}
     }
    }
   }
  }catch(Exception e){for(int i=0;i<4;i++)rv.setViewVisibility(ROWS[i],View.GONE);message="Deschide Culinary pentru a actualiza meniul.";}
  rv.setTextViewText(R.id.widget_message,message);rv.setViewVisibility(R.id.widget_message,show?View.GONE:View.VISIBLE);return rv;
 }
 @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){refresh(c);}
 @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager manager,int id,Bundle options){refresh(c);}
 @Override public void onDisabled(Context c){schedule(c,false);}
 @Override public void onReceive(Context c,Intent i){super.onReceive(c,i);String action=i.getAction();if(MIDNIGHT.equals(action)||Intent.ACTION_BOOT_COMPLETED.equals(action)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)||Intent.ACTION_DATE_CHANGED.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||Intent.ACTION_TIMEZONE_CHANGED.equals(action))refresh(c);}
}
