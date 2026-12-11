package ro.culinary.app;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.net.Uri;
import org.json.*;
import java.util.*;

/** Local, opt-in reminders. No network, exact-alarm permission or repeating push. */
public class CulinaryReminders extends BroadcastReceiver {
 static final String DAILY="ro.culinary.app.DAILY", EVENING="ro.culinary.app.EVENING", SHOP="ro.culinary.app.SHOP", TIMER="ro.culinary.app.TIMER", EXPIRY="ro.culinary.app.EXPIRY";
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("culinary",Context.MODE_PRIVATE);}
 static boolean permitted(Context c){return (Build.VERSION.SDK_INT<33||c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")==android.content.pm.PackageManager.PERMISSION_GRANTED)&&((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).areNotificationsEnabled();}
 static void channels(Context c){if(Build.VERSION.SDK_INT>=26){NotificationManager nm=c.getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("culinary_meals","Meniuri și cumpărături",NotificationManager.IMPORTANCE_DEFAULT));nm.createNotificationChannel(new NotificationChannel("culinary_cooking","Temporizatoare de gătit",NotificationManager.IMPORTANCE_HIGH));}}
 static PendingIntent alarm(Context c,String action,String recipe){Intent i=new Intent(c,CulinaryReminders.class).setAction(action);if(recipe!=null)i.setData(Uri.parse("culinary://timer/"+recipe)).putExtra("recipe",recipe);return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static void schedule(Context c,String action,int hour,int minute,boolean enabled){
  AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);PendingIntent p=alarm(c,action,null);am.cancel(p);if(!enabled||!permitted(c))return;
  Calendar next=Calendar.getInstance();next.set(Calendar.HOUR_OF_DAY,hour);next.set(Calendar.MINUTE,minute);next.set(Calendar.SECOND,0);next.set(Calendar.MILLISECOND,0);if(next.getTimeInMillis()<=System.currentTimeMillis())next.add(Calendar.DATE,1);
  am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next.getTimeInMillis(),p);
 }
 static void reschedule(Context c){channels(c);SharedPreferences p=prefs(c);boolean active=p.getBoolean("onboarding_v6",false);schedule(c,DAILY,8,0,active&&p.getBoolean("notifyDaily",false));schedule(c,EVENING,19,0,active&&p.getBoolean("notifyEvening",false));schedule(c,SHOP,10,0,active&&p.getBoolean("notifyShopping",false));schedule(c,EXPIRY,11,0,active&&p.getBoolean("notifyExpiry",false));}
 static void scheduleTimer(Context c,String id,long deadline){AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);PendingIntent p=alarm(c,TIMER,id);am.cancel(p);if(deadline>0)am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,Math.max(System.currentTimeMillis()+100,deadline),p);}
 static int planDay(SharedPreferences p,int offset){long stamp=p.getLong("planStartDate",0);if(stamp<=0)return -1;Calendar start=Calendar.getInstance(),target=Calendar.getInstance();start.setTimeInMillis(stamp);target.add(Calendar.DATE,offset);for(int i=0;i<Math.min(14,p.getInt("days",7));i++){if(start.get(Calendar.YEAR)==target.get(Calendar.YEAR)&&start.get(Calendar.DAY_OF_YEAR)==target.get(Calendar.DAY_OF_YEAR))return i;start.add(Calendar.DATE,1);}return -1;}
 static int mealCount(SharedPreferences p,int day){if(day<0)return 0;try{JSONArray a=new JSONArray(p.getString("manualPlan","[]"));int n=p.getInt("mealsPerDay",4);if(n!=3&&n!=4)return 0;int count=0;for(int i=day*n;i<Math.min(a.length(),(day+1)*n);i++)if(!a.isNull(i)&&!p.getStringSet("cookedSlotsV1",Collections.emptySet()).contains(i+":"+a.optString(i)))count++;return count;}catch(Exception e){return 0;}}
 static synchronized void expiryDigest(Context c,boolean system){
  SharedPreferences p=prefs(c);if(!p.getBoolean("onboarding_v6",false))return;String today=PantryMath.today(),soon=PantryMath.plusDays(System.currentTimeMillis(),3);Set<String> active=new HashSet<>();try{JSONArray a=new JSONArray(p.getString("pantryLotsV1","[]"));for(int i=0;i<a.length();i++){JSONObject l=a.optJSONObject(i);if(l==null)continue;String date=l.optString("expiry");if(PantryMath.validDate(date)&&date.compareTo(today)>=0&&date.compareTo(soon)<=0&&l.optDouble("quantity",0)>0)active.add(l.optString("id")+":"+date);}}catch(Exception ignored){return;}String seenKey=system?"expirySystemSeen":"expiryInboxSeen";Set<String> seen=new HashSet<>(p.getStringSet(seenKey,Collections.emptySet()));seen.retainAll(active);Set<String> fresh=new HashSet<>(active);fresh.removeAll(seen);if(fresh.isEmpty()){p.edit().putStringSet(seenKey,seen).apply();return;}String day=dateKey(),dedup=system?"expirySystemDay":"expiryInboxDay";if(day.equals(p.getString(dedup,"")))return;if(system&&(!p.getBoolean("notifyExpiry",false)||!permitted(c)))return;String title=active.size()==1?"Un ingredient expiră curând":"Ai ingrediente care expiră curând";String body="Verifică "+active.size()+" loturi din frigider și alege ce poți găti.";p.edit().putStringSet(seenKey,active).putString(dedup,day).apply();inbox(c,"Frigider",title,body,"expiry:"+day,5,-1);if(system)post(c,"culinary_meals",title,body,104,5,-1,null);
 }
 static String dateKey(){return new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(new Date());}
 static String category(String message){String m=message.toLowerCase(Locale.ROOT);if(m.contains("temporizator")||m.contains("rețet")&&m.contains("terminat"))return "Gătit";if(m.contains("cumpărături")||m.contains("bugetul estimat"))return "Cumpărături";if(m.contains("meniul")&&(m.contains("generat")||m.contains("restaurat")||m.contains("planificat")||m.contains("vezi meniul")||m.contains("pregătit")))return "Meniu";if(m.contains("masa a fost actualizată"))return "Meniu";return "";}
 static synchronized void inbox(Context c,String category,String title,String detail,String key,int destination,int day){
  SharedPreferences p=prefs(c);try{JSONArray old=new JSONArray(p.getString("localNotificationsV1","[]")),next=new JSONArray();for(int i=0;i<old.length();i++){JSONObject item=old.optJSONObject(i);if(item!=null&&key.equals(item.optString("key")))return;}
   next.put(new JSONObject().put("category",category).put("message",title).put("detail",detail).put("key",key).put("destination",destination).put("day",day).put("time",System.currentTimeMillis()).put("read",false));
   for(int i=0;i<old.length()&&next.length()<40;i++){JSONObject item=old.optJSONObject(i);if(item!=null)next.put(item);}p.edit().putString("localNotificationsV1",next.toString()).apply();
  }catch(Exception e){android.util.Log.w("Culinary","Inbox",e);}
 }
 static void post(Context c,String channel,String title,String body,int id,int tab,int day,String recipe){
  if(!permitted(c))return;channels(c);Intent intent=new Intent(c,MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("reminderTab",tab).putExtra("reminderDay",day);if(recipe!=null)intent.putExtra("reminderRecipe",recipe);
  PendingIntent pi=PendingIntent.getActivity(c,id,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification.Builder builder=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,channel):new Notification.Builder(c);
  builder.setSmallIcon(R.drawable.ic_notification).setContentTitle(title).setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body)).setContentIntent(pi).setAutoCancel(true).setOnlyAlertOnce(true).setColor(0xff174b38);if(Build.VERSION.SDK_INT<26)builder.setPriority(channel.equals("culinary_cooking")?Notification.PRIORITY_HIGH:Notification.PRIORITY_DEFAULT);((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(id,builder.build());
 }
 static synchronized boolean finishTimer(Context c,String recipe){
  SharedPreferences p=prefs(c);String key="cook_"+recipe+"_deadline";long end=p.getLong(key,0);if(end==0||end>System.currentTimeMillis())return false;
  p.edit().remove(key).putLong("cook_"+recipe+"_completedAt",end).apply();inbox(c,"Gătit","Temporizatorul s-a încheiat","Verifică preparatul și continuă rețeta când ești gata.","timer:"+recipe+":"+end,1,-1);
  if(p.getBoolean("notifyTimer",false))post(c,"culinary_cooking","Temporizatorul s-a încheiat","Verifică preparatul și continuă rețeta.",1000+(recipe.hashCode()&0x3fffffff),1,-1,recipe);return true;
 }
 @Override public void onReceive(Context c,Intent intent){
  String action=intent.getAction();SharedPreferences p=prefs(c);if(action==null)return;
  if(TIMER.equals(action)){String id=intent.getStringExtra("recipe");if(id!=null){long end=p.getLong("cook_"+id+"_deadline",0);if(end>System.currentTimeMillis())scheduleTimer(c,id,end);else finishTimer(c,id);}return;}
  if(EXPIRY.equals(action)){schedule(c,EXPIRY,11,0,p.getBoolean("notifyExpiry",false)&&p.getBoolean("onboarding_v6",false));int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);if(hour>=11&&hour<=14)expiryDigest(c,true);return;}
  if(!DAILY.equals(action)&&!EVENING.equals(action)&&!SHOP.equals(action)){reschedule(c);for(String key:p.getAll().keySet())if(key.startsWith("cook_")&&key.endsWith("_deadline")){long end=p.getLong(key,0);if(end>0)scheduleTimer(c,key.substring(5,key.length()-9),end);}return;}
  boolean evening=EVENING.equals(action),shopping=SHOP.equals(action);
  schedule(c,action,evening?19:shopping?10:8,0,p.getBoolean(evening?"notifyEvening":shopping?"notifyShopping":"notifyDaily",false)&&p.getBoolean("onboarding_v6",false));
  if(!p.getBoolean("onboarding_v6",false)||!p.getBoolean(evening?"notifyEvening":shopping?"notifyShopping":"notifyDaily",false)||!permitted(c))return;
  Calendar now=Calendar.getInstance();int hour=now.get(Calendar.HOUR_OF_DAY);if(evening?hour<19||hour>21:shopping?hour<10||hour>14:hour<8||hour>12)return;
  int day=planDay(p,evening?1:0),count=mealCount(p,day);if(count==0)return;
  String date=dateKey(),dedup="sent_"+action;if(date.equals(p.getString(dedup,"")))return;
  if(shopping){if(!p.getBoolean("reminderBasketPending",false)||p.getString("manualPlan","").equals(p.getString("lastShoppingPlanNotified","")))return;p.edit().putString("lastShoppingPlanNotified",p.getString("manualPlan","")).apply();}
  Calendar target=Calendar.getInstance();if(evening)target.add(Calendar.DATE,1);String weekday=new java.text.SimpleDateFormat("EEEE",Locale.forLanguageTag("ro-RO")).format(target.getTime());
  String title=shopping?"Lista ta de cumpărături este pregătită":evening?"Vezi meniul pentru mâine":"Vezi meniul pentru "+weekday;
  String body=shopping?"Verifică ingredientele rămase pentru planul activ.":count+" "+(count==1?"masă planificată":"mese planificate")+(evening?" pentru mâine.":" pentru azi.");
  p.edit().putString(dedup,date).apply();inbox(c,shopping?"Cumpărături":"Meniu",title,body,action+":"+date,shopping?3:2,day);post(c,"culinary_meals",title,body,shopping?103:evening?102:101,shopping?3:2,day,null);
 }
}
