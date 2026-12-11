package ro.culinary.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;

public class MainActivity extends Activity {
 static final int CREAM=0xfffaf9f5, WHITE=0xffffffff, GREEN=0xff174b38, DARK=0xff173e30, MUTED=0xff65746a, SOFT=0xffedf2eb, LINE=0xffe3e8e1;
 final String[] tabs={"Acasă","Descoperă","Planul meu","Cumpărături","Profil"};
 String[] mealKeys={"mic_dejun","gustare","pranz","cina"};
 String[] mealLabels={"Mic dejun","Gustare","Prânz","Cină"};
 final LinkedHashMap<String,JSONObject> ingredients=new LinkedHashMap<>(), cuisines=new LinkedHashMap<>(), recipes=new LinkedHashMap<>();
 final ArrayList<String> stores=new ArrayList<>(), plan=new ArrayList<>();
 final LinkedHashSet<String> selected=new LinkedHashSet<>(), favorites=new LinkedHashSet<>(), checked=new LinkedHashSet<>();
 SharedPreferences prefs;
 LinearLayout root, body;
 int mealsPerDay=4;
 int tab=0, people=2, days=7, budget=250, store=0, revision=0, onboarding=0, dayIndex=0, tasteIndex=0;
 boolean setupDone=false;
 String goal="balanced",diet="all";
 int cookLimit=0,repeatMode=0;
 int age=0,heightCm=0,weightKg=0,targetKcal=0,targetProtein=0,activityLevel=0;
 String profileSex="";
 boolean adultProfile=false;
 final LinkedHashSet<String> equipment=new LinkedHashSet<>(Arrays.asList("stove","oven","blender"));
 final LinkedHashSet<String> preferredIngredients=new LinkedHashSet<>(),excludedIngredients=new LinkedHashSet<>();
 JSONObject equipmentData=new JSONObject();
 final ArrayList<JSONObject> priceRecords=new ArrayList<>();
 JSONObject manualPrices=new JSONObject();
 boolean showMoreCuisines=false;
 ScrollView setupScroll;int displayedSetupStep=-1;
 final LinkedHashSet<String> avoid=new LinkedHashSet<>();
 final LinkedHashSet<String> priorities=new LinkedHashSet<>();
 JSONObject activeRecipe=null;
 final Set<String> preparedIngredients=new HashSet<>();
 String exploreMeal="all",exploreFood="all";
 final LinkedHashSet<String> exploreCuisines=new LinkedHashSet<>();
 int exploreLimit=30;
 JSONObject recipeSources=new JSONObject();
 int detailTab=0,cookIndex=0,detailPeople=2;
 boolean cooking=false;
 final LinkedHashSet<String> liked=new LinkedHashSet<>(), skipped=new LinkedHashSet<>();
 final ArrayList<String> tasteDeck=new ArrayList<>();
 JSONObject photoCredits=new JSONObject(), detailedRecipes=new JSONObject(), nutritionData=new JSONObject();
 final android.util.LruCache<String,android.graphics.Bitmap> photos=new android.util.LruCache<>(12*1024*1024){@Override protected int sizeOf(String k,android.graphics.Bitmap v){return v.getByteCount();}};
 boolean demo=false, onlyFavorites=false;
 String query="";
 String[] planSlots=new String[0];
 private final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
 private boolean busy=false;
 private TextView notificationButton;
 private boolean pantryOpen=false, pantryIdeas=false;
 private boolean compareOpen=false;
 private boolean financeOpen=false;
 private void publishWidgetPlan(){
  try{JSONArray slots=new JSONArray(),titles=new JSONArray();for(String id:planSlots){slots.put(id==null?JSONObject.NULL:id);JSONObject recipe=id==null?null:recipes.get(id);titles.put(recipe==null?JSONObject.NULL:recipe.optString("title"));}
   if(setupDone&&slots.length()==days*mealsPerDay&&slots.toString().equals(prefs.getString("manualPlan","[]"))){JSONObject snap=new JSONObject().put("slots",slots.toString()).put("titles",titles).put("start",prefs.getLong("planStartDate",0)).put("meals",mealsPerDay).put("key",prefs.getString("planKey",""));prefs.edit().putString(CulinaryWidget.SNAPSHOT,snap.toString()).apply();}
   else prefs.edit().remove(CulinaryWidget.SNAPSHOT).apply();
  }catch(Exception e){android.util.Log.w("CulinaryWidget","Snapshot unavailable",e);}CulinaryWidget.refresh(this);
 }
 private void widgetSettings(){
  LinearLayout w=col();note(w,"Meniul de astăzi, direct pe ecranul principal. Apasă o masă pentru rețetă sau folosește scurtăturile către meniu, cumpărături și frigider.");LinearLayout preview=card(w);preview.setBackground(bg(SOFT,18,false));preview.addView(text("Culinary · Meniul zilei",18,GREEN,true));gap(preview,6);note(preview,"Mic dejun · Prânz · Cină");note(preview,"Meniu    Cumpărături    Frigider");note(w,"Widgetul este local și afișează meniul salvat. Actualizarea în fundal poate fi întârziată de Android. Nu sunt necesare notificări sau internet.");
  if(android.os.Build.VERSION.SDK_INT>=26){android.appwidget.AppWidgetManager manager=android.appwidget.AppWidgetManager.getInstance(this);if(manager.isRequestPinAppWidgetSupported())button(w,"Adaugă pe ecranul principal",true,()->{boolean requested=manager.requestPinAppWidget(new android.content.ComponentName(this,CulinaryWidget.class),null,null);if(!requested)notifyUser("Launcherul nu a acceptat cererea de widget");});}
  note(w,"Alternativ: ține apăsat pe o zonă liberă a ecranului principal, alege Widgeturi, caută Culinary și poziționează widgetul.");button(w,"Actualizează widgeturile",false,()->{publishWidgetPlan();notifyUser("Meniul a fost actualizat pentru widgeturile adăugate");});sheet("Widget Culinary",w);
 }

 private int financeMode=2,financeOffset=0,financeStoreFilter=-1;
 private static final String RECEIPT_KEY="financeReceiptsV1", MONTHLY_KEY="financeMonthlyBudgetBani";
 private static final int EXPORT_FINANCE=829;
 private String pendingFinanceCsv=null;
 private JSONArray receipts(){try{return new JSONArray(prefs.getString(RECEIPT_KEY,"[]"));}catch(Exception e){return new JSONArray();}}
 private void validateReceipts(String raw)throws JSONException{
  JSONArray arr=new JSONArray(raw);if(arr.length()>500)throw new JSONException("Prea multe bonuri");Set<String> ids=new HashSet<>();for(int i=0;i<arr.length();i++){JSONObject h=arr.getJSONObject(i);String id=h.getString("id"),ref=h.optString("reference",""),shop=h.getString("store");long time=h.getLong("time"),paid=h.getLong("paidBani");if(!id.matches("[A-Za-z0-9_-]{1,80}")||!ids.add(id)||!(stores.contains(shop)||shop.equals("Alt magazin"))||time<=0||time>System.currentTimeMillis()+86400000L||paid<0||paid>100000000||ref.length()>80)throw new JSONException("Bon invalid");}
 }
 private static class SpendEntry {
  String id,store,ref;long time,paid;boolean transfer;
  SpendEntry(JSONObject o,boolean transfer){id=o.optString("id");store=o.optString("store");ref=o.optString("reference","");time=o.optLong("time");paid=o.optLong("paidBani",-1);this.transfer=transfer;}
 }
 private ArrayList<SpendEntry> spendEntries(){
  ArrayList<SpendEntry> all=new ArrayList<>();JSONArray p=purchases(),r=receipts();for(int i=0;i<p.length();i++){JSONObject o=p.optJSONObject(i);if(o!=null)all.add(new SpendEntry(o,true));}for(int i=0;i<r.length();i++){JSONObject o=r.optJSONObject(i);if(o!=null)all.add(new SpendEntry(o,false));}all.sort(Comparator.comparingLong((SpendEntry e)->e.time).reversed());return all;
 }
 private void openFinance(){storeViewPosition();financeOpen=true;financeMode=2;financeOffset=0;financeStoreFilter=-1;compareOpen=false;compareStore=-1;pantryOpen=false;pantryIdeas=false;notificationsOpen=false;restoreScroll=false;render();}
 private void closeFinance(){financeOpen=false;restoreScroll=true;render();}
 private Calendar financeStart(){return FinanceMath.shift(FinanceMath.start(System.currentTimeMillis(),financeMode),financeMode,financeOffset);}
 private String financeDate(long t,String pattern){return new java.text.SimpleDateFormat(pattern,Locale.forLanguageTag("ro-RO")).format(new Date(t));}
 private ArrayList<String> financeStores(){ArrayList<String> a=new ArrayList<>(stores);a.add("Alt magazin");return a;}
 private boolean financeMatches(SpendEntry e,long start,long end){return FinanceMath.contains(e.time,start,end)&&(financeStoreFilter<0||financeStores().get(financeStoreFilter).equals(e.store));}
 private void financePage(){
  LinearLayout top=row();top.addView(action("‹",false,this::closeFinance),new LinearLayout.LayoutParams(dp(44),dp(44)));gapHorizontal(top,10);top.addView(text("Buget și cheltuieli",24,DARK,true),new LinearLayout.LayoutParams(0,-2,1));body.addView(top);gap(body,6);subtitle(body,"Sumele introduse de tine, separate de estimările pentru meniuri.");
  LinearLayout filters=row();String[] labels={"Zi","Săptămână","Lună"};for(int i=0;i<3;i++){final int mode=i;filters.addView(action(labels[i],financeMode==i,()->{financeMode=mode;financeOffset=0;render();}),new LinearLayout.LayoutParams(0,-2,1));if(i<2)gapHorizontal(filters,5);}body.addView(filters);gap(body,8);
  Calendar first=financeStart(),end=FinanceMath.shift(first,financeMode,1),last=(Calendar)end.clone();last.add(Calendar.DATE,-1);long from=first.getTimeInMillis(),until=end.getTimeInMillis();
  String period=financeMode==2?financeDate(from,"MMMM yyyy"):financeMode==0?financeDate(from,"dd MMM yyyy"):financeDate(from,"dd MMM")+" – "+financeDate(last.getTimeInMillis(),"dd MMM yyyy");
  LinearLayout nav=row();nav.addView(action("‹",false,()->{if(financeOffset> -120){financeOffset--;render();}}),new LinearLayout.LayoutParams(dp(42),dp(42)));nav.addView(centered(period,15,DARK,true),new LinearLayout.LayoutParams(0,-2,1));TextView next=action("›",false,()->{if(financeOffset<0){financeOffset++;render();}});next.setEnabled(financeOffset<0);next.setAlpha(financeOffset<0?1f:.35f);nav.addView(next,new LinearLayout.LayoutParams(dp(42),dp(42)));body.addView(nav);gap(body,10);
  ArrayList<SpendEntry> all=spendEntries(),shown=new ArrayList<>();FinanceMath.Total totals=new FinanceMath.Total(),wholeMonth=new FinanceMath.Total();for(SpendEntry e:all){if(financeMatches(e,from,until)){shown.add(e);totals.add(e.paid);}if(FinanceMath.contains(e.time,from,until))wholeMonth.add(e.paid);}
  LinearLayout hero=card(body);hero.setBackground(bg(GREEN,22,false));hero.addView(text("CHELTUIELI ÎNREGISTRATE",11,0xffd5e4d8,true));gap(hero,8);hero.addView(text(totals.known==0?"—":money(totals.cents),32,WHITE,true));gap(hero,5);hero.addView(text(totals.known+" sume cunoscute · "+totals.unknown+" fără sumă",13,0xffd5e4d8,false));if(totals.unknown>0)note(hero,"Total parțial: completează sumele lipsă.");if(financeStoreFilter>=0)hero.addView(text(financeStores().get(financeStoreFilter),12,WHITE,true));
  if(financeMode==2){long limit=prefs.getLong(MONTHLY_KEY,0);LinearLayout budgetCard=card(body);budgetCard.addView(text("Buget alimentar lunar",18,GREEN,true));gap(budgetCard,8);if(limit>0){long remaining=limit-wholeMonth.cents;budgetCard.addView(text((remaining>=0?"Rămân ":"Depășire: ")+money(Math.abs(remaining)),23,DARK,true));note(budgetCard,"Țintă "+money(limit)+" · cheltuieli înregistrate la toate magazinele "+money(wholeMonth.cents));ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(1000);bar.setProgress((int)Math.min(1000,wholeMonth.cents*1000.0/limit));bar.setProgressTintList(android.content.res.ColorStateList.valueOf(remaining>=0?GREEN:0xff9a412d));budgetCard.addView(bar,new LinearLayout.LayoutParams(-1,dp(7)));if(wholeMonth.unknown>0)note(budgetCard,"Buget rămas orientativ: există cumpărături fără sumă.");}else note(budgetCard,"Setează o țintă lunară distinctă de bugetul meniului.");button(budgetCard,limit>0?"Modifică bugetul lunar":"Setează bugetul lunar",false,this::editMonthlyBudget);note(budgetCard,"Ținta actuală se aplică și lunilor afișate anterior; nu este un istoric al bugetelor.");}
  LinearLayout actions=card(body);button(actions,"+ Adaugă bon manual",true,()->receiptEditor(null));button(actions,"Filtrează după magazin",false,this::financeFilter);button(actions,"Exportă raport CSV",false,()->exportFinance(shown,period));note(actions,"Dacă ai transferat deja produsele, editează suma din tranzacția existentă, nu adăuga același bon.");
  LinearLayout graph=card(body);graph.addView(text(financeMode==0?"Cheltuieli pe intervale orare":"Evoluția cheltuielilor",18,DARK,true));gap(graph,10);drawFinanceChart(graph,shown,first,end);note(graph,"Apasă o bară pentru totalul intervalului. Sumele necunoscute nu intră în grafic.");
  LinearLayout shops=card(body);shops.addView(text("Pe supermarket",18,DARK,true));gap(shops,10);TreeMap<String,FinanceMath.Total> byStore=new TreeMap<>();for(SpendEntry e:shown)byStore.computeIfAbsent(e.store,k->new FinanceMath.Total()).add(e.paid);ArrayList<String> ordered=new ArrayList<>(byStore.keySet());ordered.sort(Comparator.comparingLong((String k)->byStore.get(k).cents).reversed());if(ordered.isEmpty())note(shops,"Nu există tranzacții în perioada aleasă.");for(String key:ordered){FinanceMath.Total x=byStore.get(key);LinearLayout row=row();row.addView(text(key,14,DARK,true),new LinearLayout.LayoutParams(0,-2,1));row.addView(text(x.known==0?"—":money(x.cents),14,GREEN,true));shops.addView(row);ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);p.setMax(1000);p.setProgress(totals.cents==0?0:(int)Math.min(1000,x.cents*1000.0/totals.cents));p.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));shops.addView(p,new LinearLayout.LayoutParams(-1,dp(5)));note(shops,x.known+" cu sumă · "+x.unknown+" fără sumă");}
  smallSection(body,"Tranzacții · "+shown.size());if(shown.isEmpty())emptyState(body,"Nicio cheltuială înregistrată","Adaugă un bon sau confirmă o cumpărătură din listă.",null,null);for(SpendEntry e:shown){LinearLayout c=card(body);LinearLayout r=row();LinearLayout l=col();l.addView(text(e.store,16,DARK,true));note(l,financeDate(e.time,"dd MMM yyyy")+" · "+(e.transfer?"Transfer în frigider":"Bon manual")+(e.ref.isEmpty()?"":" · "+e.ref));r.addView(l,new LinearLayout.LayoutParams(0,-2,1));r.addView(text(e.paid<0?"—":money(e.paid),16,GREEN,true));c.addView(r);button(c,e.paid<0?"Completează suma":"Editează",false,()->receiptEditor(e));}
  note(body,"Date locale: ultimele 100 transferuri și maximum 500 bonuri manuale. Raportul acoperă doar tranzacțiile păstrate și introduse. Nu include prețuri estimate.");
 }
 private void drawFinanceChart(LinearLayout parent,List<SpendEntry> entries,Calendar first,Calendar end){
  int buckets=financeMode==0?6:financeMode==1?7:(first.getActualMaximum(Calendar.DAY_OF_MONTH)+6)/7;long[] sums=new long[buckets];int[] known=new int[buckets],unknown=new int[buckets];for(SpendEntry e:entries){Calendar c=Calendar.getInstance();c.setTimeInMillis(e.time);int i=financeMode==0?c.get(Calendar.HOUR_OF_DAY)/4:financeMode==1?(c.get(Calendar.DAY_OF_WEEK)+5)%7:(c.get(Calendar.DAY_OF_MONTH)-1)/7;if(i>=0&&i<buckets){if(e.paid<0)unknown[i]++;else{sums[i]+=e.paid;known[i]++;}}}long max=1;for(long x:sums)max=Math.max(max,x);LinearLayout bars=row();bars.setGravity(Gravity.BOTTOM);for(int i=0;i<buckets;i++){final int k=i;LinearLayout cell=col();cell.setGravity(Gravity.CENTER_HORIZONTAL);String label=financeMode==0?String.format(Locale.ROOT,"%02d",i*4):financeMode==1?new String[]{"Lu","Ma","Mi","Jo","Vi","Sâ","Du"}[i]:(i*7+1)+"–"+Math.min((i+1)*7,first.getActualMaximum(Calendar.DAY_OF_MONTH));FrameLayout track=new FrameLayout(this);track.setBackground(bg(SOFT,8,false));View bar=new View(this);bar.setBackground(bg(GREEN,8,false));int height=sums[i]==0?0:Math.max(dp(4),(int)(dp(112)*sums[i]/(double)max));track.addView(bar,new FrameLayout.LayoutParams(-1,height,Gravity.BOTTOM));cell.addView(track,new LinearLayout.LayoutParams(-1,dp(112)));gap(cell,5);cell.addView(centered(label,10,MUTED,true));cell.setContentDescription(label+": "+(known[i]==0?"fără sumă":money(sums[i])));cell.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Interval "+label).setMessage((known[k]==0?"Nicio sumă introdusă":money(sums[k]))+" · "+known[k]+" sume cunoscute · "+unknown[k]+" necunoscute").setPositiveButton("OK",null).show());LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(2),0,dp(2),0);bars.addView(cell,p);}parent.addView(bars);
 }
 private void financeFilter(){ArrayList<String> list=financeStores();list.add(0,"Toate magazinele");new AlertDialog.Builder(this).setTitle("Magazin").setSingleChoiceItems(list.toArray(new String[0]),financeStoreFilter+1,(d,w)->{financeStoreFilter=w-1;d.dismiss();render();}).setNegativeButton("Anulează",null).show();}
 private void editMonthlyBudget(){LinearLayout w=col();long old=prefs.getLong(MONTHLY_KEY,0);EditText input=accountField("Buget lunar (lei)",old>0?java.math.BigDecimal.valueOf(old,2).toPlainString():"",android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);w.addView(input);note(w,"Țintă pentru toate cheltuielile alimentare înregistrate. Nu modifică bugetul planului de mese.");android.app.Dialog[] d=new android.app.Dialog[1];button(w,"Salvează",true,()->{try{long n=ShoppingMath.paid(input.getText().toString());if(n<0)throw new IllegalArgumentException();prefs.edit().putLong(MONTHLY_KEY,n).apply();d[0].dismiss();render();}catch(Exception e){input.setError("Sumă validă, maximum 2 zecimale");}});button(w,"Elimină ținta",false,()->{prefs.edit().remove(MONTHLY_KEY).apply();d[0].dismiss();render();});d[0]=sheet("Buget lunar",w);}
 private void receiptEditor(SpendEntry existing){
  boolean transfer=existing!=null&&existing.transfer;LinearLayout w=col();ArrayList<String> shops=financeStores();Spinner shop=new Spinner(this);shop.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,shops));shop.setSelection(existing==null?store:Math.max(0,shops.indexOf(existing.store)));shop.setEnabled(!transfer);w.addView(shop);
  Calendar initial=Calendar.getInstance();if(existing!=null)initial.setTimeInMillis(existing.time);else if(financeOffset<0)initial=financeStart();final long[] date={initial.getTimeInMillis()};TextView pick=action(financeDate(date[0],"dd MMM yyyy"),false,()->{});pick.setEnabled(!transfer);pick.setOnClickListener(v->{Calendar cal=Calendar.getInstance();cal.setTimeInMillis(date[0]);android.app.DatePickerDialog d=new android.app.DatePickerDialog(this,(p,y,m,day)->{Calendar c=Calendar.getInstance();c.clear();c.set(y,m,day,12,0);date[0]=c.getTimeInMillis();pick.setText(financeDate(date[0],"dd MMM yyyy"));},cal.get(Calendar.YEAR),cal.get(Calendar.MONTH),cal.get(Calendar.DAY_OF_MONTH));d.getDatePicker().setMaxDate(System.currentTimeMillis());d.show();});w.addView(pick);gap(w,8);
  EditText amount=accountField("Suma plătită (lei)",existing==null||existing.paid<0?"":java.math.BigDecimal.valueOf(existing.paid,2).toPlainString(),android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);w.addView(amount);EditText reference=accountField("Număr bon (opțional)",existing==null?"":existing.ref,android.text.InputType.TYPE_CLASS_TEXT);reference.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)});if(!transfer)w.addView(reference);
  note(w,transfer?"Corectezi suma tranzacției existente; inventarul nu se modifică.":"Adaugă doar bonuri alimentare care nu au fost deja înregistrate la transferul în frigider.");
  android.app.Dialog[] d=new android.app.Dialog[1];button(w,"Salvează",true,()->{long paid;try{paid=ShoppingMath.paid(amount.getText().toString());if(paid<0&&!transfer)throw new IllegalArgumentException();}catch(Exception ex){amount.setError("Introdu suma reală cu maximum 2 zecimale");return;}String chain=shops.get(shop.getSelectedItemPosition()),ref=reference.getText().toString().trim();if(date[0]>System.currentTimeMillis()+86400000L){notifyUser("Data nu poate fi în viitor");return;}String day=financeDate(date[0],"yyyy-MM-dd");boolean duplicate=false;for(SpendEntry e:spendEntries()){if(existing!=null&&existing.id.equals(e.id)&&existing.transfer==e.transfer)continue;if(FinanceMath.possibleDuplicate(chain,e.store,day,financeDate(e.time,"yyyy-MM-dd"),paid,e.paid)||(!ref.isEmpty()&&ref.equalsIgnoreCase(e.ref)&&chain.equals(e.store)&&day.equals(financeDate(e.time,"yyyy-MM-dd")))){duplicate=true;break;}}
   Runnable save=()->{if(saveReceipt(existing,chain,date[0],paid,ref)){d[0].dismiss();render();notifyUser("Cheltuiala a fost salvată");}};if(duplicate)new AlertDialog.Builder(this).setTitle("Posibil bon duplicat").setMessage("Există deja o tranzacție similară. Salvează numai dacă este o cumpărătură diferită.").setNegativeButton("Revizuiește",null).setPositiveButton("Este o altă cumpărătură",(a,b)->save.run()).show();else save.run();});
  if(existing!=null&&!transfer)button(w,"Șterge bonul",false,()->new AlertDialog.Builder(this).setTitle("Ștergi această cheltuială?").setMessage("Inventarul nu va fi modificat.").setNegativeButton("Anulează",null).setPositiveButton("Șterge",(a,b)->{if(removeReceipt(existing.id)){d[0].dismiss();render();}}).show());d[0]=sheet(transfer?"Sumă cumpărături":existing==null?"Bon alimentar":"Editează bonul",w);
 }
 private boolean saveReceipt(SpendEntry existing,String shop,long time,long paid,String ref){
  try{boolean transfer=existing!=null&&existing.transfer;JSONArray current=transfer?purchases():receipts(),out=new JSONArray();boolean found=false;if(existing==null){if(current.length()>=500){notifyUser("Limita de 500 de bonuri manuale a fost atinsă");return false;}out.put(new JSONObject().put("id",UUID.randomUUID().toString()).put("store",shop).put("time",time).put("paidBani",paid).put("reference",ref));}for(int i=0;i<current.length();i++){JSONObject h=current.getJSONObject(i);if(existing!=null&&existing.id.equals(h.optString("id"))){found=true;h.put("paidBani",paid);if(!transfer)h.put("store",shop).put("time",time).put("reference",ref);}out.put(h);}if(existing!=null&&!found)return false;if(!prefs.edit().putString(transfer?PURCHASE_KEY:RECEIPT_KEY,out.toString()).commit()){notifyUser("Salvarea nu a reușit");return false;}return true;}catch(Exception e){notifyUser("Cheltuiala nu a putut fi salvată");return false;}
 }
 private boolean removeReceipt(String id){try{JSONArray a=receipts(),out=new JSONArray();for(int i=0;i<a.length();i++){JSONObject h=a.getJSONObject(i);if(!id.equals(h.optString("id")))out.put(h);}if(prefs.edit().putString(RECEIPT_KEY,out.toString()).commit())return true;}catch(Exception ignored){}notifyUser("Bonul nu a putut fi șters");return false;}
 private String csvField(String x){String value=x==null?"":x;if(!value.isEmpty()&&"=+-@\t\r".indexOf(value.charAt(0))>=0)value="'"+value;return "\""+value.replace("\"","\"\"")+"\"";}
 private void exportFinance(List<SpendEntry> list,String period){StringBuilder b=new StringBuilder("\ufeffData;Magazin;Tip;Referinta;Suma_RON;Stare\r\n");for(SpendEntry e:list)b.append(financeDate(e.time,"yyyy-MM-dd")).append(';').append(csvField(e.store)).append(';').append(e.transfer?"Transfer":"Bon manual").append(';').append(csvField(e.ref)).append(';').append(e.paid<0?"":java.math.BigDecimal.valueOf(e.paid,2).toPlainString().replace('.',',')).append(';').append(e.paid<0?"Necunoscuta":"Introdusa").append("\r\n");pendingFinanceCsv=b.toString();android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT).setType("text/csv").addCategory(android.content.Intent.CATEGORY_OPENABLE).putExtra(android.content.Intent.EXTRA_TITLE,"Culinary-raport-"+financeDate(financeStart().getTimeInMillis(),"yyyy-MM-dd")+".csv");try{startActivityForResult(intent,EXPORT_FINANCE);}catch(Exception e){pendingFinanceCsv=null;notifyUser("Selectorul de fișiere nu este disponibil");}}

 private static final String EXTRA_KEY="shoppingExtrasV1", PURCHASE_KEY="shoppingPurchasesV1";
 private final LinkedHashMap<String,Double> shoppingExtras=new LinkedHashMap<>();
 private boolean purchaseSaving=false;
 private LinkedHashMap<String,Double> parseExtras(String raw)throws JSONException{
  JSONObject o=new JSONObject(raw);if(o.length()>384)throw new JSONException("Prea multe produse");LinkedHashMap<String,Double> m=new LinkedHashMap<>();for(Iterator<String> it=o.keys();it.hasNext();){String id=it.next();double q=o.getDouble(id);if(!ingredients.containsKey(id)||id.equals("i150")||!Double.isFinite(q)||q<=0||q>1000000)throw new JSONException("Produs invalid");m.put(id,q);}return m;
 }
 private JSONArray purchases(){try{return new JSONArray(prefs.getString(PURCHASE_KEY,"[]"));}catch(Exception e){return new JSONArray();}}
 private void validatePurchases(String raw)throws JSONException{
  JSONArray arr=new JSONArray(raw);if(arr.length()>100)throw new JSONException("Istoric prea mare");Set<String> ids=new HashSet<>();for(int i=0;i<arr.length();i++){JSONObject h=arr.getJSONObject(i);String id=h.getString("id");if(!id.matches("[A-Za-z0-9_-]{1,80}")||!ids.add(id)||!stores.contains(h.getString("store"))||h.getLong("time")<=0||h.getLong("paidBani")< -1||h.getLong("paidBani")>100000000)throw new JSONException("Cumpărături invalide");JSONArray lines=h.getJSONArray("lines");if(lines.length()<1||lines.length()>30)throw new JSONException("Produse invalide");for(int j=0;j<lines.length();j++){JSONObject l=lines.getJSONObject(j);double qty=l.getDouble("quantity");String expiry=l.getString("expiry");if(!ingredients.containsKey(l.getString("ingredient"))||!Double.isFinite(qty)||qty<=0||qty>1000000||(!expiry.isEmpty()&&!PantryMath.validDate(expiry)))throw new JSONException("Cantitate invalidă");}}
 }
 private void chooseExtra(){
  LinearLayout w=col();note(w,"Adaugă un ingredient pe care vrei să îl cumperi în plus față de necesarul meniului.");EditText input=accountField("Caută ingredient…","",android.text.InputType.TYPE_CLASS_TEXT);w.addView(input);ListView list=new ListView(this);w.addView(list,new LinearLayout.LayoutParams(-1,Math.min(dp(370),getResources().getDisplayMetrics().heightPixels/2)));ArrayList<String> ids=new ArrayList<>(),labels=new ArrayList<>();ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,labels);list.setAdapter(adapter);
  Runnable draw=()->{ids.clear();labels.clear();String q=normalize(input.getText().toString());for(JSONObject ing:ingredients.values()){String id=ing.optString("id");if(!id.equals("i150")&&normalize(ing.optString("name")).contains(q))ids.add(id);}ids.sort(Comparator.comparing(id->normalize(ingredients.get(id).optString("name"))));for(String id:ids)labels.add(ingredients.get(id).optString("name")+" · "+ingredients.get(id).optString("unit"));adapter.notifyDataSetChanged();};
  input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence x,int a,int b,int c){}public void onTextChanged(CharSequence x,int a,int b,int c){draw.run();}public void afterTextChanged(Editable e){}});draw.run();android.app.Dialog[] d=new android.app.Dialog[1];list.setOnItemClickListener((parent,view,position,id)->{String ing=ids.get(position);d[0].dismiss();editExtra(ing);});d[0]=sheet("Adaugă produs în listă",w);
 }
 private void editExtra(String id){
  JSONObject ing=ingredients.get(id);if(ing==null)return;LinearLayout w=col();note(w,"Cantitate suplimentară de cumpărat ("+ing.optString("unit")+"). Nu înlocuiește cantitatea calculată pentru meniu.");EditText field=accountField("Cantitate",shoppingExtras.containsKey(id)?String.valueOf(shoppingExtras.get(id)):"",android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);w.addView(field);android.app.Dialog[] d=new android.app.Dialog[1];
  button(w,"Salvează",true,()->{try{double q=ShoppingMath.quantity(Double.parseDouble(field.getText().toString().trim().replace(',','.')));LinkedHashMap<String,Double> next=new LinkedHashMap<>(shoppingExtras);next.put(id,q);if(next.size()>384)throw new IllegalArgumentException();if(!persistExtras(next,id)){notifyUser("Salvarea nu a reușit");return;}d[0].dismiss();render();}catch(Exception ex){field.setError("Introdu o cantitate pozitivă, maximum 1.000.000");}});
  if(shoppingExtras.containsKey(id))button(w,"Elimină cantitatea suplimentară",false,()->{LinkedHashMap<String,Double> next=new LinkedHashMap<>(shoppingExtras);next.remove(id);if(!persistExtras(next,id)){notifyUser("Salvarea nu a reușit");return;}d[0].dismiss();render();});d[0]=sheet(ing.optString("name"),w);
 }
 private boolean persistExtras(LinkedHashMap<String,Double> next,String changed){
  if(!prefs.edit().putString(EXTRA_KEY,new JSONObject(next).toString()).commit())return false;shoppingExtras.clear();shoppingExtras.putAll(next);checked.remove(changed);saveShoppingChecks();CulinaryReminders.reschedule(this);return true;
 }
 private static class PurchaseLine {
  String ingredient;EditText quantity;String expiry="";
  PurchaseLine(String ingredient,EditText quantity){this.ingredient=ingredient;this.quantity=quantity;}
 }
 private void purchaseChecked(){
  Map<String,Double> need=shoppingNeed();ArrayList<String> ids=new ArrayList<>();for(String id:need.keySet())if(checked.contains(id))ids.add(id);if(ids.isEmpty()){notifyUser("Bifează mai întâi produsele cumpărate");return;}if(ids.size()>30){notifyUser("Transferă maximum 30 produse odată, debifând restul");return;}purchaseDialog(ids);
 }
 private void purchaseDialog(List<String> ids){
  if(purchaseSaving)return;Map<String,Double> need=shoppingNeed();ArrayList<PurchaseLine> lines=new ArrayList<>();LinearLayout w=col();note(w,"Confirmă cantitatea cumpărată efectiv, nu doar necesarul rețetelor. Fiecare produs devine un lot în frigider. Cantitatea care acoperă meniul nu este scăzută încă o dată din produsele suplimentare.");
  smallSection(w,"Magazin");Spinner shop=new Spinner(this);shop.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,stores));shop.setSelection(store);w.addView(shop);
  for(String id:ids){JSONObject ing=ingredients.get(id);Double wanted=need.get(id);if(ing==null||wanted==null||wanted<=0)continue;LinearLayout c=card(w);c.addView(text(ing.optString("name"),17,DARK,true));note(c,"Necesar: "+quantity(wanted)+" "+ing.optString("unit"));Quote q=quote(id,wanted);double suggested=q!=null&&!q.stale?ShoppingMath.suggested(wanted,q.record.optDouble("pack_quantity"),q.record.optLong("price_bani")):wanted;
   EditText amount=accountField("Cumpărat ("+ing.optString("unit")+")",java.math.BigDecimal.valueOf(suggested).stripTrailingZeros().toPlainString(),android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);c.addView(amount);PurchaseLine line=new PurchaseLine(id,amount);lines.add(line);if(q!=null&&!q.stale)note(c,"Sugestie din ambalajul înregistrat: "+q.amount.packs+" × "+quantity(q.record.optDouble("pack_quantity"))+" "+ing.optString("unit")+". Verifică bonul.");
   TextView date=action("Data expirării (opțional)",false,()->{});date.setOnClickListener(v->{Calendar now=Calendar.getInstance();new android.app.DatePickerDialog(this,(picker,y,m,d)->{line.expiry=String.format(Locale.ROOT,"%04d-%02d-%02d",y,m+1,d);date.setText(line.expiry);},now.get(Calendar.YEAR),now.get(Calendar.MONTH),now.get(Calendar.DAY_OF_MONTH)).show();});c.addView(date);button(c,"Fără dată",false,()->{line.expiry="";date.setText("Data expirării (opțional)");});}
  if(lines.isEmpty()){notifyUser("Nu există produse de transferat");return;}if(pantryLots.size()+lines.size()>500){notifyUser("Nu sunt suficiente locuri în frigider (maximum 500 loturi)");return;}
  smallSection(w,"Sumă plătită pentru produsele transferate");EditText paid=accountField("Lei (opțional)","",android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);w.addView(paid);note(w,"Introdu suma reală de pe bon doar pentru produsele selectate. Lasă gol dacă nu o cunoști. Nu folosim estimarea drept cheltuială reală.");
  final String transaction=UUID.randomUUID().toString();android.app.Dialog[] d=new android.app.Dialog[1];button(w,"Confirmă și transferă în frigider",true,()->{if(purchaseSaving)return;long value;try{value=ShoppingMath.paid(paid.getText().toString());}catch(Exception e){paid.setError("Sumă validă, maximum două zecimale");return;}
   LinkedHashMap<String,Double> quantities=new LinkedHashMap<>();for(PurchaseLine l:lines){try{quantities.put(l.ingredient,ShoppingMath.quantity(Double.parseDouble(l.quantity.getText().toString().trim().replace(',','.'))));}catch(Exception e){l.quantity.setError("Cantitate pozitivă, maximum 1.000.000");return;}}
   purchaseSaving=true;try{if(commitPurchase(transaction,shop.getSelectedItemPosition(),lines,quantities,value)){d[0].dismiss();render();notifyUser("Produsele cumpărate au fost adăugate în frigider");}}finally{purchaseSaving=false;}
  });ScrollView sc=new ScrollView(this);sc.addView(w);LinearLayout wrap=col();wrap.addView(sc,new LinearLayout.LayoutParams(-1,Math.min(dp(540),getResources().getDisplayMetrics().heightPixels*2/3)));d[0]=sheet("Confirmă cumpărăturile",wrap);
 }
 private boolean commitPurchase(String transaction,int idx,List<PurchaseLine> lines,Map<String,Double> quantities,long paid){
  try{JSONArray history=purchases();for(int i=0;i<history.length();i++)if(transaction.equals(history.getJSONObject(i).optString("id")))return true;
   if(idx<0||idx>=stores.size()||pantryLots.size()+lines.size()>500){notifyUser("Verifică magazinul și spațiul disponibil în frigider");return false;}ArrayList<PantryMath.Lot> next=new ArrayList<>(pantryLots);LinkedHashMap<String,Double> extras=new LinkedHashMap<>(shoppingExtras);JSONArray recorded=new JSONArray();Map<String,Double> before=shoppingNeed();Map<String,Double> plannedBefore=planShoppingNeed();
   for(PurchaseLine l:lines){if(!before.containsKey(l.ingredient))throw new IllegalStateException("Lista s-a schimbat");double q=quantities.get(l.ingredient);next.add(new PantryMath.Lot(UUID.randomUUID().toString(),l.ingredient,q,l.expiry));recorded.put(new JSONObject().put("ingredient",l.ingredient).put("quantity",q).put("expiry",l.expiry));}
   Map<String,Double> plannedAfter=planShoppingNeed(next);for(PurchaseLine l:lines){double q=quantities.get(l.ingredient),covered=Math.max(0,plannedBefore.getOrDefault(l.ingredient,0.0)-plannedAfter.getOrDefault(l.ingredient,0.0));double extra=ShoppingMath.remainingExtra(extras.getOrDefault(l.ingredient,0.0),q,covered);if(extra>PantryMath.EPS)extras.put(l.ingredient,extra);else extras.remove(l.ingredient);}
   JSONArray updated=new JSONArray();updated.put(new JSONObject().put("id",transaction).put("store",stores.get(idx)).put("time",System.currentTimeMillis()).put("paidBani",paid).put("lines",recorded));for(int i=0;i<history.length()&&updated.length()<100;i++)updated.put(history.getJSONObject(i));
   // Persist the inventory, extra list, receipt and cleared checks together, before changing UI state.
   Set<String> remainingChecks=new HashSet<>(checked);remainingChecks.removeAll(quantities.keySet());if(!prefs.edit().putString(PANTRY_KEY,pantryJson(next).toString()).putString(EXTRA_KEY,new JSONObject(extras).toString()).putString(PURCHASE_KEY,updated.toString()).putStringSet("shoppingChecks",remainingChecks).commit()){notifyUser("Cumpărăturile nu au putut fi salvate");return false;}
   pantryLots.clear();pantryLots.addAll(next);shoppingExtras.clear();shoppingExtras.putAll(extras);checked.clear();checked.addAll(remainingChecks);saveShoppingChecks();CulinaryReminders.reschedule(this);CulinaryReminders.expiryDigest(this,false);updateNotificationBadge();return true;
  }catch(Exception e){notifyUser("Transferul nu a reușit. Verifică lista și încearcă din nou.");return false;}
 }
 private void purchaseHistory(){
  JSONArray history=purchases();LinearLayout w=col();long sum=0;int known=0;for(int i=0;i<history.length();i++){JSONObject h=history.optJSONObject(i);if(h!=null&&h.optLong("paidBani",-1)>=0){sum+=h.optLong("paidBani");known++;}}LinearLayout hero=card(w);hero.setBackground(bg(GREEN,21,false));hero.addView(text("CHELTUIELI ÎNREGISTRATE",11,0xffd5e4d8,true));gap(hero,8);hero.addView(text(known==0?"Nicio sumă introdusă":money(sum),26,WHITE,true));note(w,known+"/"+history.length()+" transferuri cu sumă reală introdusă · ultimele 100 transferuri. Nu reprezintă toate cheltuielile alimentare.");
  if(history.length()==0)note(w,"Transferă cumpărăturile în frigider pentru a crea istoricul.");for(int i=0;i<history.length();i++){JSONObject h=history.optJSONObject(i);if(h==null)continue;LinearLayout c=card(w);c.addView(text(h.optString("store"),17,DARK,true));note(c,historyDate(h.optLong("time"))+" · "+(h.optLong("paidBani",-1)<0?"Sumă necunoscută":money(h.optLong("paidBani"))));JSONArray a=h.optJSONArray("lines");if(a!=null)for(int j=0;j<a.length();j++){JSONObject l=a.optJSONObject(j);if(l==null)continue;JSONObject ing=ingredients.get(l.optString("ingredient"));if(ing!=null)note(c,ing.optString("name")+" · "+quantity(l.optDouble("quantity"))+" "+ing.optString("unit"));}}
  ScrollView sc=new ScrollView(this);sc.addView(w);LinearLayout wrap=col();wrap.addView(sc,new LinearLayout.LayoutParams(-1,Math.min(dp(530),getResources().getDisplayMetrics().heightPixels*2/3)));sheet("Istoric cumpărături",wrap);
 }
 private void ingredientOffers(String id,double qty){
  JSONObject ing=ingredients.get(id);if(ing==null)return;LinearLayout w=col();note(w,"Aceeași cantitate: "+quantity(qty)+" "+ing.optString("unit")+". Comparăm ambalaje întregi, nu înlocuim ingredientul.");
  ArrayList<Integer> available=new ArrayList<>();Map<Integer,Quote> offers=new HashMap<>();for(int i=0;i<stores.size();i++){Quote q=quoteAt(i,id,qty);if(q!=null&&!q.stale){available.add(i);offers.put(i,q);}}available.sort(Comparator.comparingLong(i->offers.get(i).amount.checkoutBani));
  if(available.isEmpty())note(w,"Nu există prețuri recente pentru acest ingredient.");for(int idx:available){Quote q=offers.get(idx);LinearLayout c=card(w);LinearLayout r=row();r.addView(comparisonLogo(idx),new LinearLayout.LayoutParams(dp(65),dp(40)));gapHorizontal(r,10);LinearLayout label=col();label.addView(text(stores.get(idx),15,DARK,true));note(label,q.record.optString("product_name")+" · "+q.amount.packs+" × "+quantity(q.record.optDouble("pack_quantity"))+" "+ing.optString("unit"));note(label,q.record.optString("observed_at"));r.addView(label,new LinearLayout.LayoutParams(0,-2,1));r.addView(text(money(q.amount.checkoutBani),16,GREEN,true));c.addView(r);}
  note(w,available.size()+"/"+stores.size()+" magazine cu observații recente. Nu sunt confirmate prețurile sau stocurile de azi; verifică produsul și eticheta.");
  ScrollView sc=new ScrollView(this);sc.addView(w);LinearLayout wrap=col();wrap.addView(sc,new LinearLayout.LayoutParams(-1,Math.min(dp(460),getResources().getDisplayMetrics().heightPixels*2/3)));sheet("Alternative pentru "+ing.optString("name"),wrap);
 }

 private int compareStore=-1;
 private boolean compareMissingOnly=false;
 private void openComparison(){if(busy)return;storeViewPosition();financeOpen=false;pantryOpen=false;pantryIdeas=false;notificationsOpen=false;compareOpen=true;compareStore=-1;compareMissingOnly=false;restoreScroll=false;render();}
 private void closeComparison(){if(compareStore>=0){compareStore=-1;compareMissingOnly=false;render();return;}compareOpen=false;restoreScroll=true;render();}
 private void compareHeading(String title,String desc){LinearLayout r=row();r.addView(action("‹",false,this::closeComparison),new LinearLayout.LayoutParams(dp(44),dp(44)));gapHorizontal(r,10);r.addView(text(title,25,DARK,true),new LinearLayout.LayoutParams(0,-2,1));body.addView(r);gap(body,8);subtitle(body,desc);}
 private ImageView comparisonLogo(int idx){ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.FIT_CENTER);iv.setPadding(dp(6),dp(5),dp(6),dp(5));iv.setBackground(bg(WHITE,11,true));android.graphics.Bitmap logo=normalizedLogo(idx);if(logo!=null)iv.setImageBitmap(logo);else iv.setImageDrawable(new NavIcon(3,GREEN));iv.setContentDescription(stores.get(idx));return iv;}
 private StoreComparison.Result comparisonResult(Map<String,Double> q,int idx){int known=0;long sum=0;for(Map.Entry<String,Double> item:q.entrySet()){Quote z=quoteAt(idx,item.getKey(),item.getValue());if(z!=null&&!z.stale){known++;sum+=z.amount.checkoutBani;}}return new StoreComparison.Result(idx,q.size(),known,sum);}
 private void comparisonPage(){
  if(compareStore>=0){comparisonDetails();return;}compareHeading("Compară supermarketurile","Același necesar net, inclusiv produsele adăugate manual, calculat pe ambalaje întregi.");
  Map<String,Double> q=shoppingNeed();if(q.isEmpty()){emptyState(body,"Niciun produs de comparat","Nu ai ingrediente rămase de cumpărat pentru planul actual.",null,null);return;}
  ArrayList<StoreComparison.Result> data=new ArrayList<>();for(int i=0;i<stores.size();i++)data.add(comparisonResult(q,i));List<StoreComparison.Result> results=StoreComparison.sort(data);int complete=StoreComparison.completeCount(results);long difference=StoreComparison.difference(results);
  LinearLayout hero=card(body);hero.setBackground(bg(GREEN,22,false));hero.addView(text("COMPARAȚIA COȘULUI",11,0xffd5e4d8,true));gap(hero,8);
  if(complete>=2){StoreComparison.Result best=results.get(0);hero.addView(text(stores.get(best.store),24,WHITE,true));gap(hero,4);hero.addView(text(money(best.checkout),30,WHITE,true));hero.addView(text("Cel mai mic total dintre coșurile complete comparate",13,0xffd5e4d8,false));gap(hero,10);hero.addView(text("Diferență maximă: "+money(difference),15,WHITE,true));}
  else {hero.addView(text(complete==0?"Date insuficiente":"Un singur coș complet",24,WHITE,true));gap(hero,6);hero.addView(text(complete==0?"Adaugă prețuri reale pentru cel puțin două magazine.":"Mai ai nevoie de încă un coș complet pentru a compara totalurile.",14,0xffd5e4d8,false));}
  gap(hero,8);hero.addView(text(q.size()+" ingrediente · "+complete+"/"+stores.size()+" coșuri complete",12,0xffd5e4d8,false));
  note(body,"Numai observații de maximum 30 zile. Subtotalurile incomplete nu se compară cu totalurile complete. Prețurile, promoțiile, stocurile și disponibilitatea locală nu sunt verificate în timp real.");
  int rank=0;for(StoreComparison.Result result:results){LinearLayout c=card(body);LinearLayout r=row();r.addView(comparisonLogo(result.store),new LinearLayout.LayoutParams(dp(72),dp(42)));gapHorizontal(r,10);LinearLayout labels=col();labels.addView(text(stores.get(result.store),17,DARK,true));gap(labels,3);labels.addView(text(result.complete()?(complete>=2?"Coș complet · locul "+(++rank):"Coș complet"):(result.known==0?"Niciun preț recent":"Coș incomplet"),12,MUTED,false));r.addView(labels,new LinearLayout.LayoutParams(0,-2,1));LinearLayout cost=col();cost.setGravity(Gravity.END);cost.addView(text(result.known==0?"—":money(result.checkout),17,GREEN,true));cost.addView(text(result.complete()?"Total":"Subtotal",11,MUTED,false));r.addView(cost);c.addView(r);gap(c,10);ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);p.setMax(q.size());p.setProgress(result.known);p.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));c.addView(p,new LinearLayout.LayoutParams(-1,dp(6)));gap(c,5);note(c,result.known+"/"+q.size()+" ingrediente cu preț recent"+(result.store==store?" · magazinul tău":""));button(c,"Vezi produse și prețuri",false,()->{compareStore=result.store;compareMissingOnly=false;render();});}
  button(body,"Importă catalog de prețuri",false,this::importPriceFile);
 }
 private void comparisonDetails(){
  int idx=compareStore;if(idx<0||idx>=stores.size()){compareStore=-1;comparisonPage();return;}compareHeading(stores.get(idx),"Coș pentru mesele rămase și produsele suplimentare, după scăderea inventarului din necesarul meniului.");Map<String,Double> q=shoppingNeed();StoreComparison.Result result=comparisonResult(q,idx);
  LinearLayout hero=card(body);hero.setBackground(bg(GREEN,20,false));hero.addView(text(result.complete()?"TOTAL ESTIMAT":"SUBTOTAL CUNOSCUT",11,0xffd5e4d8,true));gap(hero,7);hero.addView(text(result.known==0?"—":money(result.checkout),29,WHITE,true));gap(hero,5);hero.addView(text(result.known+"/"+result.total+" ingrediente cu preț recent",13,0xffd5e4d8,false));if(!result.complete())note(body,"Lipsesc "+(result.total-result.known)+" prețuri recente. Totalul real al coșului rămâne necunoscut.");
  LinearLayout filters=row();filters.addView(action("Toate",!compareMissingOnly,()->{compareMissingOnly=false;render();}),new LinearLayout.LayoutParams(0,-2,1));gapHorizontal(filters,8);filters.addView(action("Prețuri lipsă",compareMissingOnly,()->{compareMissingOnly=true;render();}),new LinearLayout.LayoutParams(0,-2,1));body.addView(filters);gap(body,12);
  int shown=0;for(Map.Entry<String,Double> item:q.entrySet()){String id=item.getKey();double qty=item.getValue();JSONObject ing=ingredients.get(id);if(ing==null)continue;Quote z=quoteAt(idx,id,qty);if(compareMissingOnly&&z!=null&&!z.stale)continue;shown++;LinearLayout c=card(body);LinearLayout r=row();LinearLayout labels=col();labels.addView(text(ing.optString("name"),16,DARK,true));gap(labels,3);labels.addView(text("Necesar: "+quantity(qty)+" "+ing.optString("unit"),12,MUTED,false));if(z!=null){JSONObject p=z.record;labels.addView(text(p.optString("product_name"),12,MUTED,false));labels.addView(text(z.amount.packs+" × "+quantity(p.optDouble("pack_quantity"))+" "+ing.optString("unit"),12,GREEN,true));labels.addView(text(p.optString("observed_at")+(z.stale?" · preț expirat":" · "+(p.optString("kind").equals("manual")?"manual":"sursă datată")),11,MUTED,false));}else labels.addView(text("Preț necunoscut",12,MUTED,false));r.addView(labels,new LinearLayout.LayoutParams(0,-2,1));r.addView(text(z==null||z.stale?"—":money(z.amount.checkoutBani),16,GREEN,true));c.addView(r);gap(c,7);button(c,z==null||z.stale?"Adaugă preț actual":"Editează prețul",false,()->priceEditorAt(idx,id,qty));if(z!=null&&z.record.optString("source_url").startsWith("https://")){String url=z.record.optString("source_url");button(c,"Vezi sursa",false,()->{try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(url)));}catch(Exception ignored){}});}}
  if(shown==0)note(body,compareMissingOnly?"Nu lipsesc prețuri recente.":"Niciun ingredient de comparat.");
  note(body,"Prețuri datate sau introduse manual. Acest ecran nu modifică magazinul ales, meniul sau inventarul.");
 }

 private final Set<String> cookedSlots=new HashSet<>();
 private static final String COOKED_KEY="cookedSlotsV1", CONSUMPTION_KEY="pantryConsumptionV1", BARCODE_KEY="pantryBarcodeLinksV1";
 private boolean lookupRunning=false;private String pendingScanCode=null;
 private String slotKey(int i){return i+":"+planSlots[i];}
 private boolean slotCooked(int i){return i>=0&&i<planSlots.length&&planSlots[i]!=null&&cookedSlots.contains(slotKey(i));}
 private JSONArray consumptionHistory(){try{return new JSONArray(prefs.getString(CONSUMPTION_KEY,"[]"));}catch(Exception e){return new JSONArray();}}
 private JSONObject barcodeLinks(){try{return new JSONObject(prefs.getString(BARCODE_KEY,"{}"));}catch(Exception e){return new JSONObject();}}
 private void scanProduct(){
  if(lookupRunning)return;try{com.google.zxing.integration.android.IntentIntegrator scanner=new com.google.zxing.integration.android.IntentIntegrator(this);scanner.setDesiredBarcodeFormats(com.google.zxing.integration.android.IntentIntegrator.PRODUCT_CODE_TYPES);scanner.setPrompt("Încadrează codul de bare al produsului");scanner.setBeepEnabled(false);scanner.setOrientationLocked(false);scanner.initiateScan();}catch(Exception e){notifyUser("Camera nu este disponibilă. Introdu codul manual.");manualBarcode();}
 }
 private void manualBarcode(){
  LinearLayout w=col();note(w,"Introdu cifrele de sub codul de bare.");EditText input=accountField("Cod EAN / UPC","",android.text.InputType.TYPE_CLASS_NUMBER);input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(14)});w.addView(input);android.app.Dialog[] d=new android.app.Dialog[1];button(w,"Continuă",true,()->{String code=input.getText().toString().trim();if(!validBarcode(code)){input.setError("Cod numeric de 8–14 cifre");return;}d[0].dismiss();barcodeOptions(code);});d[0]=sheet("Introdu codul de bare",w);
 }
 private void deliverPendingScan(){if(pendingScanCode==null||busy||!setupDone)return;String code=pendingScanCode;pendingScanCode=null;pantryOpen=true;pantryIdeas=false;notificationsOpen=false;render();barcodeOptions(code);}
 private boolean validBarcode(String code){return code!=null&&code.matches("[0-9]{8,14}");}
 private void barcodeOptions(String code){
  if(!validBarcode(code)){notifyUser("Codul scanat nu este un cod de produs acceptat");return;}LinearLayout w=col();note(w,"Cod: "+code);String mapped=barcodeLinks().optString(code);android.app.Dialog[] d=new android.app.Dialog[1];if(ingredients.containsKey(mapped)){button(w,"Adaugă "+ingredients.get(mapped).optString("name"),true,()->{d[0].dismiss();editPantryLot(mapped,null,code);});}
  note(w,"Căutarea online trimite numai codul de bare către Open Food Facts. Informațiile sunt colaborative și pot fi incomplete. Verifică ambalajul pentru ingrediente și alergeni.");button(w,"Identifică produsul online",false,()->{d[0].dismiss();lookupProduct(code);});button(w,"Alege ingredientul manual",false,()->{d[0].dismiss();choosePantryIngredient(code);});d[0]=sheet("Produs scanat",w);
 }
 private void lookupProduct(String code){
  if(lookupRunning)return;lookupRunning=true;notifyUser("Se caută produsul…");
  worker.execute(()->{JSONObject found=null;String error="";java.net.HttpURLConnection connection=null;try{
   java.net.URL url=new java.net.URL("https://world.openfoodfacts.org/api/v2/product/"+code+".json?fields=product_name,product_name_ro,brands,quantity,ingredients_text,ingredients_text_ro,allergens_tags,nutriments");
   connection=(java.net.HttpURLConnection)url.openConnection();connection.setConnectTimeout(7000);connection.setReadTimeout(7000);connection.setInstanceFollowRedirects(false);connection.setRequestProperty("User-Agent","Culinary/0.30.0 (https://github.com/SEREKOVS/Culinary)");connection.setRequestProperty("Accept","application/json");int status=connection.getResponseCode();
   if(status==404)error="Produsul nu este în baza de date.";else if(status!=200)error="Serviciul de identificare nu este disponibil.";else try(InputStream in=connection.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>1000000)throw new IOException("Răspuns prea mare");out.write(b,0,n);}JSONObject response=new JSONObject(out.toString("UTF-8"));found=response.optJSONObject("product");if(found==null)error="Produsul nu este în baza de date.";}
  }catch(Exception e){error="Conexiunea a eșuat. Poți continua manual.";}finally{if(connection!=null)connection.disconnect();}
  final JSONObject product=found;final String failure=error;runOnUiThread(()->{lookupRunning=false;if(isFinishing()||isDestroyed()||!pantryOpen)return;showScannedProduct(code,product,failure);});});
 }
 private String productText(JSONObject product,String primary,String fallback){String x=product.optString(primary,"").trim();if(x.isEmpty()||x.equals("null"))x=product.optString(fallback,"").trim();return x.equals("null")?"":x;}
 private void showScannedProduct(String code,JSONObject product,String failure){
  LinearLayout content=col();if(product==null){note(content,failure.isEmpty()?"Produs necunoscut":failure);}else{String name=productText(product,"product_name_ro","product_name");content.addView(text(name.isEmpty()?"Produs fără denumire":name,21,DARK,true));gap(content,6);note(content,product.optString("brands","")+" · "+product.optString("quantity",""));JSONObject n=product.optJSONObject("nutriments");if(n!=null){LinearLayout c=card(content);c.addView(text("Valori declarate / 100 g sau 100 ml",15,GREEN,true));String[] keys={"energy-kcal_100g","proteins_100g","carbohydrates_100g","fat_100g","salt_100g"},labels={"Energie (kcal)","Proteine (g)","Carbohidrați (g)","Grăsimi (g)","Sare (g)"};for(int i=0;i<keys.length;i++){double value=n.optDouble(keys[i],Double.NaN);if(Double.isFinite(value)&&value>=0)note(c,labels[i]+": "+quantity(value));}}
   String ing=productText(product,"ingredients_text_ro","ingredients_text");if(!ing.isEmpty()){smallSection(content,"Ingrediente declarate");note(content,ing.length()>1800?ing.substring(0,1800)+"…":ing);}JSONArray allergens=product.optJSONArray("allergens_tags");smallSection(content,"Alergeni declarați");note(content,allergens==null||allergens.length()==0?"Nedocumentați — nu înseamnă fără alergeni.":allergens.toString());note(content,"Sursă: Open Food Facts, date colaborative (ODbL). Verifică eticheta originală. Nu folosim aceste date pentru a garanta compatibilitatea cu alergiile.");button(content,"Vezi produsul la sursă",false,()->{try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("https://world.openfoodfacts.org/product/"+code)));}catch(Exception ignored){}});}
  android.app.Dialog[] d=new android.app.Dialog[1];button(content,"Asociază ingredient și adaugă",true,()->{d[0].dismiss();choosePantryIngredient(code);});ScrollView sc=new ScrollView(this);sc.addView(content);LinearLayout wrap=col();wrap.addView(sc,new LinearLayout.LayoutParams(-1,Math.min(dp(490),getResources().getDisplayMetrics().heightPixels*2/3)));d[0]=sheet("Identificare produs",wrap);
 }
 private void rememberBarcode(String code,String ingredient){if(!validBarcode(code))return;try{JSONObject links=barcodeLinks();if(links.length()>=1000&&!links.has(code))return;links.put(code,ingredient);prefs.edit().putString(BARCODE_KEY,links.toString()).apply();}catch(JSONException ignored){}}
 private JSONArray pantryJson(List<PantryMath.Lot> lots)throws JSONException{JSONArray a=new JSONArray();for(PantryMath.Lot l:lots)a.put(new JSONObject().put("id",l.id).put("ingredient",l.ingredient).put("quantity",l.quantity).put("expiry",l.expiry));return a;}
 private void confirmConsumption(JSONObject recipe,int portions){
  if(recipe==null)return;Map<String,Double> need=recipeNeed(recipe,portions);PantryMath.Allocator allocation=new PantryMath.Allocator(pantryLots);Map<String,Double> used=new LinkedHashMap<>();String today=PantryMath.today();for(Map.Entry<String,Double> e:need.entrySet()){double n=e.getValue()-allocation.take(e.getKey(),e.getValue(),today);if(n>PantryMath.EPS)used.put(e.getKey(),n);}
  LinearLayout w=col();note(w,"Confirmă doar dacă ai folosit efectiv ingredientele din frigider pentru "+portions+" porții. Loturile cu dată depășită nu sunt folosite.");for(Map.Entry<String,Double> e:used.entrySet()){JSONObject ing=ingredients.get(e.getKey());note(w,ing.optString("name")+" · −"+quantity(e.getValue())+" "+ing.optString("unit"));}if(used.isEmpty())note(w,"Nu există cantități disponibile de scăzut.");
  ArrayList<Integer> slots=new ArrayList<>();ArrayList<String> names=new ArrayList<>();slots.add(-1);names.add("Preparată în afara planului");if(portions==people){for(int i=0;i<planSlots.length;i++)if(recipe.optString("id").equals(planSlots[i])&&!slotCooked(i)){slots.add(i);names.add("Ziua "+(i/mealsPerDay+1)+" · "+mealLabels[i%mealsPerDay]);}}
  smallSection(w,"Ce masă ai preparat?");Spinner selection=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names);selection.setAdapter(adapter);w.addView(selection);note(w,"Dacă selectezi o masă din plan, aceasta nu mai apare în necesarul de cumpărături. Pentru alte porții, masa nu este marcată automat.");
  android.app.Dialog[] d=new android.app.Dialog[1];button(w,"Confirmă consumul",true,()->{if(applyConsumption(recipe,portions,used,allocation,slots.get(selection.getSelectedItemPosition()))){d[0].dismiss();renderRecipe();notifyUser("Consumul a fost înregistrat");}});button(w,"Nu modifica inventarul",false,()->d[0].dismiss());ScrollView sc=new ScrollView(this);sc.addView(w);LinearLayout wrap=col();wrap.addView(sc,new LinearLayout.LayoutParams(-1,Math.min(dp(490),getResources().getDisplayMetrics().heightPixels*2/3)));d[0]=sheet("Actualizează frigiderul",wrap);
 }
 private boolean applyConsumption(JSONObject recipe,int portions,Map<String,Double> used,PantryMath.Allocator allocation,int slot){
  if(used.isEmpty()&&slot<0){notifyUser("Nu există ingrediente sau o masă de înregistrat");return false;}
  ArrayList<PantryMath.Lot> next=new ArrayList<>();for(PantryMath.Lot l:pantryLots){double q=allocation.remaining.getOrDefault(l.id,l.quantity);if(q>PantryMath.EPS)next.add(new PantryMath.Lot(l.id,l.ingredient,q,l.expiry));}
  Set<String> completed=new HashSet<>(cookedSlots);if(slot>=0){if(slotCooked(slot)||!recipe.optString("id").equals(planSlots[slot]))return false;completed.add(slotKey(slot));}
  long estimated=0;int priced=0;for(Map.Entry<String,Double> e:used.entrySet()){Quote q=quote(e.getKey(),e.getValue());if(q!=null&&!q.stale){estimated+=q.amount.usedBani;priced++;}}
  try{JSONArray history=consumptionHistory(),updated=new JSONArray();updated.put(new JSONObject().put("recipe",recipe.optString("id")).put("portions",portions).put("time",System.currentTimeMillis()).put("valueBani",estimated).put("priced",priced).put("items",used.size()));for(int i=0;i<history.length()&&updated.length()<100;i++)updated.put(history.getJSONObject(i));
   if(!prefs.edit().putString(PANTRY_KEY,pantryJson(next).toString()).putStringSet(COOKED_KEY,completed).putString(CONSUMPTION_KEY,updated.toString()).commit()){notifyUser("Salvarea nu a reușit");return false;}
   pantryLots.clear();pantryLots.addAll(next);cookedSlots.clear();cookedSlots.addAll(completed);checked.clear();saveShoppingChecks();CulinaryReminders.reschedule(this);publishWidgetPlan();CulinaryReminders.expiryDigest(this,false);updateNotificationBadge();return true;
  }catch(Exception e){notifyUser("Consumul nu a fost salvat");return false;}
 }
 private void savingsPage(){
  LinearLayout w=col();Map<String,Double> full=new LinkedHashMap<>();for(int i=0;i<planSlots.length;i++)if(!slotCooked(i))for(Map.Entry<String,Double> e:recipeNeed(recipes.get(planSlots[i]),people).entrySet())full.put(e.getKey(),full.getOrDefault(e.getKey(),0.0)+e.getValue());Map<String,Double> missing=planShoppingNeed();long avoided=0;int known=0,total=0;
  for(Map.Entry<String,Double> e:full.entrySet()){double left=missing.getOrDefault(e.getKey(),0.0);if(e.getValue()-left<=PantryMath.EPS)continue;total++;Quote q=quote(e.getKey(),e.getValue());if(q!=null&&!q.stale){known++;long remaining=left<=PantryMath.EPS?0:BasketMath.calculate(left,q.record.optDouble("pack_quantity"),q.record.optLong("price_bani")).checkoutBani;avoided+=Math.max(0,q.amount.checkoutBani-remaining);}}
  LinearLayout hero=card(w);hero.setBackground(bg(GREEN,21,false));hero.addView(text("CUMPĂRĂTURI EVITATE · ESTIMARE",11,0xffd5e4d8,true));gap(hero,8);hero.addView(text(total==0?"0 lei":known==0?"Date insuficiente":money(avoided),30,WHITE,true));gap(hero,5);hero.addView(text(known+"/"+total+" ingrediente acoperite cu prețuri disponibile",12,0xffd5e4d8,false));note(w,"Diferența dintre ambalajele necesare cu și fără inventar, folosind același preț recent. Nu reprezintă bani încasați sau economie confirmată.");
  JSONArray history=consumptionHistory();long value=0;int priced=0,items=0;for(int i=0;i<history.length();i++){JSONObject h=history.optJSONObject(i);if(h!=null){value+=h.optLong("valueBani");priced+=h.optInt("priced");items+=h.optInt("items");}}LinearLayout c=card(w);c.addView(text("Ingrediente folosite din frigider",17,GREEN,true));gap(c,6);c.addView(text(priced==0?"Fără valori confirmabile":money(value),24,DARK,true));note(c,history.length()+" preparări înregistrate · "+priced+"/"+items+" ingrediente cu preț");note(c,"Valoare estimată de înlocuire, nu economie reală. Istoric limitat la ultimele 100 de preparări.");
  for(int i=0;i<Math.min(15,history.length());i++){JSONObject h=history.optJSONObject(i);if(h==null)continue;JSONObject recipe=recipes.get(h.optString("recipe"));LinearLayout item=card(w);item.addView(text(recipe==null?"Rețetă":recipe.optString("title"),15,DARK,true));note(item,historyDate(h.optLong("time"))+" · "+h.optInt("portions")+" porții · "+(h.optInt("priced")==0?"Prețuri necunoscute":money(h.optLong("valueBani"))+" estimat"));}
  ScrollView sc=new ScrollView(this);sc.addView(w);LinearLayout wrap=col();wrap.addView(sc,new LinearLayout.LayoutParams(-1,Math.min(dp(530),getResources().getDisplayMetrics().heightPixels*2/3)));sheet("Economiile mele",wrap);
 }

 private String pantrySearch="";
 private final ArrayList<PantryMath.Lot> pantryLots=new ArrayList<>();
 private static final String PANTRY_KEY="pantryLotsV1";
 private void loadPantry(){
  shoppingExtras.clear();try{shoppingExtras.putAll(parseExtras(prefs.getString(EXTRA_KEY,"{}")));}catch(Exception e){android.util.Log.w("Culinary","Invalid extra shopping data",e);}cookedSlots.clear();cookedSlots.addAll(prefs.getStringSet(COOKED_KEY,Collections.emptySet()));pantryLots.clear();try{pantryLots.addAll(parsePantry(prefs.getString(PANTRY_KEY,"[]")));}catch(Exception e){android.util.Log.w("Culinary","Invalid pantry data",e);}
 }
 private ArrayList<PantryMath.Lot> parsePantry(String raw)throws JSONException{
  JSONArray arr=new JSONArray(raw);if(arr.length()>500)throw new JSONException("Inventar prea mare");ArrayList<PantryMath.Lot> result=new ArrayList<>();Set<String> ids=new HashSet<>();
  for(int j=0;j<arr.length();j++){JSONObject x=arr.getJSONObject(j);String id=x.getString("id"),ingredient=x.getString("ingredient"),expiry=x.optString("expiry","");double qty=x.getDouble("quantity");if(!id.matches("[A-Za-z0-9_-]{1,80}")||!ids.add(id)||!ingredients.containsKey(ingredient)||!Double.isFinite(qty)||qty<=0||qty>1000000||(!expiry.isEmpty()&&!PantryMath.validDate(expiry)))throw new JSONException("Lot invalid");result.add(new PantryMath.Lot(id,ingredient,qty,expiry));}return result;
 }
 private void savePantry(){
  JSONArray arr=new JSONArray();try{for(PantryMath.Lot l:pantryLots)arr.put(new JSONObject().put("id",l.id).put("ingredient",l.ingredient).put("quantity",l.quantity).put("expiry",l.expiry));prefs.edit().putString(PANTRY_KEY,arr.toString()).apply();}catch(JSONException e){throw new IllegalStateException(e);}
  // Checked shopping items depend on the exact missing quantities; never silently retain an obsolete check.
  checked.clear();saveShoppingChecks();CulinaryReminders.reschedule(this);CulinaryReminders.expiryDigest(this,false);updateNotificationBadge();
 }
 private LinkedHashMap<String,Double> recipeNeed(JSONObject recipe,int portions){
  LinkedHashMap<String,Double> result=new LinkedHashMap<>();if(recipe==null)return result;JSONArray arr=recipe.optJSONArray("ingredients");if(arr==null)return result;
  for(int i=0;i<arr.length();i++){JSONObject x=arr.optJSONObject(i);if(x==null)continue;String id=x.optString("id");double q=x.optDouble("quantity",0)*portions/Math.max(1,recipe.optInt("servings",2));if(id.equals("i150")||!ingredients.containsKey(id)||!Double.isFinite(q)||q<=0)continue;result.put(id,result.getOrDefault(id,0.0)+q);}return result;
 }
 private LinkedHashMap<String,Double> planShoppingNeed(){return planShoppingNeed(pantryLots);}
 private LinkedHashMap<String,Double> planShoppingNeed(List<PantryMath.Lot> inventory){
  LinkedHashMap<String,Double> missing=new LinkedHashMap<>();PantryMath.Allocator allocator=new PantryMath.Allocator(inventory);String today=PantryMath.today();long start=prefs.getLong("planStartDate",System.currentTimeMillis());
  for(int i=0;i<planSlots.length;i++){if(slotCooked(i))continue;String date=PantryMath.plusDays(start,i/Math.max(1,mealsPerDay));if(date.compareTo(today)<0)date=today;JSONObject recipe=recipes.get(planSlots[i]);for(Map.Entry<String,Double> item:recipeNeed(recipe,people).entrySet()){double left=allocator.take(item.getKey(),item.getValue(),date);if(left>PantryMath.EPS)missing.put(item.getKey(),missing.getOrDefault(item.getKey(),0.0)+left);}}
  return missing;
 }
 private LinkedHashMap<String,Double> shoppingNeed(){LinkedHashMap<String,Double> missing=planShoppingNeed();for(Map.Entry<String,Double> e:shoppingExtras.entrySet())missing.put(e.getKey(),missing.getOrDefault(e.getKey(),0.0)+e.getValue());return missing;}
 private int soonCount(){int count=0;String today=PantryMath.today(),soon=PantryMath.plusDays(System.currentTimeMillis(),3);for(PantryMath.Lot lot:pantryLots)if(!lot.expiry.isEmpty()&&lot.expiry.compareTo(today)>=0&&lot.expiry.compareTo(soon)<=0)count++;return count;}
 private int expiredCount(){int count=0;String today=PantryMath.today();for(PantryMath.Lot l:pantryLots)if(!l.expiry.isEmpty()&&l.expiry.compareTo(today)<0)count++;return count;}
 private void openPantry(){storeViewPosition();financeOpen=false;compareOpen=false;compareStore=-1;notificationsOpen=false;pantryOpen=true;pantryIdeas=false;pantrySearch="";restoreScroll=false;render();}
 private void closePantry(){if(pantryIdeas){pantryIdeas=false;render();return;}pantryOpen=false;restoreScroll=true;render();}
 private String lotStatus(PantryMath.Lot l){if(l.expiry.isEmpty())return "Fără dată introdusă";String today=PantryMath.today();if(l.expiry.compareTo(today)<0)return "Dată depășită · nu se scade din cumpărături";if(l.expiry.equals(today))return "Expiră astăzi";if(l.expiry.compareTo(PantryMath.plusDays(System.currentTimeMillis(),3))<=0)return "Expiră curând · "+l.expiry;return "Expiră: "+l.expiry;}
 private void pantryHeading(String title,String description){
  LinearLayout top=row();top.addView(action("‹",false,this::closePantry),new LinearLayout.LayoutParams(dp(44),dp(44)));gapHorizontal(top,10);top.addView(text(title,25,DARK,true),new LinearLayout.LayoutParams(0,-2,1));body.addView(top);gap(body,8);subtitle(body,description);
 }
 private void pantryPage(){
  if(pantryIdeas){pantryRecommendations();return;}pantryHeading("Frigiderul meu","Organizează ingredientele din frigider, congelator și cămară.");
  LinearLayout hero=card(body);hero.setBackground(bg(GREEN,22,false));hero.addView(text("INVENTARUL TĂU",11,0xffd5e4d8,true));gap(hero,10);LinearLayout stats=row();String[] values={""+pantryLots.size(),""+soonCount(),""+expiredCount()};String[] labels={"Loturi","Expiră curând","Date depășite"};for(int i=0;i<3;i++){LinearLayout metric=col();metric.addView(text(values[i],26,WHITE,true));metric.addView(text(labels[i],11,0xffd5e4d8,false));stats.addView(metric,new LinearLayout.LayoutParams(0,-2,1));}hero.addView(stats);gap(hero,14);hero.addView(action("+ Adaugă ingredient",false,this::choosePantryIngredient),new LinearLayout.LayoutParams(-1,-2));gap(hero,8);hero.addView(action("Scanează cod de bare",false,this::scanProduct),new LinearLayout.LayoutParams(-1,-2));gap(hero,6);hero.addView(action("Introdu codul manual",false,this::manualBarcode),new LinearLayout.LayoutParams(-1,-2));gap(hero,8);hero.addView(action("Ce pot găti?",false,()->{pantryIdeas=true;render();}),new LinearLayout.LayoutParams(-1,-2));
  button(body,"Economiile mele",false,this::savingsPage);if(expiredCount()>0)note(body,"Verifică produsele cu date depășite. Nu sunt recomandate și nu sunt scăzute din lista de cumpărături.");
  if(pantryLots.isEmpty()){emptyState(body,"Frigiderul este gol","Adaugă ce ai acasă și vom calcula ce mai trebuie să cumperi.","Adaugă primul ingredient",this::choosePantryIngredient);return;}
  EditText search=accountField("Caută în frigider…",pantrySearch,android.text.InputType.TYPE_CLASS_TEXT);body.addView(search);gap(body,10);LinearLayout list=col();body.addView(list);
  Runnable draw=()->{list.removeAllViews();ArrayList<PantryMath.Lot> items=new ArrayList<>(pantryLots);items.sort(Comparator.comparing((PantryMath.Lot x)->x.expiry.isEmpty()?"9999-12-31":x.expiry).thenComparing(x->ingredients.get(x.ingredient).optString("name")));int shown=0;for(PantryMath.Lot l:items){JSONObject ing=ingredients.get(l.ingredient);if(ing==null||!normalize(ing.optString("name")).contains(normalize(pantrySearch)))continue;shown++;LinearLayout c=card(list);LinearLayout r=row();ImageView icon=new ImageView(this);icon.setImageDrawable(new NavIcon(12,GREEN));icon.setPadding(dp(9),dp(9),dp(9),dp(9));icon.setBackground(bg(SOFT,13,false));r.addView(icon,new LinearLayout.LayoutParams(dp(42),dp(42)));gapHorizontal(r,12);LinearLayout labelsCol=col();labelsCol.addView(text(ing.optString("name"),16,DARK,true));gap(labelsCol,3);labelsCol.addView(text(quantity(l.quantity)+" "+ing.optString("unit"),14,GREEN,true));gap(labelsCol,3);labelsCol.addView(text(lotStatus(l),12,!l.expiry.isEmpty()&&l.expiry.compareTo(PantryMath.today())<0?0xff9a412d:MUTED,false));r.addView(labelsCol,new LinearLayout.LayoutParams(0,-2,1));r.addView(text("›",24,MUTED,false));c.addView(r);ripple(c,false);c.setOnClickListener(v->editPantryLot(l.ingredient,l));}if(shown==0)note(list,"Nu există ingrediente care să corespundă căutării.");};
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence x,int a,int b,int c){}public void onTextChanged(CharSequence x,int a,int b,int c){pantrySearch=x.toString();draw.run();}public void afterTextChanged(Editable e){}});draw.run();
  note(body,"Cantități introduse manual. Respectă eticheta și condițiile de păstrare; o dată neexpirată nu garantează siguranța alimentară.");
 }
 private void choosePantryIngredient(){choosePantryIngredient(null);}
 private void choosePantryIngredient(String barcode){
  if(pantryLots.size()>=500){notifyUser("Inventarul are limita de 500 de loturi");return;}
  LinearLayout w=col();EditText input=accountField("Caută ingredient…","",android.text.InputType.TYPE_CLASS_TEXT);w.addView(input);gap(w,8);ListView list=new ListView(this);w.addView(list,new LinearLayout.LayoutParams(-1,Math.min(dp(370),getResources().getDisplayMetrics().heightPixels/2)));ArrayList<String> ids=new ArrayList<>();ArrayList<String> names=new ArrayList<>();ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,names);list.setAdapter(adapter);
  Runnable draw=()->{ids.clear();names.clear();String q=normalize(input.getText().toString());for(JSONObject ing:ingredients.values()){String id=ing.optString("id");if(id.equals("i150")||!normalize(ing.optString("name")).contains(q))continue;ids.add(id);}ids.sort(Comparator.comparing(id->normalize(ingredients.get(id).optString("name"))));for(String id:ids){JSONObject ing=ingredients.get(id);names.add(ing.optString("name")+" · "+ing.optString("unit"));}adapter.notifyDataSetChanged();};
  input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence x,int a,int b,int c){}public void onTextChanged(CharSequence x,int a,int b,int c){draw.run();}public void afterTextChanged(Editable e){}});draw.run();android.app.Dialog[] d=new android.app.Dialog[1];list.setOnItemClickListener((parent,view,position,id)->{String ingredient=ids.get(position);d[0].dismiss();editPantryLot(ingredient,null,barcode);});d[0]=sheet("Alege ingredientul",w);
 }
 private void editPantryLot(String id,PantryMath.Lot existing){editPantryLot(id,existing,null);}
 private void editPantryLot(String id,PantryMath.Lot existing,String barcode){
  if(existing==null&&pantryLots.size()>=500){notifyUser("Inventarul are limita de 500 de loturi");return;}JSONObject ing=ingredients.get(id);if(ing==null)return;LinearLayout w=col();note(w,"Cantitate disponibilă în unitatea catalogului: "+ing.optString("unit")+". Poți adăuga mai multe loturi cu date diferite.");
  EditText qty=accountField("Cantitate ("+ing.optString("unit")+")",existing==null?"":String.valueOf(existing.quantity),android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);w.addView(qty);gap(w,12);String[] expiry={existing==null?"":existing.expiry};TextView date=action(expiry[0].isEmpty()?"Alege data expirării (opțional)":expiry[0],false,()->{});date.setOnClickListener(v->{Calendar now=Calendar.getInstance();new android.app.DatePickerDialog(this,(picker,y,m,d)->{expiry[0]=String.format(Locale.ROOT,"%04d-%02d-%02d",y,m+1,d);date.setText(expiry[0]);},now.get(Calendar.YEAR),now.get(Calendar.MONTH),now.get(Calendar.DAY_OF_MONTH)).show();});w.addView(date);gap(w,6);button(w,"Fără dată de expirare",false,()->{expiry[0]="";date.setText("Alege data expirării (opțional)");});android.app.Dialog[] dialog=new android.app.Dialog[1];
  button(w,existing==null?"Adaugă în frigider":"Salvează cantitatea",true,()->{double amount;try{amount=Double.parseDouble(qty.getText().toString().trim().replace(',','.'));if(!Double.isFinite(amount)||amount<=0||amount>1000000)throw new NumberFormatException();}catch(Exception e){qty.setError("Introdu o cantitate pozitivă, maximum 1.000.000");return;}if(existing!=null)pantryLots.remove(existing);pantryLots.add(new PantryMath.Lot(existing==null?UUID.randomUUID().toString():existing.id,id,amount,expiry[0]));savePantry();if(barcode!=null)rememberBarcode(barcode,id);dialog[0].dismiss();render();notifyUser("Inventarul a fost actualizat");});
  if(existing!=null)button(w,"Elimină lotul",false,()->{dialog[0].dismiss();LinearLayout confirm=col();note(confirm,"Elimini acest lot din frigider. Lista de cumpărături va fi recalculată.");android.app.Dialog[] d=new android.app.Dialog[1];button(confirm,"Elimină",true,()->{pantryLots.remove(existing);savePantry();d[0].dismiss();render();});d[0]=sheet("Elimină ingredientul?",confirm);});note(w,"Modificarea inventarului recalculează lista și resetează bifările produselor.");dialog[0]=sheet(ing.optString("name"),w);
 }
 private static final class PantryMatch {JSONObject recipe;int missing,total,urgent;double coverage;}
 private void pantryRecommendations(){
  pantryHeading("Ce pot găti?","Rețete pentru "+people+" persoane, compatibile cu dieta și echipamentele tale.");if(pantryLots.isEmpty()){emptyState(body,"Adaugă ingrediente","Recomandările apar când ai ingrediente în inventar.","Adaugă ingredient",this::choosePantryIngredient);return;}
  String today=PantryMath.today(),soon=PantryMath.plusDays(System.currentTimeMillis(),3);Set<String> urgent=new HashSet<>();for(PantryMath.Lot l:pantryLots)if(!l.expiry.isEmpty()&&PantryMath.usable(l,today)&&l.expiry.compareTo(soon)<=0)urgent.add(l.ingredient);
  ArrayList<PantryMatch> matches=new ArrayList<>();for(JSONObject recipe:recipes.values()){if(!dietAllowed(recipe)||!equipmentAllowed(recipe)||(cookLimit>0&&recipe.optInt("minutes")>cookLimit))continue;Map<String,Double> needs=recipeNeed(recipe,people);if(needs.isEmpty())continue;PantryMath.Allocator a=new PantryMath.Allocator(pantryLots);PantryMatch m=new PantryMatch();m.recipe=recipe;m.total=needs.size();double fraction=0;for(Map.Entry<String,Double> e:needs.entrySet()){double missing=a.take(e.getKey(),e.getValue(),today);if(missing>PantryMath.EPS)m.missing++;double covered=Math.max(0,1-missing/e.getValue());fraction+=covered;if(covered>0&&urgent.contains(e.getKey()))m.urgent++;}m.coverage=fraction/m.total;if(m.coverage>PantryMath.EPS)matches.add(m);}
  matches.sort(Comparator.comparingInt((PantryMatch m)->m.missing==0?0:1).thenComparing(Comparator.comparingDouble((PantryMatch m)->m.coverage).reversed()).thenComparing(Comparator.comparingInt((PantryMatch m)->m.urgent).reversed()).thenComparingInt(m->m.recipe.optInt("minutes")));
  int full=0;for(PantryMatch m:matches)if(m.missing==0)full++;note(body,full+" rețete cu toate ingredientele disponibile · "+matches.size()+" potriviri parțiale sau complete.");if(matches.isEmpty()){emptyState(body,"Nicio potrivire","Adaugă ingrediente sau ajustează preferințele alimentare.",null,null);return;}
  for(int i=0;i<Math.min(25,matches.size());i++){PantryMatch m=matches.get(i);LinearLayout c=card(body);LinearLayout row=row();row.addView(photo(m.recipe,84,72));gapHorizontal(row,10);LinearLayout labels=col();labels.addView(text(m.missing==0?"POȚI GĂTI ACUM":m.missing+" ingrediente lipsă",11,GREEN,true));gap(labels,4);labels.addView(text(m.recipe.optString("title"),16,DARK,true));gap(labels,4);labels.addView(text(Math.round(m.coverage*100)+"% din cantitățile necesare · "+m.recipe.optInt("minutes")+" min",12,MUTED,false));if(m.urgent>0)labels.addView(text("Folosește ingrediente care expiră curând",11,GREEN,true));row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));c.addView(row);button(c,"Vezi rețeta și ingredientele",false,()->detail(m.recipe));}
  note(body,"Primele 25 de potriviri. Procentele sunt media proporțiilor disponibile per ingredient, nu valori nutriționale. Verifică siguranța și prospețimea înainte de gătit.");
 }

 private int profileSection=0, settingsEditor=-1;
 private boolean notificationsOpen=false, unreadOnly=false;
 private String editorStartKey="";
 private String displayName(){return prefs.getString("accountName","").trim();}
 private String accountEmail(){return prefs.getString("accountEmail","").trim();}
 private String dietLabel(){switch(diet){case "vegetarian":return "Vegetarian";case "no_pork":return "Fără porc";case "pescatarian":return "Pescatarian";default:return "Fără restricții";}}
 private String goalLabel(){switch(goal){case "light":return "Mese ușoare";case "protein":return "Mai multe proteine";case "budget":return "Economie";default:return "Echilibrat";}}
 private FrameLayout headerIcon(int index,String desc,Runnable click){
  FrameLayout frame=new FrameLayout(this);frame.setBackground(bg(SOFT,15,false));frame.setContentDescription(desc);ripple(frame,false);ImageView icon=new ImageView(this);icon.setImageDrawable(new NavIcon(index,GREEN));frame.addView(icon,new FrameLayout.LayoutParams(dp(23),dp(23),Gravity.CENTER));frame.setOnClickListener(v->{haptic(frame);click.run();});return frame;
 }
 private void goProfile(int section){storeViewPosition();financeOpen=false;compareOpen=false;compareStore=-1;pantryOpen=false;pantryIdeas=false;notificationsOpen=false;profileSection=section;tab=4;restoreScroll=false;render();enter(body,5);}
 private void settingsPage(int section){if(busy)return;settingsEditor=section;editorStartKey=planKey();onboarding=section;displayedSetupStep=-1;setupScroll=null;renderSetup();}
 private void closeSettings(){
  if(settingsEditor<0)return;settingsEditor=-1;displayedSetupStep=-1;setupScroll=null;save();if(!editorStartKey.equals(planKey())){regenerate();}else{tab=4;render();}
 }
 private void settingRow(LinearLayout card,int icon,String title,String desc,Runnable callback){
  if(card.getChildCount()>0)line(card);LinearLayout item=row();item.setMinimumHeight(dp(66));item.setPadding(dp(6),dp(11),dp(6),dp(11));FrameLayout badge=new FrameLayout(this);badge.setBackground(bg(SOFT,13,false));ImageView pic=new ImageView(this);pic.setImageDrawable(new NavIcon(icon,GREEN));badge.addView(pic,new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.CENTER));item.addView(badge,new LinearLayout.LayoutParams(dp(42),dp(42)));gapHorizontal(item,12);
  LinearLayout label=col();label.addView(text(title,15,DARK,true));if(desc!=null&&!desc.isEmpty()){gap(label,3);label.addView(text(desc,12,MUTED,false));}item.addView(label,new LinearLayout.LayoutParams(0,-2,1));item.addView(text("›",24,MUTED,false));ripple(item,false);item.setOnClickListener(v->{haptic(item);callback.run();});card.addView(item,new LinearLayout.LayoutParams(-1,-2));
 }
 private LinearLayout groupCard(String label){if(label!=null&&!label.isEmpty()){gap(body,6);body.addView(text(label,12,GREEN,true));gap(body,8);}LinearLayout c=card(body);c.setPadding(dp(12),dp(2),dp(12),dp(2));return c;}
 private void pageTitle(String title,String description){
  LinearLayout top=row();top.addView(action("‹",false,()->goProfile(0)),new LinearLayout.LayoutParams(dp(44),dp(44)));gapHorizontal(top,10);top.addView(text(title,24,DARK,true),new LinearLayout.LayoutParams(0,-2,1));body.addView(top);gap(body,8);subtitle(body,description);
 }
 private EditText accountField(String hint,String current,int inputType){EditText field=new EditText(this);field.setSingleLine(true);field.setTextSize(15);field.setTextColor(DARK);field.setHint(hint);field.setText(current);field.setInputType(inputType);field.setPadding(dp(12),dp(12),dp(12),dp(12));field.setBackground(bg(CREAM,13,true));return field;}
 private void editAccount(){
  LinearLayout wrap=col();smallSection(wrap,"Nume afișat");EditText name=accountField("Numele tău",displayName(),android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(60)});wrap.addView(name);gap(wrap,14);smallSection(wrap,"Email (opțional)");EditText email=accountField("nume@exemplu.ro",accountEmail(),android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);email.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(150)});wrap.addView(email);gap(wrap,10);note(wrap,"Informațiile sunt salvate numai pe telefon. Emailul nu este verificat și nu este folosit pentru autentificare.");
  android.app.Dialog[] d=new android.app.Dialog[1];button(wrap,"Salvează detaliile",true,()->{String e=email.getText().toString().trim();if(!e.isEmpty()&&!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()){email.setError("Introdu o adresă validă");return;}prefs.edit().putString("accountName",name.getText().toString().trim()).putString("accountEmail",e).apply();d[0].dismiss();render();notifyUser("Detaliile profilului au fost salvate");});d[0]=sheet("Detalii cont",wrap);
 }
 private void profileHero(){
  LinearLayout hero=card(body);hero.setBackground(bg(GREEN,23,false));hero.setPadding(dp(18),dp(19),dp(18),dp(17));LinearLayout r=row();FrameLayout avatar=new FrameLayout(this);avatar.setBackground(bg(0xffdce9d3,40,false));String name=displayName();if(name.isEmpty()){ImageView iv=new ImageView(this);iv.setImageDrawable(new NavIcon(4,GREEN));avatar.addView(iv,new FrameLayout.LayoutParams(dp(32),dp(32),Gravity.CENTER));}else{String initials=new String(Character.toChars(name.codePointAt(0))).toUpperCase(Locale.ROOT);avatar.addView(centered(initials,30,GREEN,true),new FrameLayout.LayoutParams(-1,-1));}r.addView(avatar,new LinearLayout.LayoutParams(dp(64),dp(64)));gapHorizontal(r,14);LinearLayout info=col();info.addView(text(name.isEmpty()?"Profilul meu":name,23,WHITE,true));gap(info,4);info.addView(text(accountEmail().isEmpty()?"Cont local · pe acest telefon":accountEmail(),12,0xffd5e4d8,false));r.addView(info,new LinearLayout.LayoutParams(0,-2,1));hero.addView(r);gap(hero,14);hero.addView(text("VERSIUNE DE TEST · FĂRĂ PLĂȚI",11,0xffb9d2a5,true));gap(hero,10);TextView edit=action("Editează profilul",false,this::editAccount);hero.addView(edit,new LinearLayout.LayoutParams(-1,-2));
 }
 private void profileDetails(){
  switch(profileSection){
   case 1:{pageTitle("Detalii cont","Identitatea ta în Culinary.");profileHero();LinearLayout c=groupCard("INFORMAȚII");settingRow(c,4,"Nume afișat",displayName().isEmpty()?"Necompletat":displayName(),this::editAccount);settingRow(c,6,"Email",accountEmail().isEmpty()?"Opțional":accountEmail(),this::editAccount);note(body,"Nu există autentificare online, parolă sau sincronizare în cloud în această versiune.");break;}
   case 2:{pageTitle("Setări cont","Confidențialitate, date și abonament.");LinearLayout c=groupCard("DATELE TALE");settingRow(c,4,"Detalii cont","Editează numele și emailul",()->goProfile(1));settingRow(c,7,"Backup și restaurare","Exportă sau importă datele locale",this::backupCenter);LinearLayout a=groupCard("ABONAMENT");settingRow(a,8,"Culinary Premium","Versiune de test · fără plată",()->{LinearLayout panel=col();note(panel,"Preț propus la lansare: 5 lei/lună, fără reclame. Nu există plăți active. Google Play Billing nu este implementat.");sheet("Abonament",panel);});note(body,"Profilul este local; schimbarea parolei și deconectarea vor fi disponibile doar după implementarea autentificării.");break;}
   case 3:{pageTitle("Setări meniuri","Configurează planul fără să refaci configurarea completă.");LinearLayout c=groupCard("PLANIFICARE");settingRow(c,3,"Supermarket",stores.get(store),()->settingsPage(0));settingRow(c,8,"Buget, persoane și perioadă",budget+" lei · "+people+" persoane · "+days+" zile",()->settingsPage(1));settingRow(c,2,"Mese, timp și varietate",mealsPerDay+" mese/zi · "+(cookLimit==0?"Oricât":cookLimit+" min"),()->settingsPage(7));LinearLayout a=groupCard("GUSTURI");settingRow(a,9,"Obiectiv alimentar",goalLabel(),()->settingsPage(2));settingRow(a,1,"Bucătării preferate",selected.isEmpty()?"Toate bucătăriile":selected.size()+" selectate",()->settingsPage(3));settingRow(a,9,"Dietă și alergeni",dietLabel(),()->settingsPage(4));break;}
   case 4:{pageTitle("Preferințe alimentare","Personalizează ingredientele și reperele nutriționale.");LinearLayout c=groupCard("ALIMENTAȚIE");settingRow(c,9,"Dietă și alergeni",dietLabel()+" · "+avoid.size()+" excluderi",()->settingsPage(4));settingRow(c,1,"Ingrediente preferate sau excluse",preferredIngredients.size()+" preferate · "+excludedIngredients.size()+" excluse",()->settingsPage(4));settingRow(c,4,"Profil nutrițional",adultProfile?(targetKcal>0?targetKcal+" kcal/zi":"Profil adult"):"Neconfigurat",()->settingsPage(5));settingRow(c,9,"Obiective și priorități",goalLabel(),()->settingsPage(2));break;}
   case 5:{pageTitle("Bucătăria mea","Rețete, echipamente și meniuri salvate.");LinearLayout c=groupCard("ORGANIZARE");settingRow(c,12,"Frigiderul meu",pantryLots.size()+" loturi de ingrediente",this::openPantry);settingRow(c,8,"Economiile mele","Estimări și istoric de consum",this::savingsPage);settingRow(c,3,"Istoric cumpărături","Transferuri și sume plătite",this::purchaseHistory);settingRow(c,8,"Buget și cheltuieli","Rapoarte, bonuri și buget lunar",this::openFinance);settingRow(c,3,"Compară supermarketurile","Coșuri și prețuri datate",this::openComparison);settingRow(c,9,"Echipamente de gătit",equipment.size()+" selectate",()->settingsPage(6));settingRow(c,10,"Rețete favorite",favorites.size()+" salvate",()->{onlyFavorites=true;query="";exploreMeal="all";exploreFood="all";exploreCuisines.clear();switchTab(1);});settingRow(c,2,"Calendar alimentar",days+" zile planificate",this::calendarOverview);settingRow(c,7,"Istoric meniuri",menuHistory().length()+" meniuri salvate",this::showHistory);break;}
   case 6:{pageTitle("Aplicație","Ajutor, informații și opțiuni locale.");LinearLayout c=groupCard("PREFERINȚE");settingRow(c,2,"Widget pentru ecranul principal","Meniul zilei și scurtături",this::widgetSettings);settingRow(c,5,"Notificări pe telefon","Meniu zilnic, cumpărături, temporizator",this::reminderSettings);settingRow(c,5,"Centrul de notificări","Meniuri, cumpărături și gătit",this::showNotifications);settingRow(c,3,"Importă catalog de prețuri","Date de prețuri din fișier",this::importPriceFile);LinearLayout a=groupCard("ASISTENȚĂ");settingRow(a,11,"Tutorial Culinary","Descoperă funcțiile aplicației",this::startTutorial);settingRow(a,11,"Diagnostic de performanță","Timpi reali de procesare",this::showDiagnostics);settingRow(a,11,"Despre Culinary","Versiunea 0.31.3-dev",()->{LinearLayout w=col();note(w,"Culinary · versiune de test. Catalog local: "+recipes.size()+" rețete și "+ingredients.size()+" ingrediente. Adaptările rețetelor nu sunt testate practic. Prețurile nu sunt live.");sheet("Despre Culinary",w);});break;}
  }
 }

 private final ArrayList<View> tutorialTargets=new ArrayList<>();
 private View tutorialOverlay;
 private int tutorialStep;
 private boolean tutorialRunning;
 private static final int EXPORT_BACKUP=820, IMPORT_BACKUP=821;
 private JSONArray notifications(){try{JSONArray all=new JSONArray(prefs.getString("localNotificationsV1","[]")),out=new JSONArray();for(int i=0;i<all.length();i++){JSONObject x=all.optJSONObject(i);if(x==null)continue;String category=x.optString("category",CulinaryReminders.category(x.optString("message")));if(category.isEmpty())continue;x.put("category",category);out.put(x);}return out;}catch(Exception e){return new JSONArray();}}
 private void addNotification(String message){String category=CulinaryReminders.category(message);if(category.isEmpty())return;int dest=category.equals("Meniu")?2:category.equals("Cumpărături")?3:1;CulinaryReminders.inbox(this,category,message,"","local:"+message+":"+System.currentTimeMillis()/60000,dest,-1);updateNotificationBadge();}
 private void reminderSettings(){
  LinearLayout w=col();note(w,"Alege ce vrei să primești pe telefon. Implicit, notificările de sistem sunt oprite. Nu trimitem reclame.");
  String[] keys={"notifyDaily","notifyEvening","notifyShopping","notifyTimer","notifyExpiry"},labels={"Meniul zilei · 08:00","Meniul de mâine · 19:00","Cumpărături · 10:00","Temporizatoare de gătit","Anti-risipă · 11:00"},descs={"O singură dată pe zi, dacă există mese planificate.","Opțional, doar dacă există un plan pentru mâine.","Cel mult o dată pentru fiecare plan cu produse nebifate.","Numai pentru un temporizator pornit de tine.","Un rezumat când apar loturi noi care expiră în următoarele 3 zile."};
  Switch[] toggles=new Switch[keys.length];for(int i=0;i<keys.length;i++){LinearLayout c=card(w);Switch sw=new Switch(this);sw.setText(labels[i]);sw.setTextColor(DARK);sw.setChecked(prefs.getBoolean(keys[i],false));c.addView(sw);note(c,descs[i]);toggles[i]=sw;}
  note(w,"Ore orientative: Android poate întârzia notificările din cauza economisirii bateriei.");
  android.app.Dialog[] d=new android.app.Dialog[1];button(w,"Salvează notificările",true,()->{SharedPreferences.Editor ed=prefs.edit();boolean any=false;for(int i=0;i<keys.length;i++){boolean on=toggles[i].isChecked();ed.putBoolean(keys[i],on);any|=on;}ed.apply();d[0].dismiss();if(any&&android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},828);else{CulinaryReminders.reschedule(this);if(any&&!CulinaryReminders.permitted(this)){try{startActivity(new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));}catch(Exception ignored){}}}render();});ScrollView sc=new ScrollView(this);sc.addView(w);LinearLayout container=col();container.addView(sc,new LinearLayout.LayoutParams(-1,Math.min(dp(520),getResources().getDisplayMetrics().heightPixels*2/3)));d[0]=sheet("Notificări pe telefon",container);
 }
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==828){CulinaryReminders.reschedule(this);if(results.length==0||results[0]!=android.content.pm.PackageManager.PERMISSION_GRANTED)notifyUser("Notificările de sistem nu au fost permise");}}
 private void openReminder(android.content.Intent intent){
  if(intent==null||!intent.hasExtra("reminderTab")||!setupDone)return;int dest=intent.getIntExtra("reminderTab",2),day=intent.getIntExtra("reminderDay",-1);String recipe=intent.getStringExtra("reminderRecipe");if(intent.getBooleanExtra("widgetToday",false)){day=WidgetMath.dayIndex(prefs.getLong("planStartDate",0),System.currentTimeMillis(),days);int slot=intent.getIntExtra("widgetSlot",-1);if(recipe!=null&&(day<0||!WidgetMath.date(System.currentTimeMillis()).equals(intent.getStringExtra("widgetDate"))||slot<0||slot>=planSlots.length||slot/mealsPerDay!=day||!recipe.equals(planSlots[slot])))recipe=null;intent.removeExtra("widgetToday");intent.removeExtra("widgetSlot");intent.removeExtra("widgetDate");}settingsEditor=-1;intent.removeExtra("reminderTab");intent.removeExtra("reminderDay");intent.removeExtra("reminderRecipe");if(day>=0&&day<days){dayIndex=day;prefs.edit().putInt("lastDayIndex",dayIndex).apply();}tab=dest==5?0:Math.max(0,Math.min(4,dest));profileSection=0;financeOpen=false;compareOpen=false;compareStore=-1;pantryOpen=dest==5;pantryIdeas=false;notificationsOpen=false;render();if(recipe!=null&&recipes.containsKey(recipe))detail(recipes.get(recipe));
 }
 @Override protected void onNewIntent(android.content.Intent intent){super.onNewIntent(intent);setIntent(intent);if(!busy)openReminder(intent);}

 private void updateNotificationBadge(){if(notificationButton==null)return;JSONArray arr=notifications();int unread=0;for(int i=0;i<arr.length();i++){JSONObject item=arr.optJSONObject(i);if(item!=null&&!item.optBoolean("read"))unread++;}notificationButton.setText(unread>9?"9+":String.valueOf(unread));notificationButton.setVisibility(unread==0?View.GONE:View.VISIBLE);if(notificationButton.getParent() instanceof View)((View)notificationButton.getParent()).setContentDescription("Notificări, "+unread+" necitite");}
 private void showNotifications(){storeViewPosition();financeOpen=false;compareOpen=false;compareStore=-1;pantryOpen=false;pantryIdeas=false;notificationsOpen=true;unreadOnly=false;render();}
 private void closeNotifications(){notificationsOpen=false;restoreScroll=true;render();}
 private void notificationPage(){
  LinearLayout top=row();top.addView(action("‹",false,this::closeNotifications),new LinearLayout.LayoutParams(dp(44),dp(44)));gapHorizontal(top,10);top.addView(text("Notificări",26,DARK,true),new LinearLayout.LayoutParams(0,-2,1));body.addView(top);gap(body,8);subtitle(body,"Meniuri, cumpărături, gătit și anti-risipă. Doar ce contează.");button(body,"Setări notificări pe telefon",false,this::reminderSettings);
  JSONArray arr=notifications();int unread=0;for(int i=0;i<arr.length();i++){JSONObject item=arr.optJSONObject(i);if(item!=null&&!item.optBoolean("read"))unread++;}
  LinearLayout filter=row();filter.addView(action("Toate",!unreadOnly,()->{unreadOnly=false;render();}),new LinearLayout.LayoutParams(0,-2,1));gapHorizontal(filter,8);filter.addView(action("Necitite ("+unread+")",unreadOnly,()->{unreadOnly=true;render();}),new LinearLayout.LayoutParams(0,-2,1));body.addView(filter);gap(body,14);
  if(unread>0)button(body,"Marchează toate ca citite",false,()->{JSONArray items=notifications();for(int i=0;i<items.length();i++){JSONObject n=items.optJSONObject(i);if(n!=null)try{n.put("read",true);}catch(JSONException ignored){}}prefs.edit().putString("localNotificationsV1",items.toString()).apply();render();});
  int shown=0;for(int i=0;i<arr.length();i++){final int index=i;JSONObject item=arr.optJSONObject(i);if(item==null||(unreadOnly&&item.optBoolean("read")))continue;shown++;LinearLayout c=card(body);LinearLayout r=row();ImageView icon=new ImageView(this);icon.setImageDrawable(new NavIcon(item.optString("category").equals("Meniu")?2:item.optString("category").equals("Cumpărături")?3:item.optString("category").equals("Frigider")?12:9,GREEN));icon.setPadding(dp(9),dp(9),dp(9),dp(9));icon.setBackground(bg(SOFT,13,false));r.addView(icon,new LinearLayout.LayoutParams(dp(42),dp(42)));gapHorizontal(r,12);LinearLayout label=col();label.addView(text(item.optString("category"),11,GREEN,true));gap(label,3);label.addView(text(item.optString("message"),15,DARK,!item.optBoolean("read")));if(!item.optString("detail").isEmpty()){gap(label,3);label.addView(text(item.optString("detail"),12,MUTED,false));}gap(label,4);label.addView(text(historyDate(item.optLong("time")),12,MUTED,false));r.addView(label,new LinearLayout.LayoutParams(0,-2,1));if(!item.optBoolean("read"))r.addView(text("●",13,GREEN,true));c.addView(r);ripple(c,false);c.setOnClickListener(w->{JSONArray latest=notifications();JSONObject n=latest.optJSONObject(index);if(n!=null)try{n.put("read",true);prefs.edit().putString("localNotificationsV1",latest.toString()).apply();render();}catch(JSONException ignored){}});
  }if(shown==0)emptyState(body,unreadOnly?"Ești la zi":"Nu ai notificări",unreadOnly?"Nu ai mesaje necitite.":"Confirmările meniurilor și temporizatoarelor apar aici.",null,null);
  if(arr.length()>0)button(body,"Șterge toate notificările",false,()->{LinearLayout w=col();note(w,"Notificările salvate vor fi eliminate definitiv.");android.app.Dialog[] d=new android.app.Dialog[1];button(w,"Șterge",true,()->{prefs.edit().remove("localNotificationsV1").apply();d[0].dismiss();render();});d[0]=sheet("Șterge notificările?",w);});
 }
 private void emptyState(LinearLayout parent,String title,String description,String cta,Runnable action){
  LinearLayout c=card(parent);c.setGravity(Gravity.CENTER_HORIZONTAL);c.setPadding(dp(18),dp(26),dp(18),dp(20));ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.ic_culinary);c.addView(icon,new LinearLayout.LayoutParams(dp(54),dp(54)));gap(c,12);c.addView(centered(title,19,GREEN,true));gap(c,8);c.addView(centered(description,14,MUTED,false));if(action!=null){gap(c,14);button(c,cta,true,action);}
 }
 private void dismissTutorial(boolean completed){
  tutorialRunning=false;if(tutorialOverlay!=null&&tutorialOverlay.getParent() instanceof ViewGroup)((ViewGroup)tutorialOverlay.getParent()).removeView(tutorialOverlay);tutorialOverlay=null;
  if(completed)prefs.edit().putBoolean("tutorialV26Done",true).apply();
 }
 private void startTutorial(){if(busy||!setupDone||tutorialTargets.size()!=5)return;tutorialStep=0;tutorialRunning=true;drawTutorial();}
 private void drawTutorial(){
  if(!tutorialRunning||isDestroyed()||tutorialTargets.size()!=5)return;if(tutorialOverlay!=null&&tutorialOverlay.getParent() instanceof ViewGroup)((ViewGroup)tutorialOverlay.getParent()).removeView(tutorialOverlay);
  ViewGroup decor=(ViewGroup)getWindow().getDecorView();View target=tutorialTargets.get(tutorialStep);if(!target.isAttachedToWindow()){dismissTutorial(false);return;}
  FrameLayout overlay=new FrameLayout(this);overlay.setClickable(true);overlay.setBackgroundColor(0xB0173E30);int[] pos=new int[2],origin=new int[2];target.getLocationOnScreen(pos);decor.getLocationOnScreen(origin);FrameLayout focus=new FrameLayout(this);focus.setBackground(bg(0xfffaf9f5,18,true));LinearLayout copy=col();copy.setGravity(Gravity.CENTER);ImageView symbol=new ImageView(this);symbol.setImageDrawable(new NavIcon(tutorialStep,GREEN));copy.addView(symbol,new LinearLayout.LayoutParams(dp(28),dp(28)));copy.addView(centered(tabs[tutorialStep],11,GREEN,true));focus.addView(copy,new FrameLayout.LayoutParams(-1,-1));FrameLayout.LayoutParams fp=new FrameLayout.LayoutParams(target.getWidth(),target.getHeight());fp.leftMargin=pos[0]-origin[0];fp.topMargin=pos[1]-origin[1];overlay.addView(focus,fp);
  String[] hints={"Vezi nutriția planificată, bugetul și progresul zilnic.","Caută rețete, filtrează ingredientele și salvează favoritele.","Alege zilele și schimbă mesele din planul tău.","Bifează ingredientele și urmărește costurile cunoscute.","Configurează preferințele, istoricul și backup-ul local."};
  LinearLayout panel=col();panel.setPadding(dp(20),dp(18),dp(20),dp(16));panel.setBackground(bg(WHITE,24,false));panel.addView(text("DESCOPERĂ CULINARY · "+(tutorialStep+1)+"/5",11,MUTED,true));gap(panel,8);panel.addView(text(tabs[tutorialStep],24,GREEN,true));gap(panel,8);note(panel,hints[tutorialStep]);gap(panel,8);
  button(panel,tutorialStep==4?"Am înțeles":"Continuă →",true,()->{if(tutorialStep==4)dismissTutorial(true);else{tutorialStep++;drawTutorial();}});button(panel,"Sari peste",false,()->dismissTutorial(true));
  FrameLayout.LayoutParams pp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);pp.setMargins(dp(20),0,dp(20),Math.max(dp(20),decor.getHeight()-fp.topMargin+dp(12)));overlay.addView(panel,pp);decor.addView(overlay,new FrameLayout.LayoutParams(-1,-1));tutorialOverlay=overlay;enter(panel,8);
 }
 private void backupPicker(boolean export){
  android.content.Intent intent=new android.content.Intent(export?android.content.Intent.ACTION_CREATE_DOCUMENT:android.content.Intent.ACTION_OPEN_DOCUMENT);intent.setType("application/json");intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);if(export)intent.putExtra(android.content.Intent.EXTRA_TITLE,"Culinary-backup.json");try{startActivityForResult(intent,export?EXPORT_BACKUP:IMPORT_BACKUP);}catch(Exception e){notifyUser("Selectorul de fișiere nu este disponibil");}
 }
 private boolean backupKey(String key){
  return Arrays.asList("financeReceiptsV1","financeMonthlyBudgetBani","shoppingExtrasV1","shoppingPurchasesV1","pantryLotsV1","pantryConsumptionV1","pantryBarcodeLinksV1","cookedSlotsV1","accountName","accountEmail","people","days","mealsPerDay","budget","store","cuisines","favorites","liked","skipped","onboarding_v6","adultProfile","age","heightCm","weightKg","targetKcal","targetProtein","activityLevel","profileSex","equipment","preferredIngredients","excludedIngredients","cookLimit","repeatMode","avoid","goal","diet","priorities","manualPlan","planKey","planStartDate","lastDayIndex","menuHistoryV1","shoppingChecks","shoppingCheckPlan","localNotificationsV1").contains(key)||key.matches("cook_[A-Za-z0-9_-]+_(step|started|portions|ingredients|deadline)");
 }
 private JSONObject backupDocument() throws JSONException{
  JSONObject data=new JSONObject();for(Map.Entry<String,?> entry:prefs.getAll().entrySet()){if(!backupKey(entry.getKey()))continue;Object value=entry.getValue();data.put(entry.getKey(),value instanceof Set?new JSONArray((Collection<?>)value):value);}return new JSONObject().put("format","culinary-local-backup").put("version",1).put("data",data);
 }
 private SharedPreferences.Editor validatedBackup(JSONObject doc)throws Exception{
  if(!"culinary-local-backup".equals(doc.optString("format"))||doc.optInt("version")!=1)throw new JSONException("Format invalid");JSONObject data=doc.getJSONObject("data");SharedPreferences.Editor editor=prefs.edit();Map<String,?> existing=prefs.getAll();
  Set<String> intKeys=new HashSet<>(Arrays.asList("people","days","mealsPerDay","budget","store","age","heightCm","weightKg","targetKcal","targetProtein","activityLevel","cookLimit","repeatMode","lastDayIndex"));
  Set<String> boolKeys=new HashSet<>(Arrays.asList("onboarding_v6","adultProfile"));
  Set<String> setKeys=new HashSet<>(Arrays.asList("cuisines","favorites","liked","skipped","equipment","preferredIngredients","excludedIngredients","avoid","priorities","shoppingChecks","cookedSlotsV1"));
  for(Iterator<String> it=data.keys();it.hasNext();){String k=it.next();if(!backupKey(k))continue;Object x=data.get(k);if(intKeys.contains(k)||k.endsWith("_step")||k.endsWith("_portions")){if(!(x instanceof Number))throw new JSONException("Tip invalid");long n=((Number)x).longValue();if(n<0||n>1000000||((Number)x).doubleValue()!=n)throw new JSONException("Valoare invalidă");if((k.equals("people")||k.endsWith("_portions"))&&(n<1||n>12)||k.equals("days")&&(n<1||n>14)||k.equals("mealsPerDay")&&n!=3&&n!=4||k.equals("store")&&n>=stores.size()||k.equals("budget")&&n<1)throw new JSONException("Limită invalidă");editor.putInt(k,(int)n);}
   else if(boolKeys.contains(k)||k.endsWith("_started")){if(!(x instanceof Boolean))throw new JSONException("Tip invalid");editor.putBoolean(k,(Boolean)x);}
   else if(k.equals(MONTHLY_KEY)){if(!(x instanceof Number))throw new JSONException("Buget invalid");long n=((Number)x).longValue();if(n<0||n>100000000||((Number)x).doubleValue()!=n)throw new JSONException("Buget invalid");editor.putLong(k,n);}
   else if(k.equals("planStartDate")||k.endsWith("_deadline")){if(!(x instanceof Number))throw new JSONException("Tip invalid");long n=((Number)x).longValue();if(n<0||n>System.currentTimeMillis()+366L*86400000L)throw new JSONException("Dată invalidă");editor.putLong(k,n);}
   else if(setKeys.contains(k)||k.endsWith("_ingredients")){if(!(x instanceof JSONArray))throw new JSONException("Tip invalid");JSONArray a=(JSONArray)x;if(a.length()>10000)throw new JSONException("Listă prea mare");HashSet<String> set=new HashSet<>();for(int i=0;i<a.length();i++){Object z=a.get(i);if(!(z instanceof String)||((String)z).length()>200)throw new JSONException("Element invalid");if(k.equals(COOKED_KEY)&&!((String)z).matches("[0-9]{1,2}:[A-Za-z0-9_-]+"))throw new JSONException("Marcaj invalid");set.add((String)z);}if(k.equals(COOKED_KEY)&&set.size()>56)throw new JSONException("Prea multe mese");editor.putStringSet(k,set);}
   else{if(!(x instanceof String)||((String)x).length()>500000)throw new JSONException("Text invalid");String value=(String)x;if(k.equals(PANTRY_KEY))parsePantry(value);if(k.equals(EXTRA_KEY))parseExtras(value);if(k.equals(PURCHASE_KEY))validatePurchases(value);if(k.equals(RECEIPT_KEY))validateReceipts(value);if(k.equals(CONSUMPTION_KEY)){JSONArray hist=new JSONArray(value);if(hist.length()>100)throw new JSONException("Istoric prea mare");for(int i=0;i<hist.length();i++){JSONObject h=hist.getJSONObject(i);if(!recipes.containsKey(h.getString("recipe"))||h.getInt("portions")<1||h.getInt("portions")>12||h.getLong("valueBani")<0||h.getLong("valueBani")>1000000000L||h.getInt("priced")<0||h.getInt("items")<h.getInt("priced")||h.getInt("items")>500)throw new JSONException("Istoric invalid");}}if(k.equals(BARCODE_KEY)){JSONObject links=new JSONObject(value);if(links.length()>1000)throw new JSONException("Prea multe coduri");for(Iterator<String> codes=links.keys();codes.hasNext();){String code=codes.next();if(!validBarcode(code)||!ingredients.containsKey(links.getString(code)))throw new JSONException("Cod invalid");}}if(Arrays.asList("manualPlan","menuHistoryV1","localNotificationsV1").contains(k)){JSONArray a=new JSONArray(value);if(a.length()> (k.equals("manualPlan")?56:k.equals("menuHistoryV1")?20:40))throw new JSONException("Listă invalidă");if(k.equals("manualPlan"))for(int i=0;i<a.length();i++)if(!a.isNull(i)&&!recipes.containsKey(a.getString(i)))throw new JSONException("Rețetă necunoscută");}editor.putString(k,value);}
  }
  // Imported settings are a snapshot. Remove only backed-up keys absent from the file.
  for(String k:existing.keySet())if(backupKey(k)&&!data.has(k))editor.remove(k);return editor;
 }
 private void handleBackup(int request,android.net.Uri uri){
  if(request==EXPORT_BACKUP){try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IOException();out.write(backupDocument().toString(2).getBytes(StandardCharsets.UTF_8));notifyUser("Backup salvat");}catch(Exception e){backupError("Backup-ul nu a putut fi salvat.");}return;}
  try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){if(in==null)throw new IOException();byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1){if(out.size()+n>1000000)throw new IOException("Fișier prea mare");out.write(buffer,0,n);}SharedPreferences.Editor editor=validatedBackup(new JSONObject(out.toString("UTF-8")));LinearLayout content=col();note(content,"Preferințele, meniurile și progresul local vor fi înlocuite. Verifică dacă acesta este fișierul corect.");android.app.Dialog[] d=new android.app.Dialog[1];button(content,"Restaurează backup-ul",true,()->{d[0].dismiss();if(editor.commit())recreate();else backupError("Datele nu au putut fi salvate.");});d[0]=sheet("Confirmă restaurarea",content);
  }catch(Exception e){backupError("Fișierul este invalid sau incompatibil. Datele existente nu au fost modificate.");}
 }
 private void backupError(String message){LinearLayout c=col();emptyState(c,"Operațiunea nu a reușit",message,null,null);sheet("Backup și restaurare",c);}
 private void backupCenter(){LinearLayout content=col();note(content,"Export local: preferințe, meniuri, favorite, frigider și progres. Fișierul poate conține date despre profilul alimentar; păstrează-l în siguranță. Prețurile importate și fotografiile nu sunt incluse.");android.app.Dialog[] d=new android.app.Dialog[1];button(content,"Exportă backup",true,()->{d[0].dismiss();backupPicker(true);});button(content,"Importă backup",false,()->{d[0].dismiss();backupPicker(false);});d[0]=sheet("Backup și restaurare",content);}

 private static final int HISTORY_LIMIT=20;
 private Runnable cookingTick;
 private long loadingWorkStarted;
 private final int[] scrollPositions=new int[5];
 private boolean restoreScroll;
 private void storeViewPosition(){if(mainScroll!=null&&mainScroll.isAttachedToWindow()&&tab>=0&&tab<5)scrollPositions[tab]=mainScroll.getScrollY();}
 private void saveShoppingChecks(){Set<String> needed=shoppingNeed().keySet();checked.retainAll(needed);prefs.edit().putStringSet("shoppingChecks",new HashSet<>(checked)).putString("shoppingCheckPlan",prefs.getString("manualPlan","")).putBoolean("reminderBasketPending",!needed.isEmpty()&&!checked.containsAll(needed)).apply();}
 private void restoreShoppingChecks(){
  checked.clear();if(prefs.getString("shoppingCheckPlan","").equals(prefs.getString("manualPlan",""))){checked.addAll(prefs.getStringSet("shoppingChecks",Collections.emptySet()));checked.retainAll(shoppingNeed().keySet());}
 }
 private JSONArray menuHistory(){try{return new JSONArray(prefs.getString("menuHistoryV1","[]"));}catch(JSONException e){return new JSONArray();}}
 private void archiveCurrentPlan(JSONArray slots){
  String key=planKey();JSONArray old=menuHistory(),next=new JSONArray();
  try{JSONObject record=new JSONObject().put("key",key).put("slots",slots).put("savedAt",System.currentTimeMillis()).put("days",days).put("people",people).put("meals",mealsPerDay).put("store",stores.get(store)).put("budget",budget);next.put(record);
   for(int i=0;i<old.length()&&next.length()<HISTORY_LIMIT;i++){JSONObject item=old.optJSONObject(i);if(item==null)continue;if(key.equals(item.optString("key"))&&slots.toString().equals(item.optString("slots")))continue;next.put(item);}
   prefs.edit().putString("menuHistoryV1",next.toString()).apply();
  }catch(JSONException e){android.util.Log.w("Culinary","History write failed",e);}
 }
 private String historyDate(long value){return new java.text.SimpleDateFormat("dd MMM yyyy, HH:mm",Locale.forLanguageTag("ro-RO")).format(new Date(value));}
 private void showHistory(){
  JSONArray history=menuHistory();LinearLayout wrap=col();ScrollView sc=new ScrollView(this);LinearLayout list=col();sc.addView(list);wrap.addView(sc,new LinearLayout.LayoutParams(-1,Math.min(dp(440),getResources().getDisplayMetrics().heightPixels/2)));android.app.Dialog[] dlg=new android.app.Dialog[1];
  if(history.length()==0)note(list,"Nu ai încă meniuri în istoric. Acestea se salvează automat când generezi sau schimbi un meniu.");
  for(int i=0;i<history.length();i++){JSONObject item=history.optJSONObject(i);if(item==null)continue;JSONArray slots=item.optJSONArray("slots");if(slots==null)continue;int count=0;for(int j=0;j<slots.length();j++)if(!slots.isNull(j))count++;
   LinearLayout c=card(list);c.addView(text(historyDate(item.optLong("savedAt")),16,DARK,true));gap(c,5);note(c,item.optString("store")+" · "+item.optInt("days")+" zile · "+item.optInt("people")+" persoane · "+count+" mese");
   boolean compatible=planKey().equals(item.optString("key"));button(c,"Vezi meniul salvat",false,()->{dlg[0].dismiss();previewHistory(item);});
   if(compatible)button(c,"Restaurează acest meniu",true,()->{if(!applySavedSlots(slots)){notifyUser("Meniul nu mai corespunde filtrelor.");return;}cookedSlots.clear();prefs.edit().remove(COOKED_KEY).apply();checked.clear();prepareBasket();savePlan();dlg[0].dismiss();dayIndex=0;tab=2;render();notifyUser("Meniul a fost restaurat");});else note(c,"Restaurare indisponibilă: preferințele actuale diferă.");
  }dlg[0]=sheet("Istoricul meniurilor",wrap);
 }
 private void previewHistory(JSONObject item){
  LinearLayout wrap=col();ScrollView sc=new ScrollView(this);LinearLayout list=col();sc.addView(list);wrap.addView(sc,new LinearLayout.LayoutParams(-1,Math.min(dp(460),getResources().getDisplayMetrics().heightPixels/2)));JSONArray slots=item.optJSONArray("slots");if(slots==null)return;int n=item.optInt("meals",4);if(n!=3&&n!=4)return;String[] names=n==3?new String[]{"Mic dejun","Prânz","Cină"}:new String[]{"Mic dejun","Gustare","Prânz","Cină"};
  for(int i=0;i<slots.length();i++){if(i%n==0){gap(list,8);list.addView(text("Ziua "+(i/n+1),17,GREEN,true));gap(list,6);}JSONObject recipe=slots.isNull(i)?null:recipes.get(slots.optString(i));note(list,names[i%n]+" · "+(recipe==null?"Indisponibilă":recipe.optString("title")));}
  sheet("Meniu · "+historyDate(item.optLong("savedAt")),wrap);
 }
 private void calendarOverview(){
  LinearLayout wrap=col();ScrollView sc=new ScrollView(this);LinearLayout list=col();sc.addView(list);wrap.addView(sc,new LinearLayout.LayoutParams(-1,Math.min(dp(440),getResources().getDisplayMetrics().heightPixels/2)));android.app.Dialog[] d=new android.app.Dialog[1];Calendar date=Calendar.getInstance();long start=prefs.getLong("planStartDate",System.currentTimeMillis());date.setTimeInMillis(start);java.text.SimpleDateFormat fmt=new java.text.SimpleDateFormat("EEEE, dd MMM",Locale.forLanguageTag("ro-RO"));
  for(int i=0;i<days;i++){final int day=i;int count=0;for(int j=i*mealsPerDay;j<Math.min(planSlots.length,(i+1)*mealsPerDay);j++)if(planSlots[j]!=null)count++;LinearLayout c=card(list);c.addView(text(fmt.format(date.getTime()),16,DARK,true));gap(c,5);note(c,count+"/"+mealsPerDay+" mese planificate");button(c,"Deschide ziua "+(i+1),false,()->{d[0].dismiss();dayIndex=day;prefs.edit().putInt("lastDayIndex",dayIndex).apply();tab=2;render();});date.add(Calendar.DAY_OF_MONTH,1);}d[0]=sheet("Calendarul alimentar",wrap);
 }
 private void animatedNumber(TextView view,int value,String suffix){
  if(!motion()||value<0){view.setText(value+suffix);return;}android.animation.ValueAnimator anim=android.animation.ValueAnimator.ofInt(0,value);anim.setDuration(300);anim.addUpdateListener(a->{if(view.isAttachedToWindow())view.setText(a.getAnimatedValue()+suffix);});view.setText(value+suffix);view.post(()->{if(view.isAttachedToWindow())anim.start();});
 }
 private void dashboard(){
  int d=Math.max(0,Math.min(dayIndex,days-1));NutritionPlanner.Day n=dayNutrition(planSlots,d);
  LinearLayout nutrition=card(body);nutrition.setBackground(bg(GREEN,21,false));nutrition.addView(text("NUTRIȚIE PLANIFICATĂ · ZIUA "+(d+1),11,0xffd5e4d8,true));gap(nutrition,10);
  if(n.isComplete()){TextView calories=text(Math.round(n.known[0])+" kcal",32,WHITE,true);nutrition.addView(calories);animatedNumber(calories,(int)Math.round(n.known[0])," kcal");gap(nutrition,6);nutrition.addView(text(adultProfile&&targetKcal>0?"Obiectiv: "+targetKcal+" kcal / persoană":"Estimare per persoană",13,0xffd5e4d8,false));gap(nutrition,10);
   if(adultProfile&&targetKcal>0){ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);p.setMax(targetKcal);p.setProgress((int)Math.min(targetKcal,n.known[0]));p.setProgressTintList(android.content.res.ColorStateList.valueOf(0xffb9d2a5));nutrition.addView(p,new LinearLayout.LayoutParams(-1,dp(7)));gap(nutrition,12);}
   LinearLayout macros=row();String[] labels={"Proteine","Carbohidrați","Grăsimi"};for(int i=0;i<3;i++){LinearLayout metric=col();metric.addView(text(quantity(n.known[i+1])+" g",16,WHITE,true));metric.addView(text(labels[i],11,0xffd5e4d8,false));macros.addView(metric,new LinearLayout.LayoutParams(0,-2,1));}nutrition.addView(macros);
  }else{nutrition.addView(text("Date nutriționale incomplete",21,WHITE,true));gap(nutrition,6);nutrition.addView(text(n.complete+"/"+mealsPerDay+" mese cu date complete",13,0xffd5e4d8,false));}gap(nutrition,8);nutrition.addView(text("Valori planificate, nu alimente consumate.",11,0xffd5e4d8,false));
  LinkedHashMap<String,Double> q=shoppingNeed();checked.retainAll(q.keySet());BasketSummary totals=basket(q);LinearLayout budgetCard=card(body);budgetCard.addView(text("Buget și cumpărături",17,DARK,true));gap(budgetCard,8);budgetCard.addView(text(!plan.isEmpty()&&totals.complete()?((budget*100L-totals.checkout>=0)?"Rămân "+money(budget*100L-totals.checkout):"Depășire "+money(totals.checkout-budget*100L)):"Buget: "+budget+" lei",23,GREEN,true));gap(budgetCard,4);note(budgetCard,basketStatus(totals));note(budgetCard,checked.size()+" / "+q.size()+" ingrediente bifate");ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(Math.max(1,q.size()));bar.setProgress(checked.size());bar.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));budgetCard.addView(bar,new LinearLayout.LayoutParams(-1,dp(6)));gap(budgetCard,10);button(budgetCard,"Deschide cumpărăturile",false,()->switchTab(3));
  LinearLayout actions=row();actions.addView(action("Calendar",false,this::calendarOverview),new LinearLayout.LayoutParams(0,-2,1));gapHorizontal(actions,8);actions.addView(action("Istoric",false,this::showHistory),new LinearLayout.LayoutParams(0,-2,1));body.addView(actions);gap(body,14);
 }
 private String cookingKey(){return activeRecipe==null?"":"cook_"+activeRecipe.optString("id");}
 private void persistCooking(){if(activeRecipe!=null)prefs.edit().putInt(cookingKey()+"_step",cookIndex) .putBoolean(cookingKey()+"_started",cooking||prefs.getBoolean(cookingKey()+"_started",false)).putInt(cookingKey()+"_portions",detailPeople).putStringSet(cookingKey()+"_ingredients",new HashSet<>(preparedIngredients)).apply();}
 private void stopCookingTick(){if(cookingTick!=null){uiHandler.removeCallbacks(cookingTick);cookingTick=null;}}
 private void keepScreenAwake(boolean enabled){if(enabled)getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}
 private void cookingTimer(LinearLayout parent){
  LinearLayout panel=card(parent);panel.addView(text("Temporizator de bucătărie",17,DARK,true));gap(panel,8);String key=cookingKey()+"_deadline";TextView display=text("00:00",30,GREEN,true);panel.addView(display);gap(panel,8);
  Runnable update=()->{long left=Math.max(0,prefs.getLong(key,0)-System.currentTimeMillis());long seconds=(left+999)/1000;display.setText(String.format(Locale.ROOT,"%02d:%02d",seconds/60,seconds%60));if(left==0){if(CulinaryReminders.finishTimer(this,activeRecipe.optString("id"))){haptic(display);updateNotificationBadge();}if(prefs.getLong(cookingKey()+"_completedAt",0)>0)display.setText("Timpul a expirat");}};
  LinearLayout options=row();for(int minutes:new int[]{3,5,10,15}){options.addView(action(minutes+" min",false,()->{long deadline=System.currentTimeMillis()+minutes*60000L;prefs.edit().putLong(key,deadline).remove(cookingKey()+"_completedAt").apply();CulinaryReminders.scheduleTimer(this,activeRecipe.optString("id"),deadline);update.run();}),new LinearLayout.LayoutParams(0,-2,1));if(minutes!=15)gapHorizontal(options,4);}panel.addView(options);gap(panel,8);button(panel,"Oprește temporizatorul",false,()->{prefs.edit().remove(key).remove(cookingKey()+"_completedAt").apply();CulinaryReminders.scheduleTimer(this,activeRecipe.optString("id"),0);update.run();});note(panel,"Alerta pe telefon este opțională, din setările notificărilor. Android poate întârzia alerta; verifică preparatul.");
  stopCookingTick();cookingTick=new Runnable(){public void run(){if(!cooking||isDestroyed()||activeRecipe==null)return;update.run();uiHandler.postDelayed(this,250);}};cookingTick.run();
 }
 private void recordTiming(boolean startup,long elapsed){prefs.edit().putLong(startup?"lastStartupWorkMs":"lastMenuWorkMs",elapsed).apply();android.util.Log.i("CulinaryPerformance",(startup?"startup":"menu")+" work="+elapsed+" ms");}
 private void showDiagnostics(){
  LinearLayout content=col();long start=prefs.getLong("lastStartupWorkMs",-1),menu=prefs.getLong("lastMenuWorkMs",-1);note(content,"Timp efectiv de procesare, fără așteptarea vizuală de 5 secunde.");content.addView(text("Pornire: "+(start<0?"Nemăsurată":start+" ms"),18,GREEN,true));gap(content,8);content.addView(text("Generare meniu: "+(menu<0?"Nemăsurată":menu+" ms"),18,GREEN,true));gap(content,8);note(content,"Datele sunt locale. Nu se transmit date sau rapoarte către un server.");sheet("Diagnostic de performanță",content);
 }

 private final java.util.concurrent.ExecutorService imageWorker=java.util.concurrent.Executors.newFixedThreadPool(2);
 private final java.util.Set<String> imagePending=java.util.concurrent.ConcurrentHashMap.newKeySet();
 private final Map<String,ArrayList<java.lang.ref.WeakReference<FrameLayout>>> imageTargets=new HashMap<>();
 private ScrollView mainScroll;
 private LinearLayout exploreResults;
 private ArrayList<JSONObject> visibleResults=new ArrayList<>();
 private int resultEpoch, renderedResults;
 private boolean batchingResults, menuConfirmation;
 private Runnable searchRefresh;
 private View banner;
 private float touchX,touchY;
 private boolean touchEligible,touchTop;
 private int touchTab;
 private boolean motion(){return android.os.Build.VERSION.SDK_INT<26||android.animation.ValueAnimator.areAnimatorsEnabled();}
 private void haptic(View view){view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);}
 private void enter(View view,float distance){
  if(!motion())return;view.setAlpha(.65f);view.setTranslationY(dp(distance));view.animate().alpha(1f).translationY(0).setDuration(210).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
 }
 private void pop(View view){
  if(!motion())return;view.animate().cancel();view.setScaleX(.88f);view.setScaleY(.88f);view.animate().scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
 }
 private void ripple(View view,boolean dark){view.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(dark?0x24ffffff:0x24174b38),null,bg(Color.WHITE,14,false)));}
 private void notifyUser(String message){
  if(isFinishing()||isDestroyed())return;addNotification(message);ViewGroup decor=(ViewGroup)getWindow().getDecorView();if(banner!=null&&banner.getParent() instanceof ViewGroup)((ViewGroup)banner.getParent()).removeView(banner);
  LinearLayout toast=row();toast.setBackground(bg(GREEN,18,false));toast.setPadding(dp(16),dp(13),dp(16),dp(13));toast.setElevation(dp(8));TextView mark=text("✓",18,Color.WHITE,true);toast.addView(mark);gapHorizontal(toast,10);toast.addView(text(message,14,Color.WHITE,true),new LinearLayout.LayoutParams(0,-2,1));
  FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);p.setMargins(dp(18),dp(58),dp(18),0);decor.addView(toast,p);banner=toast;enter(toast,-8);
  uiHandler.postDelayed(()->{if(toast.getParent() instanceof ViewGroup)((ViewGroup)toast.getParent()).removeView(toast);if(banner==toast)banner=null;},2200);
 }
 private android.app.Dialog sheet(String title,View content){
  android.app.Dialog dialog=new android.app.Dialog(this);dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
  LinearLayout panel=col();panel.setBackground(bg(WHITE,24,false));panel.setPadding(dp(20),dp(12),dp(20),dp(20));View handle=new View(this);handle.setBackground(bg(LINE,4,false));LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(dp(42),dp(5));hp.gravity=Gravity.CENTER;panel.addView(handle,hp);gap(panel,14);
  LinearLayout top=row();top.addView(text(title,21,DARK,true),new LinearLayout.LayoutParams(0,-2,1));top.addView(action("×",false,dialog::dismiss),new LinearLayout.LayoutParams(dp(44),dp(44)));panel.addView(top);gap(panel,12);panel.addView(content,new LinearLayout.LayoutParams(-1,-2));dialog.setContentView(panel);dialog.setCanceledOnTouchOutside(true);
  dialog.show();android.view.Window window=dialog.getWindow();if(window!=null){window.setBackgroundDrawableResource(android.R.color.transparent);window.setLayout(-1,-2);window.setGravity(Gravity.BOTTOM);window.setWindowAnimations(R.style.CulinarySheetAnimation);window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);window.setDimAmount(.32f);}
  if(motion()){panel.setTranslationY(dp(42));panel.setAlpha(.8f);panel.animate().translationY(0).alpha(1).setDuration(220).start();}return dialog;
 }
 private void refreshCurrent(){
  if(busy||!setupDone||menuConfirmation||activeRecipe!=null)return;
  if(tab==0||tab==2){prepareBasket();render();notifyUser("Meniul salvat a fost reîmprospătat");return;}
  if(tab==1){exploreLimit=30;render();notifyUser("Catalog local actualizat");return;}
  if(tab==3){prepareBasket();render();notifyUser("Lista locală actualizată");}
 }
 @Override public boolean dispatchTouchEvent(android.view.MotionEvent e){
  int action=e.getActionMasked();
  if(action==android.view.MotionEvent.ACTION_DOWN){touchX=e.getX();touchY=e.getY();touchTab=tab;touchEligible=!busy&&!menuConfirmation&&!financeOpen&&!compareOpen&&!pantryOpen&&!notificationsOpen&&settingsEditor<0&&setupDone&&activeRecipe==null&&mainScroll!=null&&mainScroll.isAttachedToWindow()&&tab<4;touchTop=touchEligible&&!mainScroll.canScrollVertically(-1);if(touchEligible){int[] loc=new int[2];mainScroll.getLocationOnScreen(loc);touchEligible=e.getRawY()>=loc[1]&&e.getRawY()<=loc[1]+mainScroll.getHeight();}}
  if(action==android.view.MotionEvent.ACTION_POINTER_DOWN||action==android.view.MotionEvent.ACTION_CANCEL)touchEligible=false;
  if(action==android.view.MotionEvent.ACTION_UP&&touchEligible&&touchTab==tab&&!busy&&!menuConfirmation){
   touchEligible=false;float dx=e.getX()-touchX,dy=e.getY()-touchY;
   boolean horizontal=(tab==0||tab==2)&&Math.abs(dx)>dp(90)&&Math.abs(dx)>Math.abs(dy)*1.8f;
   // Let the horizontal date strip handle its own swipe; change days on the content below it.
   boolean overStrip=false;if(mainScroll!=null&&dateStripView!=null&&dateStripView.isAttachedToWindow()){int[] loc=new int[2];dateStripView.getLocationOnScreen(loc);float rawStart=e.getRawY()-dy;overStrip=rawStart>=loc[1]&&rawStart<=loc[1]+dateStripView.getHeight();}
   boolean refresh=touchTop&&dy>dp(110)&&dy>Math.abs(dx)*1.8f;
   if((horizontal&&!overStrip)||refresh){android.view.MotionEvent cancel=android.view.MotionEvent.obtain(e);cancel.setAction(android.view.MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();if(horizontal&&!overStrip){int next=Math.max(0,Math.min(days-1,dayIndex+(dx<0?1:-1)));if(next!=dayIndex){dayIndex=next;prefs.edit().putInt("lastDayIndex",dayIndex).apply();render();}}else refreshCurrent();return true;}
  }return super.dispatchTouchEvent(e);
 }
 private HorizontalScrollView dateStripView;

 private static final long LOADING_MIN_MS=5000L;
 private final android.os.Handler uiHandler=new android.os.Handler(android.os.Looper.getMainLooper());
 private android.animation.ValueAnimator loadingAnimation,logoAnimation;
 private ProgressBar loadingProgress;
 private TextView loadingStatus,loadingPercent;
 private final ArrayList<TextView> loadingMarks=new ArrayList<>();
 private String[] loadingLabels=new String[0];
 private long loadingStarted;
 private int loadingStage, shownProgress;
 private boolean startupLoading,loadingFinished;
 private final Map<String,double[]> nutritionCache=new HashMap<>();
 private final Map<String,String> familyCache=new HashMap<>();
 private final Map<String,Integer> scoreCache=new HashMap<>();
 private final Set<String> missingImages=java.util.concurrent.ConcurrentHashMap.newKeySet();
 private List<String> cachedBasketPlan;
 private int cachedBasketPeople;
 private LinkedHashMap<String,Double> cachedBasket;
 private void clearLoading(){
  if(loadingAnimation!=null){loadingAnimation.cancel();loadingAnimation=null;}
  if(logoAnimation!=null){logoAnimation.cancel();logoAnimation=null;}
  loadingProgress=null;loadingStatus=null;loadingPercent=null;loadingMarks.clear();
 }
 private TextView centered(String value,int size,int color,boolean bold){
  TextView t=text(value,size,color,bold);t.setGravity(Gravity.CENTER);return t;
 }
 private void showLoading(boolean startup){
  clearLoading();startupLoading=startup;loadingFinished=false;loadingStage=0;shownProgress=0;loadingStarted=android.os.SystemClock.uptimeMillis();
  loadingLabels=startup?new String[]{"Încărcăm rețetele și ingredientele","Încărcăm magazinele și siglele","Restaurăm preferințele și datele locale","Pregătim meniul salvat sau configurarea"}:new String[]{"Selectăm rețetele potrivite","Construim meniul zilnic","Pregătim lista de cumpărături"};
  LinearLayout outer=col();outer.setBackgroundColor(CREAM);applyInsets(outer);
  ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setVerticalScrollBarEnabled(false);
  LinearLayout screen=col();screen.setGravity(Gravity.CENTER);screen.setPadding(dp(24),dp(18),dp(24),dp(18));sc.addView(screen,new ScrollView.LayoutParams(-1,-1));outer.addView(sc,new LinearLayout.LayoutParams(-1,-1));
  LinearLayout layout=col();layout.setGravity(Gravity.CENTER_HORIZONTAL);screen.addView(layout,new LinearLayout.LayoutParams(-1,-2));
  FrameLayout emblem=new FrameLayout(this);emblem.setBackground(bg(SOFT,50,false));ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.ic_culinary);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);emblem.addView(icon,new FrameLayout.LayoutParams(dp(82),dp(82),Gravity.CENTER));layout.addView(emblem,new LinearLayout.LayoutParams(dp(94),dp(94)));gap(layout,14);
  TextView brand=centered("culinary.",40,GREEN,true);brand.setLetterSpacing(-0.045f);layout.addView(brand,new LinearLayout.LayoutParams(-1,-2));gap(layout,24);
  TextView headline=centered(startup?"Bine ai venit":"Îți pregătim meniul",27,DARK,true);headline.setLetterSpacing(-0.035f);layout.addView(headline,new LinearLayout.LayoutParams(-1,-2));gap(layout,8);
  layout.addView(centered(startup?"Pregătim totul pentru următoarea ta masă.":"Rețete alese pentru tine, în funcție de preferințele tale.",14,MUTED,false));gap(layout,22);
  if(!startup){LinearLayout summary=row();summary.setBackground(bg(SOFT,16,false));summary.setPadding(dp(14),dp(12),dp(14),dp(12));String[] metrics={days+" zile",people+" persoane",mealsPerDay+" mese/zi"};
   for(int i=0;i<metrics.length;i++){TextView m=centered(metrics[i],13,GREEN,true);summary.addView(m,new LinearLayout.LayoutParams(0,-2,1));if(i<metrics.length-1){View sep=new View(this);sep.setBackgroundColor(LINE);summary.addView(sep,new LinearLayout.LayoutParams(dp(1),dp(22)));}}
   layout.addView(summary,new LinearLayout.LayoutParams(-1,-2));gap(layout,16);}
  LinearLayout panel=card(layout);panel.setPadding(dp(18),dp(18),dp(18),dp(16));
  for(int i=0;i<loadingLabels.length;i++){LinearLayout rr=row();TextView mark=centered("○",17,MUTED,true);mark.setBackground(bg(SOFT,16,false));rr.addView(mark,new LinearLayout.LayoutParams(dp(32),dp(32)));gapHorizontal(rr,12);rr.addView(text(loadingLabels[i],14,DARK,true),new LinearLayout.LayoutParams(0,-2,1));panel.addView(rr);loadingMarks.add(mark);if(i<loadingLabels.length-1)gap(panel,12);}
  gap(panel,20);LinearLayout progressHeader=row();loadingStatus=text("",12,MUTED,false);progressHeader.addView(loadingStatus,new LinearLayout.LayoutParams(0,-2,1));loadingPercent=text("0%",13,GREEN,true);progressHeader.addView(loadingPercent);panel.addView(progressHeader);gap(panel,8);
  loadingProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);loadingProgress.setMax(1000);loadingProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));loadingProgress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(LINE));panel.addView(loadingProgress,new LinearLayout.LayoutParams(-1,dp(8)));
  gap(layout,10);layout.addView(centered(startup?"Datele tale rămân pe telefon.":"Un meniu pe gustul tău. O listă simplă de cumpărături.",12,MUTED,false));
  setContentView(outer);outer.requestApplyInsets();updateLoadingStage(0);
  logoAnimation=android.animation.ValueAnimator.ofFloat(1f,1.08f,1f);logoAnimation.setDuration(1600);logoAnimation.setRepeatCount(android.animation.ValueAnimator.INFINITE);logoAnimation.addUpdateListener(a->{float scale=(Float)a.getAnimatedValue();emblem.setScaleX(scale);emblem.setScaleY(scale);});logoAnimation.start();
  loadingAnimation=android.animation.ValueAnimator.ofInt(0,1000);loadingAnimation.setDuration(LOADING_MIN_MS);loadingAnimation.setInterpolator(new android.view.animation.LinearInterpolator());loadingAnimation.addUpdateListener(a->refreshLoadingProgress());loadingAnimation.start();
 }
 private void refreshLoadingProgress(){
  if(loadingProgress==null)return;
  long elapsed=Math.max(0,android.os.SystemClock.uptimeMillis()-loadingStarted);
  int timeCap=(int)Math.min(1000L,elapsed*1000L/LOADING_MIN_MS);
  int workCap=loadingFinished?1000:loadingStage*1000/loadingLabels.length;
  int target=Math.max(shownProgress,Math.min(timeCap,workCap));shownProgress=target;loadingProgress.setProgress(target);loadingPercent.setText((target/10)+"%");
 }
 private void updateLoadingStage(int stage){
  if(loadingProgress==null)return;loadingStage=Math.max(loadingStage,Math.min(stage,loadingLabels.length));
  for(int i=0;i<loadingMarks.size();i++){TextView mark=loadingMarks.get(i);boolean complete=i<loadingStage;boolean current=i==loadingStage;mark.setText(complete?"✓":current?"•":"○");mark.setTextColor(complete||current?Color.WHITE:MUTED);mark.setBackground(bg(complete||current?GREEN:SOFT,16,false));}
  loadingStatus.setText(loadingStage==loadingLabels.length?"Pregătit":loadingLabels[loadingStage]+"…");refreshLoadingProgress();
 }
 private void reportStage(boolean startup,int stage){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&busy&&startupLoading==startup)updateLoadingStage(stage);});}
 private void finishLoading(Runnable done){
  loadingFinished=true;updateLoadingStage(loadingLabels.length);
  long remaining=Math.max(0L,LOADING_MIN_MS-(android.os.SystemClock.uptimeMillis()-loadingStarted));
  uiHandler.postDelayed(()->{if(isFinishing()||isDestroyed())return;refreshLoadingProgress();clearLoading();busy=false;done.run();},remaining);
 }
 private void work(boolean startup,Runnable task,Runnable done){
  if(busy||isFinishing()||isDestroyed())return;busy=true;showLoading(startup);loadingWorkStarted=android.os.SystemClock.elapsedRealtime();
  worker.execute(()->{
   try{task.run();recordTiming(startup,android.os.SystemClock.elapsedRealtime()-loadingWorkStarted);runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())finishLoading(done);});}
   catch(Exception e){android.util.Log.e("Culinary","Background operation failed",e);runOnUiThread(()->{
    if(isFinishing()||isDestroyed())return;clearLoading();busy=false;
    LinearLayout error=col();error.setBackgroundColor(CREAM);error.setGravity(Gravity.CENTER);error.setPadding(dp(24),dp(24),dp(24),dp(24));applyInsets(error);
    error.addView(centered(startup?"Datele nu au putut fi încărcate.":"Meniul nu a putut fi pregătit.",20,GREEN,true));gap(error,12);button(error,"Încearcă din nou",true,startup?this::recreate:this::regenerate);setContentView(error);
   });}
  });
 }
 private void regenerate(){work(false,()->{generate();reportStage(false,2);prepareBasket();dayIndex=0;prefs.edit().putLong("planStartDate",System.currentTimeMillis()).putInt("lastDayIndex",0).apply();savePlan();},this::showMenuConfirmation);}
 private void showMenuConfirmation(){
  menuConfirmation=true;mainScroll=null;addNotification(plan.size()==days*mealsPerDay?"Meniul a fost generat":"Meniul a fost generat parțial");if(getIntent()!=null&&getIntent().hasExtra("reminderTab")){openReminder(getIntent());return;}LinearLayout screen=col();screen.setBackgroundColor(CREAM);applyInsets(screen);screen.setGravity(Gravity.CENTER);screen.setPadding(dp(24),dp(20),dp(24),dp(20));ScrollView sc=new ScrollView(this);sc.setFillViewport(true);LinearLayout inner=col();inner.setGravity(Gravity.CENTER);inner.setPadding(dp(22),dp(22),dp(22),dp(22));sc.addView(inner,new ScrollView.LayoutParams(-1,-1));screen.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  ImageView brand=new ImageView(this);brand.setImageResource(R.drawable.ic_culinary);inner.addView(brand,new LinearLayout.LayoutParams(dp(60),dp(60)));gap(inner,20);
  TextView check=centered("✓",48,GREEN,true);check.setBackground(bg(SOFT,50,false));inner.addView(check,new LinearLayout.LayoutParams(dp(92),dp(92)));gap(inner,18);int requested=days*mealsPerDay;boolean full=plan.size()==requested;
  inner.addView(centered(full?"Meniul tău este gata!":"Meniul tău este pregătit",27,GREEN,true));gap(inner,10);inner.addView(centered(full?"Am pregătit mesele și lista de cumpărături.":(plan.size()==0?"Nicio masă nu corespunde filtrelor actuale.":(requested-plan.size())+" mese nu au putut fi completate cu filtrele alese."),14,MUTED,false));gap(inner,22);
  LinearLayout metrics=row();metrics.setBackground(bg(WHITE,20,true));metrics.setPadding(dp(12),dp(18),dp(12),dp(18));String[] values={plan.size()+"/"+requested,""+days,""+people};String[] labels={"Mese","Zile","Persoane"};for(int i=0;i<3;i++){LinearLayout metric=col();metric.setGravity(Gravity.CENTER);metric.addView(centered(values[i],21,GREEN,true));gap(metric,4);metric.addView(centered(labels[i],12,MUTED,false));metrics.addView(metric,new LinearLayout.LayoutParams(0,-2,1));}inner.addView(metrics,new LinearLayout.LayoutParams(-1,-2));gap(inner,22);
  button(inner,"Descoperă meniul",true,()->{menuConfirmation=false;tab=2;render();});button(inner,"Vezi cumpărăturile",false,()->{menuConfirmation=false;tab=3;render();});if(!prefs.getBoolean("notifyDaily",false))button(inner,"Activează meniul zilnic pe telefon",false,()->{menuConfirmation=false;tab=4;profileSection=6;render();reminderSettings();});if(!full)button(inner,"Ajustează preferințele",false,()->{menuConfirmation=false;restartSetup();});setContentView(screen);screen.requestApplyInsets();haptic(check);pop(check);enter(metrics,8);
 }
 private void prepareBasket(){cachedBasketPlan=new ArrayList<>(plan);cachedBasketPeople=people;cachedBasket=computeAggregate(plan);}
 @Override protected void onPause(){if(!busy){if(activeRecipe!=null)persistCooking();stopCookingTick();}super.onPause();}
 @Override protected void onResume(){super.onResume();if(prefs!=null){CulinaryReminders.reschedule(this);updateNotificationBadge();if(!busy&&setupDone){saveShoppingChecks();CulinaryReminders.expiryDigest(this,false);updateNotificationBadge();CulinaryWidget.refresh(this);}}if(!busy&&cooking&&activeRecipe!=null)renderRecipe();}
 @Override protected void onDestroy(){dismissTutorial(false);stopCookingTick();keepScreenAwake(false);uiHandler.removeCallbacksAndMessages(null);clearLoading();imageTargets.clear();imageWorker.shutdownNow();worker.shutdownNow();super.onDestroy();}


 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().setStatusBarColor(CREAM);getWindow().setNavigationBarColor(CREAM);
  getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  prefs=getSharedPreferences("culinary",MODE_PRIVATE);CulinaryReminders.channels(this);
  work(true,()->{try{
   JSONObject data=new JSONObject(readAsset("catalog.json"));
   loadMap(data.getJSONArray("ingredients"),ingredients);
   loadMap(data.getJSONArray("cuisines"),cuisines);
   loadMap(data.getJSONArray("recipes"),recipes);reportStage(true,1);
   JSONArray a=data.getJSONArray("stores");for(int i=0;i<a.length();i++)stores.add(a.getString(i));
   for(int i=0;i<stores.size();i++)normalizedLogo(i);reportStage(true,2);
   people=Math.max(1,Math.min(12,prefs.getInt("people",2))); days=Math.max(1,Math.min(14,prefs.getInt("days",7)));
   setMealCount(prefs.getInt("mealsPerDay",4));budget=Math.max(1,prefs.getInt("budget",250));store=Math.max(0,Math.min(stores.size()-1,prefs.getInt("store",0)));
   demo=false;selected.addAll(prefs.getStringSet("cuisines",Collections.emptySet()));favorites.addAll(prefs.getStringSet("favorites",Collections.emptySet()));
   selected.retainAll(cuisines.keySet());favorites.retainAll(recipes.keySet());
   liked.addAll(prefs.getStringSet("liked",Collections.emptySet()));skipped.addAll(prefs.getStringSet("skipped",Collections.emptySet()));liked.retainAll(recipes.keySet());skipped.retainAll(recipes.keySet());setupDone=prefs.getBoolean("onboarding_v6",false);adultProfile=prefs.getBoolean("adultProfile",false);age=prefs.getInt("age",0);heightCm=prefs.getInt("heightCm",0);weightKg=prefs.getInt("weightKg",0);targetKcal=prefs.getInt("targetKcal",0);targetProtein=prefs.getInt("targetProtein",0);activityLevel=prefs.getInt("activityLevel",0);profileSex=prefs.getString("profileSex","");equipment.clear();equipment.addAll(prefs.getStringSet("equipment",new HashSet<>(Arrays.asList("stove","oven","blender"))));preferredIngredients.addAll(prefs.getStringSet("preferredIngredients",Collections.emptySet()));excludedIngredients.addAll(prefs.getStringSet("excludedIngredients",Collections.emptySet()));try{equipmentData=new JSONObject(readAsset("equipment.json"));}catch(Exception ignored){}cookLimit=prefs.getInt("cookLimit",0);repeatMode=prefs.getInt("repeatMode",0);avoid.addAll(prefs.getStringSet("avoid",Collections.emptySet()));goal=prefs.getString("goal","balanced");diet=prefs.getString("diet","all");priorities.addAll(prefs.getStringSet("priorities",Collections.emptySet()));liked.clear();skipped.clear();try{photoCredits=new JSONObject(readAsset("photos/credits.json"));}catch(Exception ignored){}try{detailedRecipes=new JSONObject(readAsset("detailed_recipes.json")).getJSONObject("recipes");}catch(Exception ignored){}try{nutritionData=new JSONObject(readAsset("nutrition.json")).getJSONObject("ingredients");}catch(Exception ignored){}try{recipeSources=new JSONObject(readAsset("recipe_sources.json")).getJSONObject("recipes");}catch(Exception ignored){}
   loadPrices();loadPantry();reportStage(true,3);
   if(setupDone){if(!restorePlan()){generate();savePlan();}else if(menuHistory().length()==0){savePlan();}prepareBasket();restoreShoppingChecks();saveShoppingChecks();dayIndex=Math.max(0,Math.min(days-1,prefs.getInt("lastDayIndex",0)));}
  }catch(Exception e){throw new IllegalStateException("Catalog loading failed",e);}},()->{render();CulinaryReminders.reschedule(this);CulinaryReminders.expiryDigest(this,false);updateNotificationBadge();publishWidgetPlan();openReminder(getIntent());deliverPendingScan();});
 }
 String readAsset(String name)throws IOException{try(InputStream in=getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return new String(out.toByteArray(),StandardCharsets.UTF_8);}}
 void loadMap(JSONArray a,Map<String,JSONObject> m)throws JSONException{for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);m.put(x.getString("id"),x);}}
 void save(){prefs.edit().putInt("people",people).putInt("days",days).putInt("mealsPerDay",mealsPerDay).putInt("budget",budget).putInt("store",store).putBoolean("demo",demo).putStringSet("cuisines",new HashSet<>(selected)).putStringSet("favorites",new HashSet<>(favorites)).putStringSet("liked",new HashSet<>(liked)).putStringSet("skipped",new HashSet<>(skipped)).putBoolean("onboarding_v6",setupDone).putBoolean("adultProfile",adultProfile).putInt("age",age).putInt("heightCm",heightCm).putInt("weightKg",weightKg).putInt("targetKcal",targetKcal).putInt("targetProtein",targetProtein).putInt("activityLevel",activityLevel).putString("profileSex",profileSex).putStringSet("equipment",new HashSet<>(equipment)).putStringSet("preferredIngredients",new HashSet<>(preferredIngredients)).putStringSet("excludedIngredients",new HashSet<>(excludedIngredients)).putInt("cookLimit",cookLimit).putInt("repeatMode",repeatMode).putStringSet("avoid",new HashSet<>(avoid)).putString("goal",goal).putString("diet",diet).putStringSet("priorities",new HashSet<>(priorities)).apply();}
 int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 GradientDrawable bg(int color,int radius,boolean border){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(border)d.setStroke(dp(1),LINE);return d;}
 TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setFontFeatureSettings("kern");if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));t.setLineSpacing(dp(2),1);return t;}
 void gap(LinearLayout l,int n){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
 void line(LinearLayout l){View v=new View(this);v.setBackgroundColor(LINE);l.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));}
 void title(LinearLayout l,String s){l.addView(text(s,23,DARK,true));gap(l,8);}
 void note(LinearLayout l,String s){l.addView(text(s,13,MUTED,false));gap(l,8);}
 LinearLayout card(LinearLayout parent){LinearLayout l=col();l.setBackground(bg(WHITE,19,true));l.setPadding(dp(15),dp(15),dp(15),dp(15));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);parent.addView(l,p);return l;}
 TextView action(String label,boolean primary,Runnable cb){TextView v=text(label,15,primary?Color.WHITE:GREEN,true);v.setGravity(Gravity.CENTER);v.setPadding(dp(12),dp(13),dp(12),dp(13));v.setBackground(bg(primary?GREEN:SOFT,14,false));ripple(v,primary);v.setOnClickListener(w->{haptic(v);cb.run();});return v;}
 void button(LinearLayout l,String s,boolean main,Runnable cb){l.addView(action(s,main,cb),new LinearLayout.LayoutParams(-1,-2));gap(l,10);}
 LinearLayout brandHeader(int fontSize,int iconSize){
  LinearLayout brand=row();brand.setGravity(Gravity.CENTER_VERTICAL);
  ImageView symbol=new ImageView(this);symbol.setImageResource(R.drawable.ic_culinary);symbol.setScaleType(ImageView.ScaleType.FIT_CENTER);symbol.setContentDescription("Culinary");brand.addView(symbol,new LinearLayout.LayoutParams(dp(iconSize),dp(iconSize)));gapHorizontal(brand,8);
  TextView word=text("culinary.",fontSize,GREEN,true);word.setLetterSpacing(-0.045f);word.setSingleLine(true);brand.addView(word,new LinearLayout.LayoutParams(-2,-2));return brand;
 }
 void switchTab(int n){if(busy)return;storeViewPosition();financeOpen=false;compareOpen=false;compareStore=-1;pantryOpen=false;pantryIdeas=false;notificationsOpen=false;profileSection=0;tab=n;restoreScroll=true;render();enter(body,5);}
 void render(){
  if(activeRecipe!=null)persistCooking();stopCookingTick();keepScreenAwake(false);activeRecipe=null;cooking=false;menuConfirmation=false;resultEpoch++;exploreResults=null;dateStripView=null;mainScroll=null;
  if(!setupDone){renderSetup();return;}
  root=col();root.setBackgroundColor(CREAM);
  // Respect gesture/status-bar insets on edge-to-edge Android 15+.
  applyInsets(root);
  setContentView(root);root.requestApplyInsets();
  LinearLayout header=row();header.setPadding(dp(18),dp(13),dp(18),dp(12));
  LinearLayout brand=brandHeader(30,34);header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
  FrameLayout bell=headerIcon(5,"Notificări",this::showNotifications);notificationButton=centered("",10,WHITE,true);notificationButton.setBackground(bg(GREEN,12,false));FrameLayout.LayoutParams badge=new FrameLayout.LayoutParams(dp(20),dp(20),Gravity.TOP|Gravity.END);bell.addView(notificationButton,badge);header.addView(bell,new LinearLayout.LayoutParams(dp(46),dp(46)));gapHorizontal(header,8);header.addView(headerIcon(4,"Profil utilizator",()->goProfile(0)),new LinearLayout.LayoutParams(dp(46),dp(46)));updateNotificationBadge();root.addView(header);tutorialTargets.clear();
  ScrollView scroll=new ScrollView(this);mainScroll=scroll;scroll.setFillViewport(true);body=col();body.setPadding(dp(16),dp(4),dp(16),dp(18));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  if(financeOpen)financePage();else if(compareOpen)comparisonPage();else if(pantryOpen)pantryPage();else if(notificationsOpen)notificationPage();else if(tab==0)home();else if(tab==1)explore();else if(tab==2)menu();else if(tab==3)shopping();else profile();
  if(restoreScroll){restoreScroll=false;int old=scrollPositions[tab];scroll.post(()->scroll.scrollTo(0,old));}
  scroll.setOnScrollChangeListener((vv,x,y,oldX,oldY)->{float f=Math.min(1f,Math.max(0,y/(float)dp(110)));header.setPadding(dp(18),dp(13-8*f),dp(18),dp(12-7*f));header.setElevation(dp(3*f));if(!notificationsOpen&&tab==1&&exploreResults!=null&&y>oldY&&scroll.getChildAt(0).getHeight()-scroll.getHeight()-y<dp(220))appendResults(exploreResults);});
  line(root);LinearLayout nav=row();nav.setBackgroundColor(WHITE);nav.setPadding(dp(3),dp(8),dp(3),dp(8));
  for(int i=0;i<tabs.length;i++){final int index=i;LinearLayout cell=col();cell.setGravity(Gravity.CENTER);ImageView mark=new ImageView(this);mark.setImageDrawable(new NavIcon(i,i==tab?GREEN:MUTED));mark.setContentDescription(tabs[i]);cell.addView(mark,new LinearLayout.LayoutParams(dp(25),dp(25)));TextView label=text(tabs[i],10,i==tab?GREEN:MUTED,i==tab);label.setGravity(Gravity.CENTER);cell.addView(label);if(i==tab)cell.setBackground(bg(SOFT,13,false));cell.setPadding(0,dp(6),0,dp(6));ripple(cell,false);cell.setOnClickListener(v->{haptic(cell);if(index!=tab||notificationsOpen||pantryOpen||compareOpen||financeOpen||profileSection!=0)switchTab(index);});if(i==tab)pop(mark);nav.addView(cell,new LinearLayout.LayoutParams(0,-2,1));tutorialTargets.add(cell);}root.addView(nav);if(!financeOpen&&!compareOpen&&!pantryOpen&&!notificationsOpen&&profileSection==0&&!prefs.getBoolean("tutorialV26Done",false)&&!tutorialRunning){root.post(()->{if(root.isAttachedToWindow()&&!busy&&!menuConfirmation&&activeRecipe==null&&setupDone&&!prefs.getBoolean("tutorialV26Done",false))startTutorial();});}
 }

 class NavIcon extends android.graphics.drawable.Drawable {
 final int index,color;NavIcon(int i,int c){index=i;color=c;}
 @Override public void draw(android.graphics.Canvas canvas){android.graphics.Rect b=getBounds();canvas.save();canvas.translate(b.left,b.top);canvas.scale(b.width()/24f,b.height()/24f);android.graphics.Paint p=new android.graphics.Paint(3);p.setColor(color);p.setStrokeWidth(1.7f);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);android.graphics.Path q=new android.graphics.Path();
 switch(index){case 0:q.moveTo(3,10);q.lineTo(12,3);q.lineTo(21,10);q.lineTo(21,21);q.lineTo(15,21);q.lineTo(15,14);q.lineTo(9,14);q.lineTo(9,21);q.lineTo(3,21);q.close();canvas.drawPath(q,p);break;case 1:canvas.drawCircle(10,10,6,p);canvas.drawLine(14.5f,14.5f,21,21,p);break;case 2:canvas.drawRoundRect(3,5,21,21,3,3,p);canvas.drawLine(3,10,21,10,p);canvas.drawLine(8,3,8,7,p);canvas.drawLine(16,3,16,7,p);canvas.drawLine(8,15,16,15,p);break;case 12:canvas.drawRoundRect(5,2,19,22,3,3,p);canvas.drawLine(5,10,19,10,p);canvas.drawLine(9,5,9,8,p);canvas.drawLine(9,13,9,17,p);break;case 5:q.moveTo(5,17);q.lineTo(5,16);q.lineTo(7,13);q.lineTo(7,8);q.cubicTo(7,2,17,2,17,8);q.lineTo(17,13);q.lineTo(19,16);q.lineTo(19,17);q.close();canvas.drawPath(q,p);canvas.drawArc(9,17,15,22,0,180,false,p);break;case 6:canvas.drawRoundRect(3,5,21,19,3,3,p);canvas.drawLine(4,7,12,13,p);canvas.drawLine(12,13,20,7,p);break;case 7:canvas.drawRoundRect(4,4,20,20,3,3,p);canvas.drawLine(8,4,8,11,p);canvas.drawLine(8,11,16,11,p);canvas.drawLine(16,11,16,4,p);canvas.drawRoundRect(8,14,16,20,1,1,p);break;case 8:canvas.drawRoundRect(3,6,21,19,3,3,p);canvas.drawLine(3,10,21,10,p);canvas.drawLine(7,15,11,15,p);break;case 9:q.moveTo(4,20);q.cubicTo(3,6,11,3,20,4);q.cubicTo(20,14,15,22,4,20);canvas.drawPath(q,p);canvas.drawLine(4,20,16,8,p);break;case 10:q.moveTo(12,21);q.cubicTo(0,13,1,5,6,4);q.cubicTo(9,3,12,7,12,7);q.cubicTo(12,7,15,3,18,4);q.cubicTo(23,5,24,13,12,21);canvas.drawPath(q,p);break;case 11:canvas.drawCircle(12,12,9,p);canvas.drawLine(12,11,12,17,p);canvas.drawCircle(12,7,0.6f,p);break;case 3:q.moveTo(2,4);q.lineTo(5,4);q.lineTo(8,16);q.lineTo(19,16);q.lineTo(22,7);q.lineTo(6,7);canvas.drawPath(q,p);canvas.drawCircle(9,20,1,p);canvas.drawCircle(18,20,1,p);break;default:canvas.drawCircle(12,8,4,p);canvas.drawRoundRect(4,14,20,22,6,6,p);}
 canvas.restore();}
 @Override public void setAlpha(int a){}@Override public void setColorFilter(android.graphics.ColorFilter f){}@Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
 }
 void applyInsets(LinearLayout view){view.setOnApplyWindowInsetsListener((v,insets)->{if(android.os.Build.VERSION.SDK_INT>=35){android.graphics.Insets a=insets.getInsets(android.view.WindowInsets.Type.systemBars());v.setPadding(a.left,a.top,a.right,a.bottom);}return insets;});}
 void subtitle(LinearLayout l,String s){l.addView(text(s,16,MUTED,false));gap(l,16);}
 void bigTitle(LinearLayout l,String s){TextView t=text(s,30,DARK,true);t.setLetterSpacing(-0.035f);l.addView(t);gap(l,9);}
 void spacer(LinearLayout l){l.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));}
 android.graphics.Bitmap bitmap(String id){android.graphics.Bitmap b=photos.get(id);if(b!=null)return b;if(missingImages.contains(id)||!photoCredits.has(id))return null;try(InputStream in=getAssets().open("photos/"+id+".jpg")){b=android.graphics.BitmapFactory.decodeStream(in);if(b!=null)photos.put(id,b);else missingImages.add(id);return b;}catch(IOException e){missingImages.add(id);return null;}}
 private void placeholder(FrameLayout frame,boolean large){
  frame.removeAllViews();LinearLayout ph=col();ph.setGravity(Gravity.CENTER);ImageView symbol=new ImageView(this);symbol.setImageDrawable(new PreferenceIcon("all"));ph.addView(symbol,new LinearLayout.LayoutParams(dp(32),dp(32)));if(large){TextView label=centered("Fotografie în pregătire",11,MUTED,false);ph.addView(label);}frame.addView(ph,new FrameLayout.LayoutParams(-1,-1));
 }
 private class Shimmer extends View{
  final android.graphics.Paint paint=new android.graphics.Paint(3);
  Shimmer(){super(MainActivity.this);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
  @Override protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float width=getWidth(),height=getHeight();if(width<=0||height<=0)return;float x=((android.os.SystemClock.uptimeMillis()%1250)/1250f)*(width*2)-width*.5f;paint.setShader(new android.graphics.LinearGradient(x-width*.5f,0,x+width*.5f,0,new int[]{0xffe4e9e1,0xfff4f6f1,0xffe4e9e1},null,android.graphics.Shader.TileMode.CLAMP));c.drawRoundRect(0,0,width,height,dp(9),dp(9),paint);if(motion()&&isShown())postInvalidateDelayed(32);}
 }
 private void bindPhoto(FrameLayout frame,JSONObject r,boolean large){
  if(r==null){placeholder(frame,large);return;}String id=r.optString("id");frame.setTag(id);frame.setContentDescription(r.optString("title"));android.graphics.Bitmap existing=photos.get(id);
  if(existing!=null){showBitmap(frame,existing,id,false);return;}
  if(!photoCredits.has(id)||missingImages.contains(id)){placeholder(frame,large);return;}
  frame.addView(new Shimmer(),new FrameLayout.LayoutParams(-1,-1));
  imageTargets.computeIfAbsent(id,k->new ArrayList<>()).add(new java.lang.ref.WeakReference<>(frame));
  if(imagePending.add(id))imageWorker.execute(()->{android.graphics.Bitmap b=bitmap(id);runOnUiThread(()->{
   imagePending.remove(id);ArrayList<java.lang.ref.WeakReference<FrameLayout>> targets=imageTargets.remove(id);if(isDestroyed()||isFinishing()||targets==null)return;for(java.lang.ref.WeakReference<FrameLayout> ref:targets){FrameLayout f=ref.get();if(f!=null&&id.equals(f.getTag())){if(b==null)placeholder(f,f.getHeight()>=dp(120));else showBitmap(f,b,id,true);}}
  });});
 }
 private void showBitmap(FrameLayout frame,android.graphics.Bitmap bitmap,String id,boolean fade){
  frame.removeAllViews();ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.FIT_CENTER);iv.setImageBitmap(bitmap);iv.setContentDescription("Fotografie ilustrativă: "+recipes.get(id).optString("title"));frame.addView(iv,new FrameLayout.LayoutParams(-1,-1));if(fade&&motion()){iv.setAlpha(0f);iv.animate().alpha(1f).setDuration(220).start();}
 }
 View photo(JSONObject r,int w,int h){FrameLayout frame=new FrameLayout(this);frame.setBackground(bg(SOFT,18,false));frame.setClipToOutline(true);frame.setLayoutParams(new LinearLayout.LayoutParams(w<0?w:dp(w),dp(h)));bindPhoto(frame,r,h>=140);return frame;}
 void openPhotoUrl(String url){if(!url.startsWith("https://"))return;try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(url)));}catch(Exception ignored){}}
 void photoCredit(LinearLayout l,JSONObject r){JSONObject p=photoCredits.optJSONObject(r.optString("id"));if(p==null)return;TextView v=text("Foto ilustrativă · "+p.optString("author")+" · "+p.optString("license")+" · redimensionată  ↗",11,MUTED,false);v.setOnClickListener(w->{AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle("Credit fotografie").setMessage(p.optString("title")+"\nAutor: "+p.optString("author")+"\nLicență: "+p.optString("license")+"\n"+p.optString("changes","Fotografie ilustrativă, redimensionată.")+(p.optString("attribution").isEmpty()?"":"\nAtribuire: "+p.optString("attribution"))+(p.optString("credit").isEmpty()?"":"\nCredit: "+p.optString("credit"))).setNegativeButton("Închide",null).setPositiveButton("Sursa",(d,b)->openPhotoUrl(p.optString("source")));if(p.optString("license_url").startsWith("https://"))dialog.setNeutralButton("Licență",(d,b)->openPhotoUrl(p.optString("license_url")));dialog.show();});l.addView(v);}

 void setupFooter(String label,Runnable next){
   LinearLayout footer=col();footer.setBackgroundColor(WHITE);footer.setElevation(dp(4));footer.setPadding(dp(18),dp(12),dp(18),dp(12));footer.addView(action(settingsEditor>=0?"Salvează și aplică":label,true,settingsEditor>=0?this::closeSettings:next),new LinearLayout.LayoutParams(-1,dp(54)));root.addView(footer);
 }
 void renderSetup(){
  int scrollY=setupScroll!=null&&displayedSetupStep==onboarding?setupScroll.getScrollY():0;displayedSetupStep=onboarding;
  root=col();root.setBackgroundColor(CREAM);applyInsets(root);setContentView(root);root.requestApplyInsets();
  LinearLayout header=row();header.setBackgroundColor(WHITE);header.setPadding(dp(18),dp(8),dp(18),dp(8));if(onboarding>0||settingsEditor>=0){header.addView(action("‹",false,()->{if(settingsEditor>=0)closeSettings();else{onboarding--;renderSetup();}}),new LinearLayout.LayoutParams(dp(42),dp(42)));gapHorizontal(header,12);}
  LinearLayout brand=brandHeader(23,28);header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));header.addView(text(settingsEditor>=0?"Setări":String.format(Locale.ROOT,"%02d / 08",onboarding+1),12,MUTED,true));root.addView(header);
  if(settingsEditor<0){LinearLayout step=col();step.setBackgroundColor(WHITE);step.setPadding(dp(18),dp(4),dp(18),dp(13));LinearLayout line=row();line.addView(text("CONFIGURARE PERSONALIZATĂ",10,GREEN,true),new LinearLayout.LayoutParams(0,-2,1));line.addView(text((onboarding+1)*100/8+"%",11,MUTED,true));step.addView(line);gap(step,7);ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(8);progress.setProgress(onboarding+1);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));step.addView(progress,new LinearLayout.LayoutParams(-1,dp(5)));root.addView(step);}
  ScrollView sc=new ScrollView(this);setupScroll=sc;sc.setFillViewport(true);sc.setVerticalScrollBarEnabled(false);body=col();body.setPadding(dp(18),dp(16),dp(18),dp(18));sc.addView(body);body.setClipChildren(false);body.setClipToPadding(false);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  if(onboarding==0)setupStore();else if(onboarding==1)setupBudget();else if(onboarding==2)setupGoals();else if(onboarding==3)setupCuisine();else if(onboarding==4)setupDiet();else if(onboarding==5)setupPersonal();else if(onboarding==6)setupEquipment();else setupCooking();sc.post(()->sc.scrollTo(0,scrollY));
 }
 android.graphics.Bitmap storeLogo(int i){
  String key="store_"+i;android.graphics.Bitmap cached=photos.get(key);if(cached!=null)return cached;
  try(InputStream in=getAssets().open("stores/"+i+".png")){android.graphics.Bitmap b=android.graphics.BitmapFactory.decodeStream(in);if(b!=null)photos.put(key,b);return b;}catch(IOException e){return null;}
 }
 void eyebrow(String t){TextView tag=text(t,11,GREEN,true);tag.setLetterSpacing(.08f);tag.setBackground(bg(SOFT,10,false));tag.setPadding(dp(9),dp(5),dp(9),dp(5));body.addView(tag,new LinearLayout.LayoutParams(-2,-2));gap(body,10);}
 private android.graphics.Bitmap normalizedLogo(int i){
  String key="normalized_store_"+i;android.graphics.Bitmap old=photos.get(key);if(old!=null)return old;android.graphics.Bitmap src=storeLogo(i);if(src==null)return null;int w=src.getWidth(),h=src.getHeight(),left=w,top=h,right=-1,bottom=-1;
  int[] pixels=new int[w];for(int y=0;y<h;y++){src.getPixels(pixels,0,w,0,y,w,1);for(int x=0;x<w;x++){int c=pixels[x];if(Color.alpha(c)>40&&!(Color.red(c)>244&&Color.green(c)>244&&Color.blue(c)>244)){left=Math.min(left,x);right=Math.max(right,x);top=Math.min(top,y);bottom=Math.max(bottom,y);}}}
  if(right<left||bottom<top)return src;android.graphics.Bitmap crop=android.graphics.Bitmap.createBitmap(src,left,top,right-left+1,bottom-top+1);photos.put(key,crop);return crop;
 }
 void setupStore(){
  eyebrow("SUPERMARKET");bigTitle(body,"Magazinul tău");subtitle(body,"Alege supermarketul preferat. Îl poți schimba oricând.");
  for(int i=0;i<stores.size();i+=2){LinearLayout rr=row();rr.setGravity(Gravity.TOP);for(int k=i;k<Math.min(i+2,stores.size());k++){final int ix=k;boolean active=store==ix;LinearLayout c=col();c.setGravity(Gravity.CENTER_HORIZONTAL);c.setPadding(dp(10),dp(9),dp(10),dp(9));GradientDrawable bg=bg(active?SOFT:WHITE,18,true);bg.setStroke(dp(active?2:1),active?GREEN:LINE);c.setBackground(bg);
   FrameLayout mark=new FrameLayout(this);TextView ck=centered(active?"✓":"○",15,active?WHITE:MUTED,true);if(active)ck.setBackground(bg(GREEN,12,false));mark.addView(ck,new FrameLayout.LayoutParams(dp(23),dp(23),Gravity.END|Gravity.TOP));c.addView(mark,new LinearLayout.LayoutParams(-1,dp(23)));
   FrameLayout logoFrame=new FrameLayout(this);logoFrame.setBackground(bg(WHITE,12,false));android.graphics.Bitmap logo=normalizedLogo(ix);if(logo!=null){ImageView iv=new ImageView(this);iv.setScaleType(ImageView.ScaleType.FIT_CENTER);iv.setImageBitmap(logo);iv.setContentDescription(stores.get(ix));logoFrame.addView(iv,new FrameLayout.LayoutParams(dp(74),dp(34),Gravity.CENTER));}else{logoFrame.addView(centered(stores.get(ix),12,GREEN,true),new FrameLayout.LayoutParams(-1,-1));}c.addView(logoFrame,new LinearLayout.LayoutParams(dp(94),dp(46)));gap(c,8);c.addView(centered(stores.get(ix),13,DARK,true));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(116),1);p.setMargins(0,0,k%2==0?dp(8):0,dp(8));rr.addView(c,p);ripple(c,false);c.setOnClickListener(v->{haptic(c);store=ix;save();renderSetup();});}body.addView(rr);}
  gap(body,7);LinearLayout info=card(body);info.setBackground(bg(SOFT,15,false));note(info,"Prețuri orientative din datele disponibile. Nu sunt actualizate în timp real.");setupFooter("Continuă →",()->{onboarding=1;renderSetup();});
 }

 void smallSection(LinearLayout l,String label){l.addView(text(label,14,DARK,true));gap(l,8);}
 TextView sectionChip(String label,boolean on,Runnable callback){TextView v=action(label,on,callback);v.setTextSize(13);v.setMinHeight(dp(44));return v;}
 void setupBudget(){
  eyebrow("BUGET ȘI FAMILIE");bigTitle(body,"Buget și familie");subtitle(body,"Alege suma și perioada pentru care planificăm mesele.");
  LinearLayout b=card(body);b.setPadding(dp(18),dp(17),dp(18),dp(16));b.setBackground(bg(GREEN,22,false));
  LinearLayout rr=row();rr.addView(text("Buget total",13,0xffd5e4d8,true),new LinearLayout.LayoutParams(0,-2,1));TextView edit=text("Editează ✎",13,WHITE,true);rr.addView(edit);b.addView(rr);gap(b,7);
  TextView amount=text(budget+" lei",38,WHITE,true);amount.setLetterSpacing(-0.045f);b.addView(amount);gap(b,8);
  SeekBar slider=new SeekBar(this);slider.setMax(199);slider.setProgress(Math.max(0,Math.min(199,(budget-10)/10)));slider.setProgressTintList(android.content.res.ColorStateList.valueOf(0xffb9d2a5));slider.setThumbTintList(android.content.res.ColorStateList.valueOf(WHITE));slider.setContentDescription("Buget în lei, de la 10 la 2000");b.addView(slider,new LinearLayout.LayoutParams(-1,dp(44)));
  LinearLayout limits=row();limits.addView(text("10 lei",12,0xffd5e4d8,false),new LinearLayout.LayoutParams(0,-2,1));limits.addView(text("2.000 lei",12,0xffd5e4d8,false));b.addView(limits);gap(b,12);
  TextView perDay=text("",13,WHITE,true);b.addView(perDay);Runnable refresh=()->{amount.setText(budget+" lei");perDay.setText(String.format(Locale.forLanguageTag("ro-RO"),"%.2f lei / persoană / zi",(double)budget/(Math.max(1,people)*Math.max(1,days))));};refresh.run();
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int progress,boolean user){if(user){budget=10+progress*10;refresh.run();}}public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){save();}});
  edit.setOnClickListener(v->{EditText input=new EditText(this);input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);input.setText(""+budget);input.setSelectAllOnFocus(true);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Buget exact (lei)").setView(input).setNegativeButton("Anulează",null).setPositiveButton("Salvează",null).create();dialog.setOnShowListener(x->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(y->{try{int val=Integer.parseInt(input.getText().toString());if(val<1||val>100000)throw new NumberFormatException();budget=val;slider.setProgress(Math.max(0,Math.min(199,(budget-10)/10)));refresh.run();save();dialog.dismiss();}catch(NumberFormatException e){input.setError("1–100.000 lei");}}));dialog.show();});
  LinearLayout family=card(body);LinearLayout fr=row();fr.addView(text("Persoane",16,DARK,true),new LinearLayout.LayoutParams(0,-2,1));TextView count=text(""+people,26,GREEN,true);count.setGravity(Gravity.CENTER);fr.addView(action("−",false,()->{people=Math.max(1,people-1);count.setText(""+people);refresh.run();save();}),new LinearLayout.LayoutParams(dp(42),dp(45)));fr.addView(count,new LinearLayout.LayoutParams(dp(48),-2));fr.addView(action("+",false,()->{people=Math.min(12,people+1);count.setText(""+people);refresh.run();save();}),new LinearLayout.LayoutParams(dp(42),dp(45)));family.addView(fr);
  LinearLayout dc=card(body);smallSection(dc,"Perioada");LinearLayout dr=row();for(int value:new int[]{1,3,7,14}){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,value==14?0:dp(5),0);TextView chip=sectionChip(value==1?"1 zi":value+" zile",days==value,()->{});chip.setOnClickListener(v->{days=value;for(int j=0;j<dr.getChildCount();j++){TextView t=(TextView)dr.getChildAt(j);boolean sel=t==chip;t.setBackground(bg(sel?GREEN:SOFT,14,false));t.setTextColor(sel?Color.WHITE:GREEN);}refresh.run();save();});dr.addView(chip,p);}dc.addView(dr);
  note(body,"Buget țintă · verificat când coșul are toate prețurile.");
  setupFooter("Continuă  →",()->{save();onboarding=2;renderSetup();});
 }

 boolean cuisineAllowed(JSONObject r){return selected.isEmpty()||selected.contains(r.optString("cuisine"))||(r.optString("cuisine").equals("global")&&r.optString("meal").equals("gustare"));}
 boolean mealFits(JSONObject r,String meal){String m=r.optString("meal");return m.equals(meal)||(meal.equals("gustare")&&m.equals("desert"));}

 void option(LinearLayout parent,String name,String desc,boolean active,boolean multi,Runnable cb){
   LinearLayout r=row();r.setPadding(dp(15),dp(14),dp(15),dp(14));GradientDrawable d=bg(active?SOFT:WHITE,16,true);d.setStroke(dp(active?2:1),active?GREEN:LINE);r.setBackground(d);
   LinearLayout label=col();label.addView(text(name,16,DARK,true));if(!desc.isEmpty()){gap(label,4);label.addView(text(desc,12,MUTED,false));}r.addView(label,new LinearLayout.LayoutParams(0,-2,1));gapHorizontal(r,10);
   TextView state=text(active?"✓":(multi?"+":"○"),20,active?GREEN:MUTED,true);state.setGravity(Gravity.CENTER);state.setContentDescription(active?"Selectat":"Neselectat");r.addView(state,new LinearLayout.LayoutParams(dp(28),dp(34)));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);parent.addView(r,p);r.setOnClickListener(v->cb.run());
 }

 class PreferenceIcon extends android.graphics.drawable.Drawable{
  final String kind;PreferenceIcon(String k){kind=k;}
  @Override public void draw(android.graphics.Canvas c){android.graphics.Rect b=getBounds();c.save();c.translate(b.left,b.top);c.scale(b.width()/32f,b.height()/32f);android.graphics.Paint p=new android.graphics.Paint(3);p.setColor(GREEN);p.setStrokeWidth(1.7f);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);p.setStyle(android.graphics.Paint.Style.STROKE);android.graphics.Path q=new android.graphics.Path();
   switch(kind){
   case "stove":c.drawRoundRect(4,5,28,27,3,3,p);c.drawCircle(11,12,4,p);c.drawCircle(21,12,4,p);c.drawCircle(11,22,3,p);c.drawCircle(21,22,3,p);break;
   case "oven":c.drawRoundRect(5,3,27,29,3,3,p);c.drawLine(5,10,27,10,p);c.drawRoundRect(9,14,23,25,2,2,p);c.drawCircle(11,6.5f,1,p);c.drawCircle(21,6.5f,1,p);break;
   case "airfryer":c.drawRoundRect(7,3,25,29,5,5,p);c.drawLine(7,15,25,15,p);c.drawCircle(16,9,3,p);c.drawLine(13,20,19,20,p);c.drawLine(16,20,16,25,p);break;
   case "blender":q.moveTo(9,4);q.lineTo(23,4);q.lineTo(20,19);q.lineTo(12,19);q.close();c.drawPath(q,p);c.drawRoundRect(9,20,23,29,2,2,p);c.drawLine(23,7,27,7,p);c.drawLine(27,7,27,14,p);c.drawLine(27,14,21,14,p);break;
   case "microwave":c.drawRoundRect(3,8,29,25,3,3,p);c.drawRoundRect(6,11,21,22,2,2,p);c.drawCircle(25,13,1,p);c.drawCircle(25,19,2,p);break;
   case "grill":c.drawOval(4,8,28,20,p);c.drawLine(7,11,25,11,p);c.drawLine(5,14,27,14,p);c.drawLine(8,17,24,17,p);c.drawLine(12,20,7,29,p);c.drawLine(20,20,25,29,p);break;
   case "heart":q.moveTo(16,26);q.cubicTo(3,18,3,9,10,7);q.cubicTo(13,6,15,8,16,11);q.cubicTo(18,8,21,6,24,7);q.cubicTo(31,10,28,19,16,26);c.drawPath(q,p);break;
   case "joints":c.drawCircle(9,8,4,p);c.drawCircle(23,24,4,p);c.drawLine(12,11,20,19,p);c.drawLine(8,13,17,22,p);break;
   case "protein":c.drawRoundRect(5,11,9,21,1,1,p);c.drawRoundRect(23,11,27,21,1,1,p);c.drawLine(9,16,23,16,p);c.drawLine(3,14,3,18,p);c.drawLine(29,14,29,18,p);break;
   case "budget":c.drawRoundRect(4,8,28,24,4,4,p);c.drawRoundRect(19,13,29,19,2,2,p);c.drawCircle(23,16,1,p);break;
   case "salt":q.moveTo(12,6);q.lineTo(20,6);q.lineTo(23,25);q.lineTo(9,25);q.close();c.drawPath(q,p);c.drawLine(10,11,22,11,p);c.drawCircle(14,8,0.6f,p);c.drawCircle(18,8,0.6f,p);break;
   case "fish":q.moveTo(4,16);q.quadTo(13,5,23,16);q.lineTo(29,10);q.lineTo(29,22);q.lineTo(23,16);q.quadTo(13,27,4,16);c.drawPath(q,p);c.drawCircle(9,16,1,p);break;
   case "repeat":q.moveTo(6,13);q.lineTo(6,8);q.lineTo(24,8);q.lineTo(20,4);q.moveTo(24,8);q.lineTo(20,12);q.moveTo(26,19);q.lineTo(26,24);q.lineTo(8,24);q.lineTo(12,20);q.moveTo(8,24);q.lineTo(12,28);c.drawPath(q,p);break;
   case "all":c.drawCircle(16,16,11,p);c.drawOval(11,5,21,27,p);c.drawLine(5,16,27,16,p);break;
   case "no_pork":c.drawCircle(16,16,11,p);c.drawLine(8,8,24,24,p);break;
   default:q.moveTo(7,25);q.cubicTo(5,10,17,6,27,5);q.cubicTo(28,18,20,28,7,25);c.drawPath(q,p);c.drawLine(7,25,22,10,p);c.drawLine(13,19,12,12,p);c.drawLine(17,15,24,16,p);break;
  }c.restore();}
  @Override public void setAlpha(int a){}@Override public void setColorFilter(android.graphics.ColorFilter f){}@Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
 }
 View preferenceTile(String label,String icon,boolean selectedNow,Runnable cb){
  LinearLayout tile=row();tile.setGravity(Gravity.CENTER_VERTICAL);tile.setPadding(dp(9),dp(10),dp(9),dp(10));GradientDrawable d=bg(selectedNow?SOFT:WHITE,16,true);d.setStroke(dp(selectedNow?2:1),selectedNow?GREEN:LINE);tile.setBackground(d);
  ImageView iv=new ImageView(this);iv.setImageDrawable(new PreferenceIcon(icon));iv.setPadding(dp(7),dp(7),dp(7),dp(7));iv.setBackground(bg(selectedNow?WHITE:SOFT,12,false));tile.addView(iv,new LinearLayout.LayoutParams(dp(36),dp(36)));gapHorizontal(tile,7);TextView name=text(label,13,DARK,true);name.setMinLines(2);name.setGravity(Gravity.CENTER_VERTICAL);tile.addView(name,new LinearLayout.LayoutParams(0,-2,1));TextView mark=centered(selectedNow?"✓":"○",13,selectedNow?WHITE:MUTED,true);if(selectedNow)mark.setBackground(bg(GREEN,10,false));tile.addView(mark,new LinearLayout.LayoutParams(dp(19),dp(19)));tile.setMinimumHeight(dp(88));tile.setContentDescription(label+(selectedNow?", selectat":""));ripple(tile,false);tile.setOnClickListener(v->{haptic(tile);cb.run();});return tile;
 }

 void addTileRow(View a,View b){LinearLayout r=row();r.setGravity(Gravity.TOP);r.setClipChildren(false);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,dp(8),dp(8));r.addView(a,p);LinearLayout.LayoutParams p2=new LinearLayout.LayoutParams(0,-2,1);p2.bottomMargin=dp(8);r.addView(b,p2);body.addView(r);}
 void setupGoals(){
  eyebrow("OBIECTIV");bigTitle(body,"Obiectivul tău");subtitle(body,"Selectează un obiectiv principal și preferințele opționale.");
  String[] keys={"balanced","light","protein","budget"}, names={"Echilibrat","Mese ușoare","Mai multe proteine","Economie"},icons={"leaf","leaf","protein","budget"};
  for(int i=0;i<keys.length;i+=2){final int a=i,b=i+1;addTileRow(preferenceTile(names[a],icons[a],goal.equals(keys[a]),()->{goal=keys[a];save();renderSetup();}),preferenceTile(names[b],icons[b],goal.equals(keys[b]),()->{goal=keys[b];save();renderSetup();}));}
  gap(body,9);smallSection(body,"Preferințe nutriționale · opțional");
  String[] pk={"heart","joints","fiber","salt","no_added_salt","fish"},pn={"Inimă","Articulații","Mai multe fibre","Mai puțină sare","Fără sare adăugată","Prefer pește"},pi={"heart","joints","leaf","salt","salt","fish"};
  for(int i=0;i<pk.length;i+=2){final int a=i,b=i+1;addTileRow(preferenceTile(pn[a],pi[a],priorities.contains(pk[a]),()->togglePriority(pk[a])),preferenceTile(pn[b],pi[b],priorities.contains(pk[b]),()->togglePriority(pk[b])));}
  note(body,"Fără sare adăugată filtrează strict ingredientele cunoscute; verifică etichetele. Nu înseamnă zero sodiu. Restul sunt preferințe orientative, nu recomandări medicale.");setupFooter("Continuă  →",()->{onboarding=3;renderSetup();});
 }
 void togglePriority(String k){if(!priorities.add(k))priorities.remove(k);save();renderSetup();}
 String representative(String code){switch(code){case "ro":return "r001";case "it":return "r045";case "mx":return "r048";case "us":return "r053";case "gr":return "r012";case "fr":return "r057";case "cn":return "r095";case "jp":return "r092";case "in":return "r101";case "tr":return "r081";case "es":return "r060";case "lb":return "r033";default:for(JSONObject recipe:recipes.values())if(recipe.optString("cuisine").equals(code)&&photoCredits.has(recipe.optString("id")))return recipe.optString("id");return "";}}

 class RatioFrame extends FrameLayout{
  RatioFrame(){super(MainActivity.this);}
  @Override protected void onMeasure(int ws,int hs){int w=View.MeasureSpec.getSize(ws);if(w>0)super.onMeasure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(Math.round(w*.75f),View.MeasureSpec.EXACTLY));else super.onMeasure(ws,hs);}
 }
 View fullPhoto(JSONObject r){RatioFrame frame=new RatioFrame();frame.setBackground(bg(SOFT,12,false));frame.setClipToOutline(true);frame.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));bindPhoto(frame,r,true);return frame;}
 View cuisineTile(String id){
  boolean on=selected.contains(id);LinearLayout c=row();c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(9),dp(10),dp(9),dp(10));GradientDrawable d=bg(on?SOFT:WHITE,16,true);d.setStroke(dp(on?2:1),on?GREEN:LINE);c.setBackground(d);
  JSONObject r=recipes.get(representative(id));if(r!=null&&photoCredits.has(r.optString("id")))c.addView(photo(r,44,44));else{ImageView iv=new ImageView(this);iv.setImageDrawable(new PreferenceIcon("all"));iv.setPadding(dp(9),dp(9),dp(9),dp(9));iv.setBackground(bg(SOFT,12,false));c.addView(iv,new LinearLayout.LayoutParams(dp(44),dp(44)));}
  gapHorizontal(c,8);LinearLayout labels=col();labels.addView(text(cuisineName(id),13,DARK,true));int count=0;for(JSONObject recipe:recipes.values())if(recipe.optString("cuisine").equals(id))count++;labels.addView(text(count+" rețete",11,MUTED,false));c.addView(labels,new LinearLayout.LayoutParams(0,-2,1));TextView mark=centered(on?"✓":"○",13,on?WHITE:MUTED,true);if(on)mark.setBackground(bg(GREEN,10,false));c.addView(mark,new LinearLayout.LayoutParams(dp(19),dp(19)));c.setMinimumHeight(dp(86));c.setContentDescription(cuisineName(id)+(on?", selectat":""));ripple(c,false);c.setOnClickListener(v->{haptic(c);if(!selected.add(id))selected.remove(id);save();renderSetup();});return c;
 }

 void setupCuisine(){
  eyebrow("BUCĂTĂRII");bigTitle(body,"Bucătăriile tale");subtitle(body,"Alege gusturile care îți plac sau explorează toate bucătăriile.");
  TextView all=action(selected.isEmpty()?"✓  Toate bucătăriile":"Toate bucătăriile",selected.isEmpty(),()->{selected.clear();save();renderSetup();});body.addView(all,new LinearLayout.LayoutParams(-1,dp(45)));gap(body,11);
  String[] popular={"ro","it","mx","cn","us","gr","fr","jp","in","tr","es","lb"};LinkedHashSet<String> displayed=new LinkedHashSet<>();for(String id:popular)if(cuisines.containsKey(id))displayed.add(id);if(showMoreCuisines)displayed.addAll(cuisines.keySet());else displayed.addAll(selected);
  ArrayList<String> ids=new ArrayList<>(displayed);for(int i=0;i<ids.size();i+=2)addTileRow(cuisineTile(ids.get(i)),i+1<ids.size()?cuisineTile(ids.get(i+1)):new View(this));
  button(body,showMoreCuisines?"Arată mai puține":"Toate cele "+cuisines.size()+" bucătării  ↓",false,()->{showMoreCuisines=!showMoreCuisines;renderSetup();});
  note(body,"Completările din alte bucătării sunt marcate în meniu.");setupFooter("Continuă  →",()->{onboarding=4;renderSetup();});
 }
 void setupDiet(){
  eyebrow("STIL ALIMENTAR");bigTitle(body,"Stilul tău alimentar");subtitle(body,"Alege dieta și alimentele pe care vrei să le eviți.");
  String[] keys={"all","vegetarian","no_pork","pescatarian"},names={"Fără restricții","Vegetarian","Fără porc","Pescatarian"},icons={"all","leaf","no_pork","fish"};
  for(int i=0;i<4;i+=2){final int a=i,b=i+1;addTileRow(preferenceTile(names[a],icons[a],diet.equals(keys[a]),()->{diet=keys[a];save();renderSetup();}),preferenceTile(names[b],icons[b],diet.equals(keys[b]),()->{diet=keys[b];save();renderSetup();}));}
  gap(body,10);smallSection(body,"Ingrediente de evitat · opțional");
  String[] ak={"lapte","gluten","oua","arahide","fructe cu coaja","soia","peste","crustacee","susan","telina","mustar"};String[] an={"Lapte","Gluten","Ouă","Arahide","Nuci","Soia","Pește","Crustacee","Susan","Țelină","Muștar"};
  for(int i=0;i<ak.length;i+=3){LinearLayout r=row();for(int j=i;j<Math.min(i+3,ak.length);j++){final int ix=j;TextView chip=sectionChip((avoid.contains(ak[j])?"✓ ":"")+an[j],avoid.contains(ak[j]),()->{if(!avoid.add(ak[ix]))avoid.remove(ak[ix]);save();renderSetup();});chip.setTextSize(12);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,dp(5),dp(6));r.addView(chip,p);}for(int j=Math.min(i+3,ak.length);j<i+3;j++)r.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));body.addView(r);}
  button(body,"Ingrediente preferate sau excluse  ›",false,this::ingredientPreferences);note(body,"Filtru orientativ, nu protecție pentru alergii. Verifică etichetele și contaminarea încrucișată.");setupFooter("Continuă  →",()->{onboarding=5;renderSetup();});
 }
 
 void ingredientPreferences(){
  LinearLayout wrap=col();wrap.setPadding(dp(16),dp(8),dp(16),dp(8));EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Caută ingredient");wrap.addView(search);
  ScrollView sc=new ScrollView(this);LinearLayout list=col();sc.addView(list);wrap.addView(sc,new LinearLayout.LayoutParams(-1,dp(360)));
  Set<String> likes=new LinkedHashSet<>(preferredIngredients), dislikes=new LinkedHashSet<>(excludedIngredients);
  Runnable draw=()->{list.removeAllViews();String q=normalize(search.getText().toString());for(JSONObject ing:ingredients.values()){String id=ing.optString("id"),name=ing.optString("name");if(!normalize(name).contains(q)||id.equals("i150"))continue;LinearLayout rr=row();rr.setPadding(0,dp(5),0,dp(5));rr.addView(text(name,14,DARK,true),new LinearLayout.LayoutParams(0,-2,1));TextView like=sectionChip(likes.contains(id)?"♥":"♡",likes.contains(id),()->{}), dislike=sectionChip(dislikes.contains(id)?"✓ Evit":"Evit",dislikes.contains(id),()->{});like.setContentDescription("Prefer "+name);dislike.setContentDescription("Evit "+name);rr.addView(like,new LinearLayout.LayoutParams(dp(48),dp(44)));gapHorizontal(rr,4);rr.addView(dislike,new LinearLayout.LayoutParams(dp(64),dp(44)));like.setOnClickListener(v->{if(!likes.add(id))likes.remove(id);else dislikes.remove(id);boolean a=likes.contains(id),b=dislikes.contains(id);like.setText(a?"♥":"♡");like.setBackground(bg(a?GREEN:SOFT,14,false));like.setTextColor(a?Color.WHITE:GREEN);dislike.setText(b?"✓ Evit":"Evit");dislike.setBackground(bg(b?GREEN:SOFT,14,false));dislike.setTextColor(b?Color.WHITE:GREEN);});dislike.setOnClickListener(v->{if(!dislikes.add(id))dislikes.remove(id);else likes.remove(id);boolean a=likes.contains(id),b=dislikes.contains(id);like.setText(a?"♥":"♡");like.setBackground(bg(a?GREEN:SOFT,14,false));like.setTextColor(a?Color.WHITE:GREEN);dislike.setText(b?"✓ Evit":"Evit");dislike.setBackground(bg(b?GREEN:SOFT,14,false));dislike.setTextColor(b?Color.WHITE:GREEN);});list.addView(rr);line(list);}};
  search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int d){}public void onTextChanged(CharSequence s,int a,int b,int c){draw.run();}public void afterTextChanged(android.text.Editable e){}});draw.run();
  new AlertDialog.Builder(this).setTitle("Preferințe ingrediente").setView(wrap).setNegativeButton("Anulează",null).setPositiveButton("Salvează",(d,w)->{preferredIngredients.clear();preferredIngredients.addAll(likes);excludedIngredients.clear();excludedIngredients.addAll(dislikes);save();if(settingsEditor>=0){renderSetup();}else if(setupDone){regenerate();}else renderSetup();}).show();
 }
 void numberSetting(LinearLayout parent,String name,String unit,int value,int min,int max,java.util.function.IntConsumer done){
  LinearLayout rr=row();rr.setPadding(0,dp(5),0,dp(5));rr.addView(text(name,15,DARK,true),new LinearLayout.LayoutParams(0,-2,1));TextView val=sectionChip(value==0?"—":value+" "+unit,false,()->{});rr.addView(val,new LinearLayout.LayoutParams(dp(124),dp(44)));
  val.setOnClickListener(v->{EditText input=new EditText(this);input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);input.setHint(min+"–"+max);if(value>0)input.setText(""+value);AlertDialog dialog=new AlertDialog.Builder(this).setTitle(name+" ("+unit+")").setView(input).setNeutralButton("Șterge",(d,w)->done.accept(0)).setNegativeButton("Anulează",null).setPositiveButton("Salvează",null).create();dialog.setOnShowListener(x->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(y->{try{int n=Integer.parseInt(input.getText().toString());if(n<min||n>max)throw new NumberFormatException();done.accept(n);dialog.dismiss();}catch(NumberFormatException e){input.setError(min+"–"+max);}}));dialog.show();});parent.addView(rr);
 }
 void refreshPersonal(){save();renderSetup();}
 int estimatedMaintenance(){
  if(!adultProfile||age<19||age>78||heightCm<120||weightKg<35||profileSex.isEmpty()||activityLevel<1||activityLevel>3)return 0;
  double rest=10.0*weightKg+6.25*heightCm-5.0*age+(profileSex.equals("male")?5:-161);double[] factor={0,1.2,1.55,1.725};return (int)(Math.round(rest*factor[activityLevel]/50.0)*50);
 }
 void setupPersonal(){
  eyebrow("PROFIL ALIMENTAR");bigTitle(body,"Profil nutrițional");
  subtitle(body,"Opțional, pentru un adult. Personalizează reperele, nu porțiile întregii familii.");LinearLayout intro=card(body);intro.setBackground(bg(SOFT,20,false));intro.addView(text("De ce merită să îl completezi?",18,GREEN,true));gap(intro,8);note(intro,"Poți stabili repere de energie și proteine, folosite la alegerea meselor. Poți continua și fără aceste date.");
  LinearLayout consent=card(body);Switch sw=new Switch(this);sw.setText("Am cel puțin 19 ani");sw.setTextColor(DARK);sw.setChecked(adultProfile);consent.addView(sw);sw.setOnCheckedChangeListener((b,on)->{adultProfile=on;if(!on){age=heightCm=weightKg=targetKcal=targetProtein=activityLevel=0;profileSex="";}refreshPersonal();});
  if(adultProfile){
   LinearLayout p=card(body);numberSetting(p,"Vârstă","ani",age,19,78,x->{age=x;refreshPersonal();});line(p);numberSetting(p,"Înălțime","cm",heightCm,120,230,x->{heightCm=x;refreshPersonal();});line(p);numberSetting(p,"Greutate","kg",weightKg,35,250,x->{weightKg=x;refreshPersonal();});
   smallSection(p,"Sex utilizat pentru estimare");LinearLayout sr=row();for(String sex:new String[]{"female","male"}){TextView a=sectionChip(sex.equals("female")?"Feminin":"Masculin",profileSex.equals(sex),()->{profileSex=sex;refreshPersonal();});sr.addView(a,new LinearLayout.LayoutParams(0,dp(44),1));gapHorizontal(sr,4);}p.addView(sr);gap(p,9);smallSection(p,"Activitate fizică");LinearLayout ar=row();String[] labels={"Redusă","Moderată","Ridicată"};for(int i=0;i<3;i++){final int ix=i+1;ar.addView(sectionChip(labels[i],activityLevel==ix,()->{activityLevel=ix;refreshPersonal();}),new LinearLayout.LayoutParams(0,dp(44),1));gapHorizontal(ar,3);}p.addView(ar);
   int estimate=estimatedMaintenance();if(estimate>0){LinearLayout c=card(body);c.setBackground(bg(SOFT,18,false));c.addView(text("Menținere estimată",13,MUTED,true));c.addView(text(estimate+" kcal / zi",27,GREEN,true));note(c,"Estimare Mifflin–St Jeor + activitate. Nu este țintă medicală.");if(estimate>=1500&&estimate<=6000)button(c,"Folosește ca reper",false,()->{targetKcal=estimate;refreshPersonal();});}
   LinearLayout targets=card(body);smallSection(targets,"Ținte personale · opțional");numberSetting(targets,"Energie zilnică","kcal",targetKcal,1500,6000,x->{targetKcal=x;refreshPersonal();});line(targets);numberSetting(targets,"Proteine zilnice","g",targetProtein,30,250,x->{targetProtein=x;refreshPersonal();});note(targets,"Repere pentru alegerea meselor. Porțiile rămân egale; țintele nu sunt garantate.");
  }
  note(body,"Date locale pe telefon. Fără calcul pentru copii, sarcină sau afecțiuni medicale; discută cu un specialist.");setupFooter("Continuă  →",()->{save();onboarding=6;renderSetup();});
 }
 void setupEquipment(){
  eyebrow("BUCĂTĂRIA TA");bigTitle(body,"Bucătăria ta");subtitle(body,"Selectează aparatele pe care le ai la dispoziție.");
  String[] keys={"stove","oven","airfryer","blender","microwave","grill"},names={"Aragaz / plită","Cuptor","Air fryer","Blender","Microunde","Grătar"};
  for(int i=0;i<keys.length;i+=2){final int a=i,b=i+1;addTileRow(preferenceTile(names[a],keys[a],equipment.contains(keys[a]),()->toggleEquipment(keys[a])),preferenceTile(names[b],keys[b],equipment.contains(keys[b]),()->toggleEquipment(keys[b])));}
  note(body,"Alege ce ai. Rețetele fără echipament pot fi selectate oricând. Ai rețete dedicate pentru air fryer, microunde și grătar. Meniul ține cont de aparatele selectate.");
  setupFooter("Continuă  →",()->{save();onboarding=7;renderSetup();});
 }
 void toggleEquipment(String key){if(!equipment.add(key))equipment.remove(key);save();renderSetup();}
 boolean equipmentAllowed(JSONObject r){JSONArray req=equipmentData.optJSONArray(r.optString("id"));if(req==null)return false;for(int i=0;i<req.length();i++){String k=req.optString(i);if(k.equals("stove_or_grill")){if(!equipment.contains("stove")&&!equipment.contains("grill"))return false;}else if(!equipment.contains(k))return false;}return true;}
 void setMealCount(int count){
  mealsPerDay=count==3?3:4;
  mealKeys=mealsPerDay==3?new String[]{"mic_dejun","pranz","cina"}:new String[]{"mic_dejun","gustare","pranz","cina"};
  mealLabels=mealsPerDay==3?new String[]{"Mic dejun","Prânz","Cină"}:new String[]{"Mic dejun","Gustare","Prânz","Cină"};
 }
 void chooseMealCount(){
  LinearLayout content=col();android.app.Dialog[] d=new android.app.Dialog[1];for(int n:new int[]{3,4}){button(content,(mealsPerDay==n?"✓  ":"")+n+" mese · "+(n==3?"Mic dejun, prânz, cină":"Include gustare"),mealsPerDay==n,()->{d[0].dismiss();if(mealsPerDay!=n){setMealCount(n);save();regenerate();}});}d[0]=sheet("Câte mese pe zi?",content);
 }
 void setupCooking(){
  eyebrow("RITMUL TĂU");bigTitle(body,"Ritmul tău");subtitle(body,"Alege timpul, mesele zilnice și varietatea.");smallSection(body,"Timp maxim pentru o rețetă");
  LinearLayout tc=card(body);LinearLayout tr=row();int[] times={15,30,45,0};String[] tl={"15 min","30 min","45 min","Oricât"};for(int i=0;i<times.length;i++){final int ix=i;LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,i==3?0:dp(5),0);tr.addView(sectionChip(tl[i],cookLimit==times[i],()->{cookLimit=times[ix];save();renderSetup();}),p);}tc.addView(tr);
  smallSection(body,"Mese pe zi");
  LinearLayout mc=card(body);LinearLayout mr=row();
  mr.addView(sectionChip("3 mese",mealsPerDay==3,()->{setMealCount(3);save();renderSetup();}),new LinearLayout.LayoutParams(0,-2,1));
  gapHorizontal(mr,8);mr.addView(sectionChip("4 mese",mealsPerDay==4,()->{setMealCount(4);save();renderSetup();}),new LinearLayout.LayoutParams(0,-2,1));mc.addView(mr);
  note(mc,mealsPerDay==3?"Mic dejun · Prânz · Cină":"Mic dejun · Gustare · Prânz · Cină");
  smallSection(body,"Varietate");addTileRow(preferenceTile("Mese variate","leaf",repeatMode==0,()->{repeatMode=0;save();renderSetup();}),preferenceTile("Repetă unele mese","repeat",repeatMode==1,()->{repeatMode=1;save();renderSetup();}));
  gap(body,12);LinearLayout c=card(body);c.setBackground(bg(GREEN,22,false));c.addView(text("REZUMATUL PLANULUI",12,0xffb9d2a5,true));gap(c,10);c.addView(text(stores.get(store)+" · "+budget+" lei",23,WHITE,true));gap(c,8);c.addView(text(people+" persoane · "+days+" zile · "+(days*mealsPerDay)+" mese",14,WHITE,false));gap(c,6);c.addView(text(dietLabel()+" · "+goalLabel(),12,0xffd5e4d8,false));
  note(body,"Coșul este estimat din prețurile disponibile. Meniul urmărește reperele nutriționale.");setupFooter("Generează meniul  →",()->{setupDone=true;liked.clear();skipped.clear();save();dayIndex=0;tab=0;regenerate();});
 }

 void restartSetup(){setupDone=false;onboarding=0;showMoreCuisines=false;displayedSetupStep=-1;save();render();}

 boolean containsFish(JSONObject r){JSONArray a=r.optJSONArray("ingredients");if(a==null)return false;for(int j=0;j<a.length();j++){JSONObject li=a.optJSONObject(j),i=li==null?null:ingredients.get(li.optString("id"));if(i!=null&&i.optString("category").equals("peste")&&normalize(i.optString("allergens")).contains("peste"))return true;}return false;}
 boolean noAddedSalt(JSONObject r){JSONArray a=r.optJSONArray("ingredients");if(a==null||a.length()==0)return false;for(int j=0;j<a.length();j++){JSONObject li=a.optJSONObject(j);JSONObject i=li==null?null:ingredients.get(li.optString("id"));if(i==null)return false;String id=i.optString("id"),c=i.optString("category");if(id.equals("i110"))return false;
   // Conservative allowlist: foods without intentional salt in the named ingredient.
   if(Arrays.asList("i070","i071","i072","i075","i185","i200","i204","i054","i055","i059","i061","i063","i064","i065","i152","i077","i078","i199","i144","i145","i146","i147","i150","i178","i188","i189","i190","i207","i208","i087","i090","i091","i092","i103","i111","i112","i113","i114","i115","i116","i117","i118","i119","i120","i121","i123","i124","i125","i126","i127","i133","i134","i135","i166","i167","i168","i187","i195","i197","i203","i206","i210","i211","i218","i219","i221","i222","i223","i225","i226","i227","i229","i232","i233","i235","i237","i238","i239","i240","i242","i244","i245","i247","i249","i251","i252","i253","i260","i261","i264","i265","i270","i271","i272","i273","i278","i279","i280","i281","i283","i284","i288","i290","i292","i294","i296","i297","i298","i300","i301","i304","i305","i306","i307","i309","i310","i311","i312","i313","i314","i315","i316","i318","i319","i322","i323","i324","i326","i327","i329","i332","i333","i334","i337","i338","i339","i340","i341","i342","i344","i346","i347","i351","i355","i356","i357","i362","i363","i364","i368","i369","i370","i371","i372","i373","i374","i375","i376","i378","i380","i383").contains(id))continue;
   if((c.equals("legume")||c.equals("fructe"))&&!normalize(i.optString("name")).contains("conserv")&&!normalize(i.optString("name")).contains("murat"))continue;return false;
  }return true;}
 Double nutrientPerServing(JSONObject r,String key){JSONArray a=r.optJSONArray("ingredients");if(a==null||a.length()==0)return null;double sum=0;for(int j=0;j<a.length();j++){JSONObject li=a.optJSONObject(j),n=li==null?null:nutritionData.optJSONObject(li.optString("id"));if(n==null)return null;double grams=li.optDouble("quantity")*n.optDouble("grams_per_unit"),value=n.optDouble(key);if(!Double.isFinite(grams)||!Double.isFinite(value)||grams<0||value<0)return null;sum+=grams*value/100.0;}return sum/Math.max(1,r.optInt("servings",2));}
 boolean containsShellfish(JSONObject r){JSONArray a=r.optJSONArray("ingredients");if(a==null)return false;for(int j=0;j<a.length();j++){JSONObject li=a.optJSONObject(j),i=li==null?null:ingredients.get(li.optString("id"));if(i!=null&&i.optString("category").equals("peste")){String allergens=normalize(i.optString("allergens"));if(allergens.contains("crustacee")||allergens.contains("moluste"))return true;}}return false;}
 boolean needsEquipment(JSONObject r,String key){JSONArray a=equipmentData.optJSONArray(r.optString("id"));if(a!=null)for(int j=0;j<a.length();j++)if(key.equals(a.optString(j)))return true;return false;}
 boolean foodFilter(JSONObject r){switch(exploreFood){case "fish":return containsFish(r);case "shellfish":return containsShellfish(r);case "airfryer":return needsEquipment(r,"airfryer");case "grill":return needsEquipment(r,"grill")||needsEquipment(r,"stove_or_grill");case "no_added_salt":return noAddedSalt(r);case "sodium":Double na=nutrientPerServing(r,"sodium_mg");return na!=null&&na<=140;case "protein":double[] n=nutritionFor(r);return n!=null&&n[1]>=20;case "fiber":Double fi=nutrientPerServing(r,"fiber");return fi!=null&&fi>=6;case "sourced":return recipeSources.has(r.optString("id"));case "photo":return photoCredits.has(r.optString("id"));default:return true;}}
 boolean dietAllowed(JSONObject r){
  if(priorities.contains("no_added_salt")&&!noAddedSalt(r))return false;if(diet.equals("all")&&avoid.isEmpty()&&excludedIngredients.isEmpty())return true;JSONArray a=r.optJSONArray("ingredients");if(a==null)return false;
  for(int j=0;j<a.length();j++){JSONObject li=a.optJSONObject(j);JSONObject i=li==null?null:ingredients.get(li.optString("id"));if(i==null)return false;String name=normalize(i.optString("name")),cat=i.optString("category"),allerg=normalize(i.optString("allergens"));
    if(excludedIngredients.contains(li.optString("id"))||(excludedIngredients.contains("i071")&&li.optString("id").equals("i365"))||(excludedIngredients.contains("i152")&&li.optString("id").equals("i370"))||(excludedIngredients.contains("i058")&&li.optString("id").equals("i373"))||(excludedIngredients.contains("i022")&&li.optString("id").equals("i374"))||(excludedIngredients.contains("i019")&&li.optString("id").equals("i375"))||(excludedIngredients.contains("i087")&&li.optString("id").equals("i368"))||(excludedIngredients.contains("i055")&&li.optString("id").equals("i364"))||(excludedIngredients.contains("i033")&&li.optString("id").equals("i356"))||(excludedIngredients.contains("i065")&&li.optString("id").equals("i352"))||(excludedIngredients.contains("i067")&&li.optString("id").equals("i361"))||(excludedIngredients.contains("i103")&&Arrays.asList("i340","i351").contains(li.optString("id")))||(excludedIngredients.contains("i096")&&li.optString("id").equals("i342"))||(excludedIngredients.contains("i026")&&li.optString("id").equals("i347"))||(excludedIngredients.contains("i109")&&li.optString("id").equals("i335"))||(excludedIngredients.contains("i033")&&li.optString("id").equals("i338"))||(excludedIngredients.contains("i036")&&li.optString("id").equals("i337"))||(excludedIngredients.contains("i334")&&li.optString("id").equals("i339"))||(excludedIngredients.contains("i109")&&li.optString("id").equals("i327"))||(excludedIngredients.contains("i076")&&li.optString("id").equals("i328"))||(excludedIngredients.contains("i064")&&li.optString("id").equals("i330"))||(excludedIngredients.contains("i085")&&li.optString("id").equals("i332"))||(excludedIngredients.contains("i132")&&li.optString("id").equals("i326"))||(excludedIngredients.contains("i152")&&li.optString("id").equals("i288"))||(excludedIngredients.contains("i055")&&li.optString("id").equals("i294"))||(excludedIngredients.contains("i079")&&li.optString("id").equals("i295"))||(excludedIngredients.contains("i142")&&li.optString("id").equals("i299"))||(excludedIngredients.contains("i006")&&Arrays.asList("i266","i289","i297").contains(li.optString("id")))||(excludedIngredients.contains("i073")&&li.optString("id").equals("i276"))||(excludedIngredients.contains("i070")&&li.optString("id").equals("i277"))||(excludedIngredients.contains("i075")&&li.optString("id").equals("i285"))||(excludedIngredients.contains("i083")&&li.optString("id").equals("i282"))||(excludedIngredients.contains("i011")&&li.optString("id").equals("i256"))||(excludedIngredients.contains("i141")&&Arrays.asList("i202","i257","i258").contains(li.optString("id"))))return false;for(String excluded:avoid)if(allerg.contains(excluded))return false;
    if((diet.equals("vegetarian")||diet.equals("pescatarian"))&&(Arrays.asList("i191","i352").contains(li.optString("id"))))return false;
    if(diet.equals("vegetarian")&&(cat.equals("carne")||cat.equals("peste")||allerg.contains("peste")||allerg.contains("crustacee")))return false;
    if(diet.equals("pescatarian")&&cat.equals("carne"))return false;
    if(diet.equals("no_pork")&&(name.contains("porc")||name.contains("bacon")||name.contains("sunca")||name.contains("carnati")||name.contains("crenvursti")||name.contains("amestec")))return false;
  }return true;
 }
 int preferenceScore(JSONObject r){String id=r.optString("id");return scoreCache.computeIfAbsent(id,k->computePreferenceScore(r));}
 int computePreferenceScore(JSONObject r){
  JSONArray a=r.optJSONArray("ingredients");if(a==null)return 0;int plants=0,beans=0,protein=0,fish=0,omega=0,processed=0,addedSalt=0;
  for(int j=0;j<a.length();j++){JSONObject li=a.optJSONObject(j);JSONObject i=li==null?null:ingredients.get(li.optString("id"));if(i==null)continue;String n=normalize(i.optString("name")),c=i.optString("category");
    if(c.equals("legume")||c.equals("fructe"))plants++;if(c.equals("leguminoase"))beans++;
    if(c.equals("carne")||c.equals("peste")||c.equals("leguminoase")||c.equals("oua")||c.equals("lactate"))protein++;
    if(c.equals("peste"))fish++;if(n.contains("somon")||n.contains("macrou")||n.contains("sardine")||n.equals("nuci")||n.contains("ulei de masline"))omega++;
    if(n.contains("bacon")||n.contains("sunca")||n.contains("carnati")||n.contains("murata")||n.contains("sos de soia"))processed++;
    if(n.equals("sare"))addedSalt+=(int)Math.ceil(li.optDouble("quantity")/Math.max(1,r.optInt("servings",2)));
  }
  int score=plants+beans;if(goal.equals("light"))score+=2*plants-processed*3;else if(goal.equals("protein"))score+=protein*4;else if(goal.equals("budget"))score+=beans*3-a.length();
  if(priorities.contains("heart"))score+=2*plants+3*beans+3*fish+2*omega-3*processed;if(priorities.contains("joints"))score+=2*plants+4*omega;if(priorities.contains("fiber"))score+=2*plants+4*beans;if(priorities.contains("salt")){Double na=nutrientPerServing(r,"sodium_mg");score-=na==null?addedSalt*3+processed*4:(int)Math.min(60,na/40);}if(priorities.contains("fish")&&containsFish(r))score+=12;
  return score;
 }

 void dayStrip(LinearLayout l){
  HorizontalScrollView hs=new HorizontalScrollView(this);dateStripView=hs;hs.setHorizontalScrollBarEnabled(false);LinearLayout rr=row();String[] week={"Lu","Ma","Mi","Jo","Vi","Sâ","Du"};
  java.util.Calendar date=java.util.Calendar.getInstance();date.setTimeInMillis(prefs.getLong("planStartDate",System.currentTimeMillis()));for(int i=0;i<days;i++){final int d=i;LinearLayout chip=col();chip.setGravity(Gravity.CENTER);chip.setPadding(dp(4),dp(8),dp(4),dp(8));chip.setBackground(bg(i==dayIndex?GREEN:WHITE,14,i!=dayIndex));TextView top=text(week[(date.get(java.util.Calendar.DAY_OF_WEEK)+5)%7],12,i==dayIndex?Color.WHITE:MUTED,true);top.setGravity(Gravity.CENTER);chip.addView(top);gap(chip,3);TextView no=text(""+date.get(java.util.Calendar.DAY_OF_MONTH),19,i==dayIndex?Color.WHITE:DARK,true);no.setGravity(Gravity.CENTER);chip.addView(no);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(48),-2);p.setMargins(0,0,dp(6),0);rr.addView(chip,p);chip.setOnClickListener(v->{haptic(chip);dayIndex=d;prefs.edit().putInt("lastDayIndex",dayIndex).apply();render();enter(body,5);});date.add(java.util.Calendar.DAY_OF_MONTH,1);}hs.addView(rr);l.addView(hs);hs.post(()->hs.smoothScrollTo(Math.max(0,dayIndex*dp(54)-hs.getWidth()/2+dp(27)),0));gap(l,15);
 }

 void showDay(LinearLayout l){
  dayIndex=Math.max(0,Math.min(days-1,dayIndex));dayStrip(l);dailyNutritionCard(l,dayIndex);
  for(int m=0;m<mealKeys.length;m++){final int slot=dayIndex*mealKeys.length+m;LinearLayout line=row();line.addView(text(mealLabels[m]+(slotCooked(slot)?" · Preparată":""),16,GREEN,true),new LinearLayout.LayoutParams(0,-2,1));
   TextView swap=text("Schimbă ↻",12,GREEN,true);swap.setPadding(dp(10),dp(10),0,dp(10));swap.setOnClickListener(v->chooseReplacement(slot));if(!slotCooked(slot))line.addView(swap);l.addView(line);gap(l,4);
   String id=planSlots[slot];if(id==null){LinearLayout c=card(l);note(c,"Nicio opțiune. Ajustează echipamentele, timpul sau filtrele.");}else{JSONObject recipe=recipes.get(id);if(!cuisineAllowed(recipe))note(l,"Altă bucătărie");recipeCard(l,recipe);}
  }
 }
 void chooseReplacement(int slot){
  if(slotCooked(slot)){notifyUser("Masa este deja marcată ca preparată");return;}String current=planSlots[slot],meal=mealKeys[slot%mealKeys.length];
  ArrayList<JSONObject> choices=new ArrayList<>();
  for(JSONObject r:recipes.values()){String id=r.optString("id");if(id.equals(current)||!mealFits(r,meal)||!dietAllowed(r)||!equipmentAllowed(r)||(cookLimit>0&&r.optInt("minutes")>cookLimit))continue;
   if(demo){ArrayList<String> prospective=new ArrayList<>();for(int k=0;k<planSlots.length;k++)if(k!=slot&&planSlots[k]!=null)prospective.add(planSlots[k]);prospective.add(id);if(cost(aggregate(prospective))>budget*100L)continue;}choices.add(r);}
  Map<String,Double> ranks=new HashMap<>();for(JSONObject r:choices){String[] candidate=planSlots.clone();String id=r.optString("id");candidate[slot]=id;ranks.put(id,dayObjective(candidate,slot/mealsPerDay));}
  choices.sort(Comparator.comparing((JSONObject r)->!cuisineAllowed(r)).thenComparingDouble(r->ranks.get(r.optString("id"))));
  if(choices.isEmpty()){new AlertDialog.Builder(this).setTitle("Nu sunt alternative").setMessage("Încearcă alte preferințe sau un timp de gătit mai mare.").setPositiveButton("OK",null).show();return;}
  LinearLayout content=col();ListView list=new ListView(this);list.setDividerHeight(dp(1));list.setCacheColorHint(Color.TRANSPARENT);int height=Math.min(dp(420),Math.max(dp(180),getResources().getDisplayMetrics().heightPixels/2));content.addView(list,new LinearLayout.LayoutParams(-1,height));android.app.Dialog[] dialog=new android.app.Dialog[1];
  list.setAdapter(new BaseAdapter(){public int getCount(){return choices.size();}public Object getItem(int i){return choices.get(i);}public long getItemId(int i){return i;}public View getView(int position,View convert,ViewGroup parent){JSONObject r=choices.get(position);LinearLayout rr=row();rr.setPadding(dp(8),dp(8),dp(8),dp(8));rr.addView(photo(r,80,74));LinearLayout labels=col();labels.setPadding(dp(10),0,0,0);labels.addView(text(r.optString("title"),15,DARK,true));labels.addView(text(r.optInt("minutes")+" min · "+cuisineName(r.optString("cuisine")),12,MUTED,false));rr.addView(labels,new LinearLayout.LayoutParams(0,-2,1));return rr;}});
  list.setOnItemClickListener((parent,view,position,id)->{haptic(view);planSlots[slot]=choices.get(position).optString("id");plan.clear();for(String r:planSlots)if(r!=null)plan.add(r);checked.clear();prepareBasket();savePlan();dialog[0].dismiss();render();notifyUser("Masa a fost actualizată");});dialog[0]=sheet("Schimbă "+mealLabels[slot%mealLabels.length].toLowerCase(Locale.ROOT),content);
 }
 void savePlan(){
  JSONArray a=new JSONArray();for(String id:planSlots)a.put(id==null?JSONObject.NULL:id);SharedPreferences.Editor editor=prefs.edit().putString("manualPlan",a.toString()).putString("planKey",planKey());if(!prefs.contains("planStartDate")||!planKey().equals(prefs.getString("planKey","")))editor.putLong("planStartDate",System.currentTimeMillis());editor.apply();archiveCurrentPlan(a);saveShoppingChecks();CulinaryReminders.reschedule(this);publishWidgetPlan();
 }
 String planKey(){return store+"|"+budget+"|"+people+"|"+days+"|"+goal+"|"+diet+"|"+new TreeSet<>(selected)+"|"+new TreeSet<>(priorities)+"|"+new TreeSet<>(avoid)+"|"+cookLimit+"|"+repeatMode+"|"+new TreeSet<>(equipment)+"|"+new TreeSet<>(preferredIngredients)+"|"+new TreeSet<>(excludedIngredients)+"|"+adultProfile+"|"+targetKcal+"|"+targetProtein+"|"+demo+"|"+mealsPerDay+"|v23";}
 boolean restorePlan(){if(!setupDone||!planKey().equals(prefs.getString("planKey","")))return false;try{return applySavedSlots(new JSONArray(prefs.getString("manualPlan","[]")));}catch(JSONException ignored){return false;}}
 boolean applySavedSlots(JSONArray a){try{if(a.length()!=days*mealKeys.length)return false;String[] restored=new String[a.length()];ArrayList<String> ids=new ArrayList<>();for(int i=0;i<a.length();i++){if(a.isNull(i))continue;String id=a.getString(i);JSONObject r=recipes.get(id);if(r==null||!mealFits(r,mealKeys[i%mealKeys.length])||!dietAllowed(r)||!equipmentAllowed(r)||(cookLimit>0&&r.optInt("minutes")>cookLimit))return false;restored[i]=id;ids.add(id);}if(demo&&cost(aggregate(ids))>budget*100L)return false;planSlots=restored;plan.clear();plan.addAll(ids);return true;}catch(JSONException ignored){return false;}}
 void home(){
  eyebrow("SPAȚIUL TĂU CULINARY");bigTitle(body,displayName().isEmpty()?"Bine ai venit":"Salut, "+displayName()+"!");subtitle(body,"Meniurile tale, într-un singur loc.");
  LinearLayout hero=card(body);hero.setBackground(bg(GREEN,22,false));hero.setPadding(dp(18),dp(18),dp(18),dp(16));LinearLayout heading=row();heading.addView(text("Planul tău activ",19,WHITE,true),new LinearLayout.LayoutParams(0,-2,1));TextView edit=text("Setări ›",13,0xffb9d2a5,true);edit.setPadding(dp(6),dp(10),dp(6),dp(10));edit.setOnClickListener(w->goProfile(3));heading.addView(edit);hero.addView(heading);gap(hero,5);hero.addView(text(stores.get(store),13,0xffd5e4d8,false));gap(hero,18);
  LinearLayout stats=row();String[] values={days+"",people+"",mealsPerDay+""};String[] names={"Zile","Persoane","Mese/zi"};for(int i=0;i<3;i++){LinearLayout metric=col();metric.addView(text(values[i],25,WHITE,true));metric.addView(text(names[i],12,0xffd5e4d8,false));stats.addView(metric,new LinearLayout.LayoutParams(0,-2,1));}hero.addView(stats);gap(hero,16);hero.addView(action("Deschide planul meu",false,()->switchTab(2)),new LinearLayout.LayoutParams(-1,-2));
  LinearLayout fridge=card(body);fridge.setBackground(bg(SOFT,20,false));settingRow(fridge,12,"Frigiderul meu",pantryLots.size()+" loturi · "+soonCount()+" expiră curând",this::openPantry);settingRow(fridge,8,"Buget și cheltuieli","Verifică sumele înregistrate",this::openFinance);gap(body,7);LinearLayout section=row();section.addView(text("Mesele din ziua "+(dayIndex+1),21,DARK,true),new LinearLayout.LayoutParams(0,-2,1));TextView see=action("Calendar",false,this::calendarOverview);section.addView(see);body.addView(section);gap(body,10);
  LinearLayout list=card(body);list.setPadding(dp(12),dp(4),dp(12),dp(4));for(int m=0;m<mealsPerDay;m++){int slot=dayIndex*mealsPerDay+m;JSONObject recipe=slot<planSlots.length?recipes.get(planSlots[slot]):null;if(m>0)line(list);LinearLayout r=row();r.setPadding(dp(3),dp(9),dp(3),dp(9));if(recipe!=null)r.addView(photo(recipe,58,50));else{ImageView iv=new ImageView(this);iv.setImageDrawable(new NavIcon(2,GREEN));iv.setPadding(dp(12),dp(10),dp(12),dp(10));iv.setBackground(bg(SOFT,12,false));r.addView(iv,new LinearLayout.LayoutParams(dp(58),dp(50)));}gapHorizontal(r,12);LinearLayout labels=col();labels.addView(text(mealLabels[m]+(slotCooked(slot)?" · Preparată":""),11,GREEN,true));gap(labels,3);labels.addView(text(recipe==null?"Masă neplanificată":recipe.optString("title"),15,DARK,true));r.addView(labels,new LinearLayout.LayoutParams(0,-2,1));r.addView(text("›",22,MUTED,false));list.addView(r);ripple(r,false);r.setOnClickListener(w->{if(recipe!=null)detail(recipe);else switchTab(2);});}
  gap(body,8);title(body,"Rezumatul zilei");dashboard();
 }

 String cuisineName(String id){JSONObject x=cuisines.get(id);return x==null?id:x.optString("name");}
 String mealName(String id){switch(id){case "mic_dejun":return "Mic dejun";case "pranz":return "Prânz";case "cina":return "Cină";case "gustare":return "Gustare";case "desert":return "Desert";case "garnitura":return "Garnitură";case "sos":return "Sos";default:return id;}}
 boolean matches(JSONObject r){return (exploreCuisines.isEmpty()||exploreCuisines.contains(r.optString("cuisine")))&&foodFilter(r)&&(!onlyFavorites||favorites.contains(r.optString("id")))&&(exploreMeal.equals("all")||mealFits(r,exploreMeal))&&recipeSearch(r,normalize(query));}
 boolean recipeSearch(JSONObject r,String q){if(q.isEmpty()||normalize(r.optString("title")).contains(q))return true;JSONArray a=r.optJSONArray("ingredients");if(a!=null)for(int j=0;j<a.length();j++){JSONObject li=a.optJSONObject(j),i=li==null?null:ingredients.get(li.optString("id"));if(i!=null&&(normalize(i.optString("name")).contains(q)||(i.optString("id").equals("i011")&&("dovlecei".contains(q)||"zucchini".contains(q)))||(i.optString("id").equals("i256")&&("dovlecei galbeni".contains(q)||"zucchini galben".contains(q)))))return true;}return false;}
 String normalize(String s){return Normalizer.normalize(s.toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}","").trim();}
 void explore(){
  title(body,"Rețete din toată lumea");
  EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Caută rețetă sau ingredient…");search.setTextColor(DARK);search.setTextSize(15);search.setBackground(bg(WHITE,14,true));search.setPadding(dp(13),dp(10),dp(13),dp(10));search.setText(query);body.addView(search);gap(body,10);
  button(body,exploreCuisines.isEmpty()?"Toate bucătăriile  ▾":exploreCuisines.size()+" bucătării selectate  ▾",false,this::chooseCuisines);
  CheckBox fav=new CheckBox(this);fav.setText("Doar favorite");fav.setTextColor(DARK);fav.setChecked(onlyFavorites);body.addView(fav);
  LinearLayout results=col();HorizontalScrollView hs=new HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);LinearLayout filters=row();String[] keys={"all","mic_dejun","gustare","pranz","cina","garnitura","desert","sos"}, labels={"Toate","Mic dejun","Gustări","Prânz","Cină","Garnituri","Desert","Sosuri"};for(int n=0;n<keys.length;n++){final String key=keys[n];TextView chip=sectionChip(labels[n],exploreMeal.equals(key),()->{exploreMeal=key;exploreLimit=30;render();});LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-2,dp(44));cp.rightMargin=dp(6);filters.addView(chip,cp);}hs.addView(filters);body.addView(hs);gap(body,8);HorizontalScrollView foodScroll=new HorizontalScrollView(this);foodScroll.setHorizontalScrollBarEnabled(false);LinearLayout foodRow=row();String[] foodKeys={"all","fish","shellfish","airfryer","grill","no_added_salt","sodium","protein","fiber","sourced","photo"},foodNames={"Toate","Pește","Fructe de mare","Air fryer","Grătar","Fără sare adăugată","≤140 mg sodiu/porție","≥20 g proteine","≥6 g fibre","Cu sursă documentată","Cu fotografii"};for(int n=0;n<foodKeys.length;n++){final String key=foodKeys[n];TextView chip=sectionChip(foodNames[n],exploreFood.equals(key),()->{exploreFood=key;exploreLimit=30;render();});LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(44));p.rightMargin=dp(6);foodRow.addView(chip,p);}foodScroll.addView(foodRow);body.addView(foodScroll);if(exploreFood.equals("sodium")||exploreFood.equals("no_added_salt"))note(body,"Estimări din ingrediente generice; verifică etichetele. Fără sare adăugată nu înseamnă fără sodiu.");gap(body,8);body.addView(results);fillResults(results);
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){query=s.toString();exploreLimit=30;if(searchRefresh!=null)uiHandler.removeCallbacks(searchRefresh);searchRefresh=()->{if(results.isAttachedToWindow())fillResults(results);};uiHandler.postDelayed(searchRefresh,160);}public void afterTextChanged(Editable e){}});
  fav.setOnCheckedChangeListener((b,v)->{onlyFavorites=v;exploreLimit=30;fillResults(results);});
 }
 void fillResults(LinearLayout list){
  resultEpoch++;batchingResults=false;exploreResults=list;visibleResults=new ArrayList<>();renderedResults=0;list.removeAllViews();
  for(JSONObject r:recipes.values())if(matches(r))visibleResults.add(r);
  if(visibleResults.isEmpty()){emptyState(list,"Nicio rețetă găsită","Încearcă alt ingredient sau elimină filtrele.", "Resetează filtrele",()->{query="";exploreMeal="all";exploreFood="all";exploreCuisines.clear();onlyFavorites=false;render();});return;}
  note(list,visibleResults.size()+" rețete găsite");appendResults(list);
 }
 private void appendResults(LinearLayout list){
  if(batchingResults||list!=exploreResults||renderedResults>=visibleResults.size())return;
  View more=list.findViewWithTag("moreRecipes");if(more!=null)list.removeView(more);batchingResults=true;int epoch=resultEpoch;int end=Math.min(visibleResults.size(),renderedResults+15);
  LinearLayout skeleton=col();for(int i=0;i<Math.min(3,end-renderedResults);i++){LinearLayout line=row();line.setBackground(bg(WHITE,18,true));line.setPadding(dp(8),dp(8),dp(8),dp(8));line.addView(new Shimmer(),new LinearLayout.LayoutParams(dp(112),dp(84)));gapHorizontal(line,12);LinearLayout words=col();for(int j=0;j<3;j++){Shimmer sh=new Shimmer();words.addView(sh,new LinearLayout.LayoutParams(j==1?-1:dp(90),dp(12)));gap(words,8);}line.addView(words,new LinearLayout.LayoutParams(0,-2,1));skeleton.addView(line);gap(skeleton,8);}list.addView(skeleton);
  list.post(()->renderBatch(list,skeleton,epoch,end));
 }
 private void renderBatch(LinearLayout list,LinearLayout skeleton,int epoch,int end){
  if(epoch!=resultEpoch||list!=exploreResults||!list.isAttachedToWindow()||isDestroyed()||isFinishing())return;
  list.removeView(skeleton);int stop=Math.min(end,renderedResults+5);while(renderedResults<stop)recipeCard(list,visibleResults.get(renderedResults++));
  if(renderedResults<end){list.postOnAnimation(()->renderBatch(list,skeleton,epoch,end));return;}
  batchingResults=false;if(renderedResults<visibleResults.size()){TextView more=action("Încarcă mai multe rețete ↓",false,()->appendResults(list));more.setTag("moreRecipes");list.addView(more);}
 }

 void chooseCuisines(){
  String[] keys=cuisines.keySet().toArray(new String[0]);String[] names=new String[keys.length];boolean[] state=new boolean[keys.length];
  for(int i=0;i<keys.length;i++){names[i]=cuisineName(keys[i])+" • "+cuisines.get(keys[i]).optString("region");state[i]=exploreCuisines.contains(keys[i]);}
  new AlertDialog.Builder(this).setTitle("Alege bucătăriile").setMultiChoiceItems(names,state,(d,i,v)->state[i]=v).setNeutralButton("Toate",(d,w)->{exploreCuisines.clear();exploreLimit=30;render();}).setNegativeButton("Anulează",null).setPositiveButton("Aplică",(d,w)->{exploreCuisines.clear();for(int i=0;i<keys.length;i++)if(state[i])exploreCuisines.add(keys[i]);exploreLimit=30;render();}).show();
 }

 void recipeCard(LinearLayout parent,JSONObject r){
  LinearLayout box=card(parent), horizontal=row();box.setPadding(dp(8),dp(8),dp(8),dp(8));box.addView(horizontal);
  horizontal.addView(photo(r,112,84));
  LinearLayout desc=col();desc.setPadding(dp(12),0,dp(2),0);horizontal.addView(desc,new LinearLayout.LayoutParams(0,-2,1));
  desc.addView(text(cuisineName(r.optString("cuisine")).toUpperCase(Locale.ROOT),10,GREEN,true));gap(desc,5);TextView name=text(r.optString("title"),16,DARK,true);name.setLetterSpacing(-0.02f);desc.addView(name);gap(desc,7);desc.addView(text(r.optInt("minutes")+" min  ·  "+people+" porții",12,MUTED,false));double[] nutrients=nutritionFor(r);if(nutrients!=null){gap(desc,4);desc.addView(text(Math.round(nutrients[0])+" kcal / porție",12,GREEN,true));}
  String id=r.optString("id");TextView heart=text(favorites.contains(id)?"♥":"♡",22,GREEN,true);heart.setGravity(Gravity.CENTER);horizontal.addView(heart,new LinearLayout.LayoutParams(dp(36),dp(48)));heart.setContentDescription("Adaugă sau scoate din favorite");heart.setOnClickListener(v->{if(!favorites.add(id))favorites.remove(id);save();heart.setText(favorites.contains(id)?"♥":"♡");haptic(heart);pop(heart);if(tab==1&&onlyFavorites)render();});
  ripple(box,false);box.setOnClickListener(v->{haptic(box);detail(r);});
 }

 void detail(JSONObject r){storeViewPosition();activeRecipe=r;preparedIngredients.clear();detailTab=0;cooking=false;cookIndex=prefs.getInt(cookingKey()+"_step",0);detailPeople=Math.max(1,Math.min(12,prefs.getInt(cookingKey()+"_portions",people)));preparedIngredients.addAll(prefs.getStringSet(cookingKey()+"_ingredients",Collections.emptySet()));renderRecipe();enter(root,6);}
 void renderRecipe(){
  if(activeRecipe==null){render();return;}
  stopCookingTick();keepScreenAwake(cooking);JSONObject r=activeRecipe;
  root=col();root.setBackgroundColor(CREAM);applyInsets(root);setContentView(root);root.requestApplyInsets();
  LinearLayout header=row();header.setPadding(dp(16),dp(10),dp(16),dp(10));
  header.addView(action("‹",false,()->{if(cooking){persistCooking();cooking=false;renderRecipe();}else{restoreScroll=true;render();}}),new LinearLayout.LayoutParams(dp(46),dp(46)));
  TextView page=text(cooking?"Gătim împreună":"Rețetă",19,DARK,true);page.setGravity(Gravity.CENTER);header.addView(page,new LinearLayout.LayoutParams(0,-2,1));
  String id=r.optString("id");TextView heart=action(favorites.contains(id)?"♥":"♡",false,()->{if(!favorites.add(id))favorites.remove(id);save();renderRecipe();});header.addView(heart,new LinearLayout.LayoutParams(dp(46),dp(46)));root.addView(header);
  ScrollView sc=new ScrollView(this);sc.setFillViewport(true);LinearLayout l=col();l.setPadding(dp(16),dp(2),dp(16),dp(18));sc.addView(l);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  if(cooking)l.addView(photo(r,-1,170));else l.addView(fullPhoto(r));gap(l,8);photoCredit(l,r);gap(l,12);
  l.addView(text(cuisineName(r.optString("cuisine"))+"   •   "+mealName(r.optString("meal")),13,GREEN,true));gap(l,5);
  bigTitle(l,r.optString("title"));JSONArray toolsNeeded=equipmentData.optJSONArray(id);if(toolsNeeded!=null){ArrayList<String> equipmentLabels=new ArrayList<>();for(int k=0;k<toolsNeeded.length();k++){switch(toolsNeeded.optString(k)){case "airfryer":equipmentLabels.add("Air fryer");break;case "grill":equipmentLabels.add("Grătar");break;case "stove":equipmentLabels.add("Plită");break;case "oven":equipmentLabels.add("Cuptor");break;case "blender":equipmentLabels.add("Blender");break;case "microwave":equipmentLabels.add("Microunde");break;case "stove_or_grill":equipmentLabels.add("Plită sau grătar");break;}}if(!equipmentLabels.isEmpty())note(l,"Echipament: "+String.join(" · ",equipmentLabels));}JSONObject provenance=recipeSources.optJSONObject(id);if(provenance!=null){TextView source=text("Rețetă cu sursă documentată  ↗",12,GREEN,true);source.setPadding(0,dp(5),0,dp(5));source.setOnClickListener(v->openPhotoUrl(provenance.optString("url")));l.addView(source);}LinearLayout meta=row();for(String x:new String[]{r.optInt("minutes")+" min",detailPeople+" porții"}){TextView t=text(x,12,DARK,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(4),dp(9),dp(4),dp(9));t.setBackground(bg(SOFT,11,false));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,dp(5),0);meta.addView(t,p);}l.addView(meta);gap(l,17);
  if(cooking){
   ArrayList<String> steps=stepsOf(r);cookIndex=Math.max(0,Math.min(cookIndex,steps.size()-1));
   LinearLayout step=card(l);step.addView(text("PASUL "+(cookIndex+1)+" DIN "+steps.size(),13,GREEN,true));gap(step,8);ProgressBar cookingProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);cookingProgress.setMax(steps.size());cookingProgress.setProgress(cookIndex+1);cookingProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));step.addView(cookingProgress,new LinearLayout.LayoutParams(-1,dp(6)));gap(step,12);step.addView(text(steps.get(cookIndex),22,DARK,true));gap(step,15);note(step,"Respectă instrucțiunile de siguranță alimentară și verifică etichetele produselor.");
   persistCooking();cookingTimer(l);if(cookIndex>0)button(l,"← Pasul anterior",false,()->{cookIndex--;persistCooking();renderRecipe();});
   bottomRecipeButton(cookIndex+1<steps.size()?"Următorul pas  →":"Gata, am terminat!",()->{if(cookIndex+1<steps.size()){cookIndex++;persistCooking();renderRecipe();}else{cooking=false;cookIndex=0;preparedIngredients.clear();prefs.edit().remove(cookingKey()+"_deadline").remove(cookingKey()+"_completedAt").putBoolean(cookingKey()+"_started",false).apply();CulinaryReminders.scheduleTimer(this,activeRecipe.optString("id"),0);persistCooking();detailTab=1;renderRecipe();notifyUser("Ai terminat rețeta");confirmConsumption(r,detailPeople);}});
   return;
  }
  LinearLayout tabsRow=row();String[] labels={"Ingrediente","Pași","Nutriție"};
  for(int n=0;n<labels.length;n++){final int ix=n;LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,dp(4),0);tabsRow.addView(action(labels[n],detailTab==n,()->{detailTab=ix;renderRecipe();}),p);}l.addView(tabsRow);gap(l,17);
  if(detailTab==0){
   title(l,"Ingrediente");LinearLayout serv=row();serv.addView(text("Cantități pentru "+detailPeople+" persoane",14,MUTED,false),new LinearLayout.LayoutParams(0,-2,1));serv.addView(action("−",false,()->{detailPeople=Math.max(1,detailPeople-1);preparedIngredients.clear();persistCooking();renderRecipe();}),new LinearLayout.LayoutParams(dp(42),-2));gapHorizontal(serv,5);serv.addView(action("+",false,()->{detailPeople=Math.min(12,detailPeople+1);preparedIngredients.clear();persistCooking();renderRecipe();}),new LinearLayout.LayoutParams(dp(42),-2));l.addView(serv);gap(l,10);
   LinearLayout list=card(l);JSONArray arr=r.optJSONArray("ingredients");if(arr!=null)for(int i=0;i<arr.length();i++){JSONObject link=arr.optJSONObject(i),x=ingredients.get(link.optString("id"));if(x==null)continue;double q=link.optDouble("quantity")*detailPeople/Math.max(1,r.optInt("servings",2));LinearLayout rowItem=row();rowItem.setPadding(0,dp(10),0,dp(10));String ingredientId=link.optString("id");CheckBox marker=new CheckBox(this);marker.setContentDescription("Ingredient pregătit: "+x.optString("name"));marker.setChecked(preparedIngredients.contains(ingredientId));rowItem.addView(marker,new LinearLayout.LayoutParams(dp(42),-2));TextView ingredientName=text(x.optString("name"),15,DARK,true);if(marker.isChecked())ingredientName.setPaintFlags(ingredientName.getPaintFlags()|android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);marker.setOnCheckedChangeListener((btn,checkedNow)->{if(checkedNow)preparedIngredients.add(ingredientId);else preparedIngredients.remove(ingredientId);persistCooking();ingredientName.setPaintFlags(checkedNow?ingredientName.getPaintFlags()|android.graphics.Paint.STRIKE_THRU_TEXT_FLAG:ingredientName.getPaintFlags()&~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);});rowItem.addView(ingredientName,new LinearLayout.LayoutParams(0,-2,1));rowItem.addView(text(quantity(q)+" "+x.optString("unit"),15,GREEN,true));list.addView(rowItem);if(i+1<arr.length())line(list);}
   LinkedHashSet<String> allergensFound=new LinkedHashSet<>();if(arr!=null)for(int z=0;z<arr.length();z++){JSONObject item=arr.optJSONObject(z);JSONObject ing=item==null?null:ingredients.get(item.optString("id"));if(ing!=null&&!ing.optString("allergens").isEmpty())allergensFound.add(ing.optString("allergens"));}if(!allergensFound.isEmpty()){gap(l,4);l.addView(text("Alergeni declarați: "+String.join(", ",allergensFound),13,DARK,true));gap(l,5);}note(l,"Gramaje orientative; adaptările nu sunt testate practic de Culinary. Verifică alergenii de pe etichete. Pentru ouă fracționate, bate oul și măsoară partea necesară.");
  }else if(detailTab==1){
   title(l,"Mod de preparare");if(!detailedRecipes.has(r.optString("id")))note(l,"Instrucțiuni scurte, încă în revizuire.");int i=1;for(String step:stepsOf(r)){LinearLayout c=card(l);c.addView(text("PASUL "+(i++),12,GREEN,true));gap(c,7);c.addView(text(step,16,DARK,false));}
  }else{
   renderNutrition(l,r);}
  bottomRecipeButton(prefs.getBoolean(cookingKey()+"_started",false)?"▶  Continuă să gătești":"▶  Începe să gătești",()->{cooking=true;persistCooking();renderRecipe();});
 }


 NutritionPlanner.Day dayNutrition(String[] slots,int day){
  NutritionPlanner.Day out=new NutritionPlanner.Day(mealsPerDay);for(int k=day*mealsPerDay;k<Math.min(slots.length,day*mealsPerDay+mealsPerDay);k++){JSONObject r=recipes.get(slots[k]);out.add(r==null?null:nutritionFor(r),r!=null);}return out;
 }
 class NutritionRing extends View {
  final double kcal;final int target;NutritionRing(double k,int t){super(MainActivity.this);kcal=k;target=t;setContentDescription(Math.round(k)+" kilocalorii per persoană"+(t>0?", reper "+t:""));}
  @Override protected void onDraw(android.graphics.Canvas c){super.onDraw(c);float size=Math.min(getWidth(),getHeight()),cx=getWidth()/2f,cy=getHeight()/2f,rad=size*.40f;
   android.graphics.Paint p=new android.graphics.Paint(3);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(7));p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setColor(LINE);c.drawCircle(cx,cy,rad,p);
   if(target>0){p.setColor(GREEN);c.drawArc(cx-rad,cy-rad,cx+rad,cy+rad,-90,(float)(360*Math.min(1,kcal/target)),false,p);}
   p.setStyle(android.graphics.Paint.Style.FILL);p.setColor(GREEN);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextAlign(android.graphics.Paint.Align.CENTER);p.setTextSize(dp(23));c.drawText(""+Math.round(kcal),cx,cy-dp(1),p);
   p.setColor(MUTED);p.setTextSize(dp(10));c.drawText(target>0?"/ "+target+" kcal":"kcal / zi",cx,cy+dp(15),p);
  }
 }
 void dailyNutritionCard(LinearLayout l,int day){
  NutritionPlanner.Day d=dayNutrition(planSlots,day);LinearLayout card=card(l);LinearLayout header=row();header.addView(text("Nutriție zilnică",17,DARK,true),new LinearLayout.LayoutParams(0,-2,1));header.addView(text(d.complete+"/"+mealsPerDay+" mese",12,MUTED,true));card.addView(header);gap(card,8);
  if(!d.isComplete()){
   card.addView(text("Date incomplete",23,GREEN,true));gap(card,4);note(card,d.complete==0?"Nicio masă cu date complete.":"Sunt disponibile valorile pentru "+d.complete+" mese. Nu afișăm totalul zilei.");
  }else{
   LinearLayout rr=row();rr.addView(new NutritionRing(d.known[0],adultProfile?targetKcal:0),new LinearLayout.LayoutParams(dp(116),dp(116)));gapHorizontal(rr,10);LinearLayout macros=col();
   String[] names={"Proteine","Carbohidrați","Grăsimi"};for(int k=0;k<3;k++){LinearLayout mr=row();mr.addView(text(names[k],12,MUTED,false),new LinearLayout.LayoutParams(0,-2,1));int target=k==0&&adultProfile?targetProtein:0;mr.addView(text(quantity(d.known[k+1])+" g"+(target>0?" / "+target:""),13,DARK,true));macros.addView(mr);gap(macros,5);if(target>0){ProgressBar pb=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);pb.setMax(target);pb.setProgress((int)Math.min(target,d.known[k+1]));pb.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));macros.addView(pb,new LinearLayout.LayoutParams(-1,dp(6)));gap(macros,4);}}rr.addView(macros,new LinearLayout.LayoutParams(0,-2,1));card.addView(rr);note(card,"Estimare USDA / persoană. Nu include alte alimente consumate.");
  }
  TextView info=text("Detalii nutriționale  ›",13,GREEN,true);info.setPadding(0,dp(6),0,dp(6));info.setOnClickListener(v->dailyDetails(day));card.addView(info);
 }
 void dailyDetails(int day){
  NutritionPlanner.Day d=dayNutrition(planSlots,day);ScrollView sc=new ScrollView(this);LinearLayout list=col();list.setPadding(dp(18),dp(10),dp(18),dp(10));sc.addView(list);
  for(int m=0;m<mealsPerDay;m++){JSONObject r=recipes.get(planSlots[day*mealsPerDay+m]);LinearLayout c=card(list);c.addView(text(mealLabels[m],13,GREEN,true));gap(c,4);if(r==null){note(c,"Masă neplanificată");continue;}c.addView(text(r.optString("title"),16,DARK,true));double[] n=nutritionFor(r);gap(c,4);note(c,n==null?"Date nutriționale incomplete":Math.round(n[0])+" kcal · "+quantity(n[1])+" g proteine · "+quantity(n[2])+" g carbohidrați · "+quantity(n[3])+" g grăsimi");}
  note(list,"Valorile sunt pentru o porție. "+(d.isComplete()?"Totalul zilei este o estimare.":"Totalul zilei nu poate fi calculat.")+" Țintele personale sunt orientative, nu recomandări medicale și nu sunt aplicate separat fiecărui membru al familiei.");
  new AlertDialog.Builder(this).setTitle("Ziua "+(day+1)+" · nutriție").setView(sc).setPositiveButton("Închide",null).show();
 }
 double dayObjective(String[] slots,int day){
  NutritionPlanner.Day d=dayNutrition(slots,day);double loss=NutritionPlanner.loss(d,adultProfile?targetKcal:0,adultProfile?targetProtein:0);int start=day*mealsPerDay;
  HashSet<String> families=new HashSet<>();Map<String,Integer> counts=new HashMap<>();for(String id:slots)if(id!=null)counts.put(id,counts.getOrDefault(id,0)+1);
  JSONObject first=recipes.get(slots[start]);String cuisine=first==null?"":first.optString("cuisine");
  for(int k=start;k<start+mealsPerDay;k++){JSONObject r=recipes.get(slots[k]);if(r==null)continue;String id=r.optString("id"),family=mainFamily(r);if(!family.equals("other")&&!families.add(family))loss+=14;if(!cuisineAllowed(r))loss+=65;
   if(!cuisine.isEmpty()&&!cuisine.equals("global")&&!r.optString("cuisine").equals(cuisine)&&!r.optString("cuisine").equals("global"))loss+=8;
   if(repeatMode==0)loss+=Math.max(0,counts.getOrDefault(id,1)-1)*12;else loss+=Math.max(0,counts.getOrDefault(id,1)-2)*8;
   loss-=Math.min(25,Math.max(-25,preferenceScore(r)))*.25;JSONArray a=r.optJSONArray("ingredients");if(a!=null)for(int j=0;j<a.length();j++){JSONObject li=a.optJSONObject(j);if(li!=null&&preferredIngredients.contains(li.optString("id")))loss-=2;}
   if(detailedRecipes.has(id))loss-=4;
   if(mealKeys[k%mealsPerDay].equals("gustare")&&r.optString("meal").equals("desert")&&first!=null&&sweetBreakfast(first))loss+=20;
   if((mealKeys[k%mealsPerDay].equals("pranz")||mealKeys[k%mealsPerDay].equals("cina"))&&family.equals("beans")&&r.optString("cuisine").equals("ro")&&first!=null&&normalize(first.optString("title")).contains("pancake"))loss+=100;
  }return loss;
 }
 boolean budgetAllowsSlots(){if(!demo)return true;ArrayList<String> ids=new ArrayList<>();for(String id:planSlots)if(id!=null)ids.add(id);return cost(aggregate(ids))<=budget*100L;}
 ArrayList<ArrayList<JSONObject>> eligibleMeals(){
  ArrayList<ArrayList<JSONObject>> byMeal=new ArrayList<>();
  for(String m:mealKeys){ArrayList<JSONObject> eligible=new ArrayList<>();for(JSONObject r:recipes.values())if(mealFits(r,m)&&dietAllowed(r)&&equipmentAllowed(r)&&(cookLimit==0||r.optInt("minutes")<=cookLimit))eligible.add(r);byMeal.add(eligible);}
  return byMeal;
 }
 void optimizeNutrition(ArrayList<ArrayList<JSONObject>> byMeal){
  if(nutritionData.length()==0)return;
  for(int pass=0;pass<2;pass++)for(int day=0;day<days;day++)for(int m=0;m<mealsPerDay;m++){int slot=day*mealsPerDay+m;String old=planSlots[slot],best=old;double bestLoss=dayObjective(planSlots,day);boolean hasPreferred=false;for(JSONObject r:byMeal.get(m))if(cuisineAllowed(r)){hasPreferred=true;break;}
   for(JSONObject r:byMeal.get(m)){if(hasPreferred&&!cuisineAllowed(r))continue;String id=r.optString("id");if(id.equals(old))continue;planSlots[slot]=id;double loss=dayObjective(planSlots,day);if(loss<bestLoss-.001&&budgetAllowsSlots()){bestLoss=loss;best=id;}}
   planSlots[slot]=best;
  }plan.clear();for(String id:planSlots)if(id!=null)plan.add(id);
 }
 double[] nutritionFor(JSONObject r){String id=r.optString("id");if(!nutritionCache.containsKey(id))nutritionCache.put(id,computeNutrition(r));return nutritionCache.get(id);}
 double[] computeNutrition(JSONObject r){
  JSONArray a=r.optJSONArray("ingredients");if(a==null||a.length()==0)return null;double[] total=new double[4];String[] keys={"kcal","protein","carbs","fat"};
  for(int j=0;j<a.length();j++){JSONObject li=a.optJSONObject(j);if(li==null)return null;JSONObject n=nutritionData.optJSONObject(li.optString("id"));if(n==null)return null;double qty=li.optDouble("quantity")*n.optDouble("grams_per_unit")/Math.max(1,r.optInt("servings",2))/100.0;
   if(!Double.isFinite(qty)||qty<0)return null;for(int k=0;k<keys.length;k++){double value=n.optDouble(keys[k]);if(!Double.isFinite(value)||value<0)return null;total[k]+=qty*value;}}
  return total;
 }
 void renderNutrition(LinearLayout l,JSONObject r){
  title(l,"Valori nutriționale");double[] t=nutritionFor(r);LinearLayout c=card(l);
  if(t==null){c.addView(text("Date incomplete",18,DARK,true));gap(c,6);note(c,"Nu afișăm totaluri când lipsesc valori pentru un ingredient.");}
  else {c.addView(text(Math.round(t[0])+" kcal / porție",24,GREEN,true));gap(c,8);c.addView(text(quantity(t[1])+" g proteine · "+quantity(t[2])+" g carbohidrați · "+quantity(t[3])+" g grăsimi",14,DARK,true));gap(c,6);note(c,"Estimare calculată din ingrediente generice USDA, nu analiză de laborator a preparatului.");}
  Double sodium=nutrientPerServing(r,"sodium_mg"),fiber=nutrientPerServing(r,"fiber");note(c,"Sodiu: "+(sodium==null?"indisponibil":quantity(sodium)+" mg")+" · Fibre: "+(fiber==null?"indisponibil":quantity(fiber)+" g")+" / porție");JSONObject src=recipeSources.optJSONObject(r.optString("id"));if(src!=null){LinearLayout ref=card(l);ref.addView(text(src.optJSONObject("reference_nutrition")==null?"Proveniența rețetei":"Valori publicate pentru rețeta originală",15,DARK,true));note(ref,src.optString("note"));JSONObject n=src.optJSONObject("reference_nutrition");if(n!=null){note(ref,"Sodiu: "+n.optString("sodium_mg","—")+" mg · Energie: "+n.optString("kcal","—")+" kcal / porție originală");}TextView link=text("Sursa rețetei ↗",13,GREEN,true);ref.addView(link);link.setOnClickListener(v->openPhotoUrl(src.optString("url")));}title(l,"Cum am calculat");JSONArray a=r.optJSONArray("ingredients");if(a!=null)for(int j=0;j<a.length();j++){JSONObject li=a.optJSONObject(j);if(li==null)continue;String id=li.optString("id");JSONObject i=ingredients.get(id),n=nutritionData.optJSONObject(id);if(i==null)continue;LinearLayout line=card(l);line.addView(text(i.optString("name"),16,DARK,true));gap(line,4);
   if(n==null){note(line,"Fără date USDA asociate.");continue;}double grams=li.optDouble("quantity")*n.optDouble("grams_per_unit")/Math.max(1,r.optInt("servings",2));note(line,quantity(grams)+" g / porție · "+quantity(grams*n.optDouble("kcal")/100)+" kcal");TextView link=text("USDA FDC #"+n.optString("fdc_id")+" ↗",12,GREEN,true);line.addView(link);link.setOnClickListener(v->{try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("https://fdc.nal.usda.gov/food-details/"+n.optString("fdc_id")+"/nutrients")));}catch(Exception ignored){}});
   note(line,n.optString("description"));}
  note(l,"Sursă: USDA FoodData Central, SR Legacy 2018. Cantitățile și conversiile ml/bucăți sunt estimări.");
 }
 void gapHorizontal(LinearLayout r,int n){r.addView(new View(this),new LinearLayout.LayoutParams(dp(n),1));}

 ArrayList<String> stepsOf(JSONObject r){
  ArrayList<String> steps=new ArrayList<>();JSONObject d=detailedRecipes.optJSONObject(r.optString("id"));JSONArray list=d==null?null:d.optJSONArray("steps");
  if(list!=null){Map<String,String> quantities=new HashMap<>();JSONArray a=r.optJSONArray("ingredients");if(a!=null)for(int i=0;i<a.length();i++){JSONObject li=a.optJSONObject(i);JSONObject ing=li==null?null:ingredients.get(li.optString("id"));if(ing==null)continue;double q=li.optDouble("quantity")*detailPeople/Math.max(1,r.optInt("servings",2));quantities.put(li.optString("id"),quantity(q)+" "+ing.optString("unit")+" "+ing.optString("name"));}
   for(int n=0;n<list.length();n++){String step=list.optString(n);java.util.regex.Matcher m=java.util.regex.Pattern.compile("\\{(i\\d+)\\}").matcher(step);StringBuffer out=new StringBuffer();while(m.find()){String q=quantities.get(m.group(1));m.appendReplacement(out,java.util.regex.Matcher.quoteReplacement(q==null?"[cantitate indisponibilă]":q));}m.appendTail(out);steps.add(out.toString());}
  }else for(String st:r.optString("steps").split("(?<=\\.)\\s+")){if(!st.trim().isEmpty())steps.add(st.trim());}
  if(steps.isEmpty())steps.add("Instrucțiunile sunt în pregătire.");return steps;
 }
 void bottomRecipeButton(String label,Runnable cb){LinearLayout footer=col();footer.setPadding(dp(16),dp(10),dp(16),dp(13));footer.setBackgroundColor(WHITE);line(root);footer.addView(action(label,true,cb),new LinearLayout.LayoutParams(-1,-2));root.addView(footer);}
 String quantity(double n){java.text.DecimalFormat fmt=new java.text.DecimalFormat("0.###",java.text.DecimalFormatSymbols.getInstance(Locale.forLanguageTag("ro-RO")));return fmt.format(n);}
 String money(long bani){return String.format(Locale.forLanguageTag("ro-RO"),"%.2f lei",bani/100.0);}
 void chooseStore(){String[] a=stores.toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Alege supermarketul").setSingleChoiceItems(a,store,(d,w)->{store=w;demo=false;save();d.dismiss();regenerate();}).setNegativeButton("Anulează",null).show();}
 void chooseNumber(String heading,int current,int max,java.util.function.IntConsumer done){NumberPicker p=new NumberPicker(this);p.setMinValue(1);p.setMaxValue(max);p.setValue(current);new AlertDialog.Builder(this).setTitle(heading).setView(p).setPositiveButton("Aplică",(d,w)->{done.accept(p.getValue());save();regenerate();}).setNegativeButton("Anulează",null).show();}
 void chooseBudget(){EditText v=new EditText(this);v.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);v.setText(String.valueOf(budget));new AlertDialog.Builder(this).setTitle("Buget total în lei").setView(v).setPositiveButton("Aplică",(d,w)->{try{budget=Math.max(1,Math.min(100000,Integer.parseInt(v.getText().toString())));save();regenerate();}catch(NumberFormatException e){Toast.makeText(this,"Buget invalid",Toast.LENGTH_SHORT).show();}}).setNegativeButton("Anulează",null).show();}

 void menu(){
  bigTitle(body,"Planul tău de mese");subtitle(body,stores.get(store)+" · "+people+" persoane · "+days+" zile");
  LinearLayout c=card(body);c.addView(text("Bugetul tău: "+budget+" lei",20,GREEN,true));gap(c,8);BasketSummary totals=basket(shoppingNeed());
  note(c,basketStatus(totals));button(c,"Generează alt meniu",true,()->{revision++;regenerate();});button(c,"Setări meniuri",false,()->goProfile(3));
  LinearLayout tools=row();tools.addView(action("Calendar",false,this::calendarOverview),new LinearLayout.LayoutParams(0,-2,1));gapHorizontal(tools,8);tools.addView(action("Istoric",false,this::showHistory),new LinearLayout.LayoutParams(0,-2,1));body.addView(tools);gap(body,12);showDay(body);button(body,"Vezi lista de cumpărături",true,()->switchTab(3));
 }
 String mainFamily(JSONObject r){String id=r.optString("id");return familyCache.computeIfAbsent(id,k->computeFamily(r));}
 String computeFamily(JSONObject r){
  JSONArray a=r.optJSONArray("ingredients");double max=0;String family="other";if(a==null)return family;
  for(int j=0;j<a.length();j++){JSONObject li=a.optJSONObject(j);JSONObject in=li==null?null:ingredients.get(li.optString("id"));if(in==null)continue;String cat=in.optString("category"),n=normalize(in.optString("name"));double q=li.optDouble("quantity");String f="";
   if(cat.equals("carne"))f=n.contains("pui")||n.contains("curcan")?"poultry":"meat";else if(cat.equals("peste"))f="fish";else if(cat.equals("leguminoase"))f="beans";else if(cat.equals("cereale"))f=n.contains("orez")?"rice":n.contains("paste")||n.contains("spaghete")?"pasta":"grain";else if(cat.equals("oua")){f="eggs";q*=50;}else if(cat.equals("lactate")&&q>=150)f="dairy";
   if(!f.isEmpty()&&q>max){max=q;family=f;}
  }return family;
 }
 boolean sweetBreakfast(JSONObject r){String n=normalize(r.optString("title"));return n.contains("pancake")||n.contains("clatite")||n.contains("terci")||n.contains("iaurt")||n.contains("gris")||n.contains("sirop");}
 int dayFit(JSONObject r,int slot,String dayCuisine,Set<String> dayFamilies){
  int value=preferenceScore(r);JSONArray links=r.optJSONArray("ingredients");if(links!=null)for(int i=0;i<links.length();i++){JSONObject li=links.optJSONObject(i);if(li!=null&&preferredIngredients.contains(li.optString("id")))value+=6;}String cuisine=r.optString("cuisine"),family=mainFamily(r);if(cuisine.equals(dayCuisine))value+=22;else if(cuisine.equals("global"))value+=5;
  if(dayFamilies.contains(family)&&!family.equals("other"))value-=14;
  if(mealKeys[slot%mealsPerDay].equals("gustare")){JSONObject breakfast=recipes.get(planSlots[slot-1]);if(breakfast!=null&&sweetBreakfast(breakfast)&&r.optString("meal").equals("desert"))value-=20;}
  if((mealKeys[slot%mealsPerDay].equals("pranz")||mealKeys[slot%mealsPerDay].equals("cina"))){JSONObject breakfast=recipes.get(planSlots[slot-slot%mealsPerDay]);if(breakfast!=null&&normalize(breakfast.optString("title")).contains("pancake")&&family.equals("beans")&&cuisine.equals("ro"))value-=100;}
  return value;
 }
 void generate(){
  cookedSlots.clear();prefs.edit().remove(COOKED_KEY).apply();scoreCache.clear();
  ArrayList<ArrayList<JSONObject>> eligible=eligibleMeals();reportStage(false,1);
  plan.clear();checked.clear();planSlots=new String[days*mealKeys.length];Map<String,Integer> uses=new HashMap<>();ArrayList<String> cuisineRotation=new ArrayList<>(selected);if(cuisineRotation.isEmpty())cuisineRotation.addAll(Arrays.asList("ro","it","mx","us","gr","cn","jp"));String dayCuisine="";Set<String> dayFamilies=new HashSet<>();
  for(int k=0;k<planSlots.length;k++){
   final int slot=k;if(k%mealsPerDay==0){dayFamilies.clear();dayCuisine=cuisineRotation.isEmpty()?"":cuisineRotation.get(Math.floorMod(k/mealsPerDay+revision,cuisineRotation.size()));}
   final String dc=dayCuisine;ArrayList<String> cand=new ArrayList<>();for(JSONObject r:eligible.get(k%mealKeys.length))cand.add(r.optString("id"));
   if(cand.isEmpty())continue;Collections.rotate(cand,-Math.floorMod(revision+k/mealKeys.length,cand.size()));
   Map<String,Integer> rank=new HashMap<>();for(String id:cand){
    int used=uses.getOrDefault(id,0);JSONObject r=recipes.get(id);int score=dayFit(r,slot,dc,dayFamilies)+(detailedRecipes.has(id)?15:0)+(photoCredits.has(id)?3:0);
    score-=repeatMode==0?used*35:(used==1?-8:used*18);rank.put(id,score);
   }
   cand.sort(Comparator.comparing((String id)->!cuisineAllowed(recipes.get(id))).thenComparing(Comparator.comparingInt((String id)->rank.get(id)).reversed()));
   for(String id:cand){ArrayList<String> proposed=new ArrayList<>(plan);proposed.add(id);if(!demo||cost(aggregate(proposed))<=budget*100L){plan.add(id);uses.put(id,uses.getOrDefault(id,0)+1);planSlots[k]=id;dayFamilies.add(mainFamily(recipes.get(id)));break;}}
  }
  optimizeNutrition(eligible);
 }
 LinkedHashMap<String,Double> aggregate(List<String> ids){if(ids==plan&&cachedBasket!=null&&cachedBasketPeople==people&&plan.equals(cachedBasketPlan))return new LinkedHashMap<>(cachedBasket);return computeAggregate(ids);}
 LinkedHashMap<String,Double> computeAggregate(List<String> ids){LinkedHashMap<String,Double> q=new LinkedHashMap<>();for(String id:ids){JSONObject r=recipes.get(id);if(r==null)continue;JSONArray a=r.optJSONArray("ingredients");if(a==null)continue;for(int i=0;i<a.length();i++){JSONObject li=a.optJSONObject(i);String x=li.optString("id");if(x.equals("i150"))continue;q.put(x,q.getOrDefault(x,0.0)+li.optDouble("quantity")*people/Math.max(1,r.optInt("servings",2)));}}return q;}
 int pack(JSONObject i){String unit=i.optString("unit"),category=i.optString("category");if(unit.equals("buc"))return 10;if(category.equals("condimente"))return 30;if(unit.equals("ml"))return 1000;if(category.equals("carne")||category.equals("peste"))return 500;return 500;}
 int price(JSONObject i){String c=i.optString("category");if(c.equals("carne")||c.equals("peste"))return 1400;if(c.equals("condimente"))return 350;if(i.optString("unit").equals("buc"))return 1100;if(c.equals("lactate"))return 750;return 550;}
 long cost(Map<String,Double> q){long total=0;for(Map.Entry<String,Double> e:q.entrySet()){JSONObject i=ingredients.get(e.getKey());if(i!=null)total+=(long)Math.ceil(e.getValue()/pack(i))*price(i);}return total;}

 String aisle(JSONObject i){switch(i.optString("category")){case "legume":case "fructe":return "Fructe și legume";case "carne":case "peste":return "Carne și pește";case "lactate":case "oua":return "Lactate și ouă";case "cereale":return "Panificație și cereale";case "leguminoase":case "conserve":return "Conserve și leguminoase";case "condimente":return "Condimente și ingrediente";case "lichide":return i.optString("name").equals("lapte")?"Lactate și ouă":"Uleiuri și alte lichide";default:return "Altele";}}

 String priceKey(String id){return priceKeyAt(store,id);}
 String priceKeyAt(int idx,String id){return stores.get(idx)+"|"+id;}
 String todayDate(){return new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(new java.util.Date());}
 boolean validPrice(JSONObject p){
  if(p==null)return false;JSONObject i=ingredients.get(p.optString("ingredient_id"));if(i==null||!stores.contains(p.optString("chain"))||!i.optString("unit").equals(p.optString("unit")))return false;
  double pack=p.optDouble("pack_quantity");long cents=p.optLong("price_bani");String date=p.optString("observed_at");if(!Double.isFinite(pack)||pack<.01||pack>1000000||cents<=0||cents>100000000||p.optString("product_name").trim().isEmpty()||!date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")||date.compareTo(todayDate())>0)return false;
  try{java.text.SimpleDateFormat df=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT);df.setLenient(false);df.parse(date);}catch(Exception e){return false;}
  return p.optString("kind").equals("manual")||p.optString("source_url").startsWith("https://");
 }
 boolean recent(JSONObject p){try{java.text.SimpleDateFormat df=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT);df.setLenient(false);long age=df.parse(todayDate()).getTime()-df.parse(p.optString("observed_at")).getTime();return age>=0&&age<=30L*86400000L;}catch(Exception e){return false;}}
 void addPriceRecords(JSONArray rows,ArrayList<JSONObject> out){if(rows==null)return;for(int n=0;n<rows.length();n++){JSONObject p=rows.optJSONObject(n);if(validPrice(p)&&!p.optString("kind").equals("manual"))out.add(p);}}
 void loadPrices(){priceRecords.clear();try{addPriceRecords(new JSONObject(readAsset("price_observations.json")).optJSONArray("records"),priceRecords);}catch(Exception ignored){}try{addPriceRecords(new JSONArray(prefs.getString("importedPrices","[]")),priceRecords);}catch(Exception ignored){}try{manualPrices=new JSONObject(prefs.getString("manualPrices","{}"));}catch(Exception ignored){manualPrices=new JSONObject();}}
 class Quote {
  JSONObject record;BasketMath.Line amount;boolean stale;
  Quote(JSONObject p,double qty){record=p;amount=BasketMath.calculate(qty,p.optDouble("pack_quantity"),p.optLong("price_bani"));stale=!recent(p);}
 }
 Quote quote(String id,double qty){return quoteAt(store,id,qty);}
 Quote quoteAt(int idx,String id,double qty){
  String chain=stores.get(idx);Quote best=null;JSONObject own=manualPrices.optJSONObject(priceKeyAt(idx,id));
  if(validPrice(own)&&chain.equals(own.optString("chain"))&&id.equals(own.optString("ingredient_id")))try{best=new Quote(own,qty);if(!best.stale)return best;}catch(Exception ignored){}
  for(JSONObject p:priceRecords){if(!chain.equals(p.optString("chain"))||!p.optString("ingredient_id").equals(id))continue;
   try{Quote candidate=new Quote(p,qty);if(best==null||StoreComparison.better(candidate.stale,p.optString("observed_at"),candidate.amount.checkoutBani,best.stale,best.record.optString("observed_at"),best.amount.checkoutBani))best=candidate;}catch(Exception ignored){}
  }return best;
 }
 class BasketSummary {long checkout=0,used=0;int known=0,total=0;boolean complete(){return known==total;}}
 BasketSummary basket(Map<String,Double> q){BasketSummary b=new BasketSummary();for(Map.Entry<String,Double> e:q.entrySet()){if(e.getValue()<=0)continue;b.total++;Quote z=quote(e.getKey(),e.getValue());if(z!=null&&!z.stale){b.known++;b.checkout+=z.amount.checkoutBani;b.used+=z.amount.usedBani;}}return b;}
 String basketStatus(BasketSummary b){if(b.total==0)return "Nu mai sunt produse de cumpărat.";if(!b.complete())return "Prețuri disponibile: "+b.known+"/"+b.total+" · buget neverificat.";long remaining=budget*100L-b.checkout;return remaining>=0?"Coș estimat: "+money(b.checkout)+" · rămân "+money(remaining):"Coș estimat: "+money(b.checkout)+" · depășire "+money(-remaining);}
 void priceEditor(String id,double needed){priceEditorAt(store,id,needed);}
 void priceEditorAt(int idx,String id,double needed){
  JSONObject ing=ingredients.get(id);if(ing==null)return;Quote existing=quoteAt(idx,id,needed);JSONObject p=existing==null?null:existing.record;
  LinearLayout wrap=col();wrap.setPadding(dp(18),dp(8),dp(18),dp(8));note(wrap,stores.get(idx)+" · "+ing.optString("name")+" · unitate "+ing.optString("unit"));
  EditText name=new EditText(this);name.setSingleLine(true);name.setHint("Denumirea produsului");name.setText(p==null?ing.optString("name"):p.optString("product_name"));wrap.addView(name);
  EditText size=new EditText(this);size.setHint("Cantitate ambalaj ("+ing.optString("unit")+")");size.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);if(p!=null)size.setText(quantity(p.optDouble("pack_quantity")));wrap.addView(size);
  EditText priceInput=new EditText(this);priceInput.setHint("Preț ambalaj în lei");priceInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);if(p!=null)priceInput.setText(String.format(Locale.ROOT,"%.2f",p.optLong("price_bani")/100.0));wrap.addView(priceInput);note(wrap,"Notează prețul observat azi. Date locale, introduse de tine.");
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Prețul produsului").setView(wrap).setNegativeButton("Anulează",null).setNeutralButton("Șterge manual",(d,w)->{manualPrices.remove(priceKeyAt(idx,id));prefs.edit().putString("manualPrices",manualPrices.toString()).apply();render();}).setPositiveButton("Salvează",null).create();
  dialog.setOnShowListener(x->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{
   double sz=Double.parseDouble(size.getText().toString().replace(',','.'));long bani=new java.math.BigDecimal(priceInput.getText().toString().replace(',','.')).movePointRight(2).longValueExact();
   JSONObject record=new JSONObject();record.put("ingredient_id",id).put("chain",stores.get(idx)).put("product_name",name.getText().toString().trim()).put("pack_quantity",sz).put("unit",ing.optString("unit")).put("price_bani",bani).put("observed_at",todayDate()).put("kind","manual");if(!validPrice(record))throw new IllegalArgumentException();manualPrices.put(priceKeyAt(idx,id),record);prefs.edit().putString("manualPrices",manualPrices.toString()).apply();dialog.dismiss();render();
  }catch(Exception e){priceInput.setError("Verifică numele, cantitatea și prețul (maximum 2 zecimale).");}}));dialog.show();
 }
 void sourceDetails(String id,double qty){
  Quote z=quote(id,qty);if(z==null){priceEditor(id,qty);return;}JSONObject p=z.record;String description=p.optString("product_name")+"\n"+quantity(p.optDouble("pack_quantity"))+" "+p.optString("unit")+" · "+money(p.optLong("price_bani"))+" / ambalaj\n\nNecesar: "+quantity(qty)+" "+p.optString("unit")+"\nDe cumpărat: "+z.amount.packs+" ambalaje · "+money(z.amount.checkoutBani)+"\nConsumat: "+money(z.amount.usedBani)+"\nRămas: "+quantity(z.amount.remainder)+" "+p.optString("unit")+"\n\nData: "+p.optString("observed_at")+(z.stale?" · PREȚ VECHI":"")+"\n"+(p.optString("kind").equals("manual")?"Introdus manual": "Referință datată; magazinul și stocul nu sunt confirmate.");
  AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle("Detalii produs").setMessage(description).setPositiveButton("Editează",(d,w)->priceEditor(id,qty)).setNegativeButton("Închide",null);
  if(p.optString("source_url").startsWith("https://"))builder.setNeutralButton("Sursa",(d,w)->{try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(p.optString("source_url"))));}catch(Exception ignored){}});builder.show();
 }
 void importPriceFile(){
  new AlertDialog.Builder(this).setTitle("Import catalog prețuri").setMessage("Alege un JSON exportat cu import_prices.py, numai dacă ai dreptul de utilizare. Importul înlocuiește catalogul importat anterior, nu prețurile introduse manual.").setNegativeButton("Anulează",null).setPositiveButton("Alege fișier",(d,w)->{android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);intent.setType("application/json");intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);try{startActivityForResult(intent,801);}catch(Exception e){Toast.makeText(this,"Nu există selector de fișiere",Toast.LENGTH_SHORT).show();}}).show();
 }
 @Override protected void onActivityResult(int request,int result,android.content.Intent data){super.onActivityResult(request,result,data);if(request==EXPORT_FINANCE){String csv=pendingFinanceCsv;pendingFinanceCsv=null;if(result==RESULT_OK&&data!=null&&data.getData()!=null&&csv!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){if(out==null)throw new IOException();out.write(csv.getBytes(StandardCharsets.UTF_8));notifyUser("Raportul CSV a fost salvat");}catch(Exception e){notifyUser("Raportul nu a putut fi salvat");}}return;}com.google.zxing.integration.android.IntentResult scanned=com.google.zxing.integration.android.IntentIntegrator.parseActivityResult(request,result,data);if(scanned!=null){if(scanned.getContents()!=null){pendingScanCode=scanned.getContents();if(!busy&&setupDone)deliverPendingScan();}return;}if((request==EXPORT_BACKUP||request==IMPORT_BACKUP)&&result==RESULT_OK&&data!=null&&data.getData()!=null){handleBackup(request,data.getData());return;}if(request!=801||result!=RESULT_OK||data==null||data.getData()==null)return;
  try(InputStream in=getContentResolver().openInputStream(data.getData());ByteArrayOutputStream out=new ByteArrayOutputStream()){if(in==null)throw new IOException();byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(out.size()+n>1000000)throw new IOException("Fișier prea mare");out.write(buf,0,n);}JSONObject doc=new JSONObject(out.toString("UTF-8"));if(doc.optInt("version")!=1||!doc.optString("kind").equals("dated_observations_not_live"))throw new JSONException("Format invalid");JSONArray rows=doc.getJSONArray("records");ArrayList<JSONObject> accepted=new ArrayList<>();addPriceRecords(rows,accepted);if(accepted.isEmpty()||accepted.size()!=rows.length())throw new JSONException("Înregistrări invalide");JSONArray saved=new JSONArray();for(JSONObject p:accepted)saved.put(p);prefs.edit().putString("importedPrices",saved.toString()).apply();loadPrices();Toast.makeText(this,accepted.size()+" prețuri importate",Toast.LENGTH_LONG).show();render();}catch(Exception e){new AlertDialog.Builder(this).setTitle("Import nereușit").setMessage("Verifică formatul, unitățile, data și sursele din catalog.").setPositiveButton("OK",null).show();}
 }
 void shopping(){
  eyebrow("CUMPĂRĂTURI");bigTitle(body,"Lista ta");subtitle(body,stores.get(store)+" · "+people+" persoane · "+days+" zile");
  LinkedHashMap<String,Double> q=shoppingNeed();checked.retainAll(q.keySet());BasketSummary totals=basket(q);LinearLayout summary=card(body);summary.setBackground(bg(GREEN,21,false));summary.addView(text(totals.complete()?"Total estimat la casă":"Subtotal cunoscut",13,0xffd5e4d8,false));gap(summary,6);summary.addView(text(totals.total==0&&!plan.isEmpty()?"0 lei":totals.known==0?"—":money(totals.checkout),28,Color.WHITE,true));gap(summary,4);summary.addView(text("Cost estimat al cantităților de cumpărat: "+(totals.total==0&&!plan.isEmpty()?"0 lei":totals.known==0?"—":money(totals.used)),13,Color.WHITE,false));gap(summary,8);summary.addView(text(basketStatus(totals),13,Color.WHITE,true));gap(summary,10);
  if(totals.complete()){ProgressBar budgetBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);budgetBar.setMax(1000);budgetBar.setProgress((int)Math.min(1000,totals.checkout*10.0/budget));budgetBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));summary.addView(budgetBar,new LinearLayout.LayoutParams(-1,dp(6)));gap(summary,8);}
  TextView count=text(checked.size()+" / "+q.size()+" ingrediente bifate",13,0xffd5e4d8,false);summary.addView(count);gap(summary,6);ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(Math.max(1,q.size()));progress.setProgress(checked.size());progress.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));summary.addView(progress,new LinearLayout.LayoutParams(-1,dp(6)));
  LinearLayout tools=card(body);tools.addView(text("Cumpărături inteligente",18,GREEN,true));gap(tools,6);button(tools,"+ Adaugă produs",false,this::chooseExtra);button(tools,"Transferă produsele bifate în frigider",true,this::purchaseChecked);button(tools,"Istoric cumpărături",false,this::purchaseHistory);button(tools,"Buget și cheltuieli",false,this::openFinance);note(tools,"Bifarea nu modifică inventarul. Confirmă transferul după cumpărături.");LinearLayout compareCard=card(body);compareCard.setBackground(bg(SOFT,20,false));settingRow(compareCard,8,"Compară supermarketurile","Același coș · totaluri și acoperirea prețurilor",this::openComparison);LinearLayout pantrySummary=card(body);pantrySummary.addView(text("Cumpără doar ce lipsește",17,GREEN,true));gap(pantrySummary,5);note(pantrySummary,"Cantitățile disponibile și neexpirate la data planificată au fost scăzute din necesar.");button(pantrySummary,"Verifică frigiderul",false,this::openPantry);button(pantrySummary,"Vezi economiile estimate",false,this::savingsPage);note(body,"Prețuri datate, nu stoc live. Apasă un produs pentru detalii sau actualizare. Cele mai vechi de 30 zile nu intră în total.");
  if(q.isEmpty()){if(plan.isEmpty())emptyState(body,"Nicio listă de cumpărături","Generează un meniu pentru a crea lista.","Configurează meniul",()->switchTab(2));else emptyState(body,"Nimic de cumpărat","Mesele rămase sunt acoperite de inventarul declarat sau au fost deja preparate. Verifică prospețimea.","Deschide frigiderul",this::openPantry);return;}
  TreeMap<String,ArrayList<String>> groups=new TreeMap<>();for(String id:q.keySet()){JSONObject i=ingredients.get(id);if(i!=null)groups.computeIfAbsent(aisle(i),k->new ArrayList<>()).add(id);}
  for(Map.Entry<String,ArrayList<String>> group:groups.entrySet()){gap(body,8);body.addView(text(group.getKey(),15,GREEN,true));gap(body,7);LinearLayout c=card(body);c.setPadding(dp(10),dp(3),dp(10),dp(3));
   for(int index=0;index<group.getValue().size();index++){String id=group.getValue().get(index);JSONObject i=ingredients.get(id);double qty=q.get(id);Quote z=quote(id,qty);LinearLayout r=row();r.setPadding(0,dp(9),0,dp(9));c.addView(r);CheckBox cb=new CheckBox(this);cb.setContentDescription("Bifează "+i.optString("name"));cb.setChecked(checked.contains(id));r.addView(cb);LinearLayout details=col();TextView name=text(i.optString("name"),15,DARK,true);details.addView(name);details.addView(text("De cumpărat "+quantity(qty)+" "+i.optString("unit"),12,MUTED,false));if(shoppingExtras.containsKey(id)){TextView extra=text("În plus: "+quantity(shoppingExtras.get(id))+" "+i.optString("unit")+" · Editează",12,GREEN,true);extra.setOnClickListener(v->editExtra(id));details.addView(extra);}if(z!=null){details.addView(text(z.record.optString("product_name"),12,MUTED,false));details.addView(text(z.amount.packs+" × "+quantity(z.record.optDouble("pack_quantity"))+" "+i.optString("unit")+(z.stale?" · preț vechi":""),12,GREEN,true));}r.addView(details,new LinearLayout.LayoutParams(0,-2,1));TextView amount=text(z==null?"Adaugă +":z.stale?"Actualizează":money(z.amount.checkoutBani)+" ›",13,GREEN,true);amount.setPadding(dp(6),dp(9),0,dp(9));r.addView(amount);amount.setOnClickListener(v->sourceDetails(id,qty));details.setOnClickListener(v->sourceDetails(id,qty));LinearLayout options=row();options.addView(action("Compară prețuri",false,()->ingredientOffers(id,qty)),new LinearLayout.LayoutParams(0,-2,1));gapHorizontal(options,6);options.addView(action("Cumpărat",false,()->purchaseDialog(Collections.singletonList(id))),new LinearLayout.LayoutParams(0,-2,1));c.addView(options);gap(c,5);if(checked.contains(id))name.setPaintFlags(name.getPaintFlags()|android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);cb.setOnCheckedChangeListener((b,v)->{if(v)checked.add(id);else checked.remove(id);saveShoppingChecks();haptic(cb);pop(cb);name.setPaintFlags(v?name.getPaintFlags()|android.graphics.Paint.STRIKE_THRU_TEXT_FLAG:name.getPaintFlags()&~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);count.setText(checked.size()+" / "+q.size()+" ingrediente bifate");progress.setProgress(checked.size(),motion());if(v&&checked.size()==q.size())notifyUser("Toate produsele sunt bifate. Confirmă transferul în frigider.");});if(index+1<group.getValue().size())line(c);
   }
  }button(body,"Importă catalog de prețuri",false,this::importPriceFile);
 }
 void profile(){
  if(profileSection!=0){profileDetails();return;}eyebrow("CONTUL TĂU");bigTitle(body,"Profil");subtitle(body,"Preferințe și setări, organizate pe categorii.");profileHero();
  LinearLayout c=groupCard("CONT ȘI PREFERINȚE");settingRow(c,4,"Detalii cont","Nume, email și informații locale",()->goProfile(1));settingRow(c,7,"Setări cont","Date, backup și abonament",()->goProfile(2));settingRow(c,2,"Setări meniuri","Buget, supermarket, persoane și mese",()->goProfile(3));settingRow(c,9,"Preferințe alimentare","Dietă, ingrediente și nutriție",()->goProfile(4));settingRow(c,10,"Bucătăria mea","Echipamente, favorite și istoric",()->goProfile(5));LinearLayout a=groupCard("APLICAȚIE");settingRow(a,11,"Setări aplicație","Notificări, ajutor și diagnostic",()->goProfile(6));gap(body,8);note(body,"Culinary · 0.31.3-dev · Date locale");
 }
 @Override public void onBackPressed(){if(tutorialRunning){dismissTutorial(true);return;}if(busy)return;if(settingsEditor>=0){closeSettings();return;}if(financeOpen){closeFinance();return;}if(compareOpen){closeComparison();return;}if(pantryOpen&&activeRecipe==null){closePantry();return;}if(notificationsOpen){closeNotifications();return;}if(tab==4&&profileSection!=0&&activeRecipe==null){goProfile(0);return;}if(menuConfirmation){menuConfirmation=false;tab=2;render();return;}if(activeRecipe!=null){if(cooking){persistCooking();cooking=false;renderRecipe();}else{restoreScroll=true;render();}return;}if(!setupDone&&onboarding>0){onboarding--;renderSetup();}else if(tab!=0)switchTab(0);else super.onBackPressed();}
}
