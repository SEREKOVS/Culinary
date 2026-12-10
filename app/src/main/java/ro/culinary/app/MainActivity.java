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
 static final int CREAM=Color.rgb(248,245,236), WHITE=Color.rgb(255,253,248), GREEN=Color.rgb(33,99,68), DARK=Color.rgb(28,53,40), MUTED=Color.rgb(96,110,99), SOFT=Color.rgb(226,237,221), LINE=Color.rgb(224,225,214);
 final String[] tabs={"Acasă","Explorează","Meniu","Cumpărături","Profil"};
 final String[] mealKeys={"mic_dejun","pranz","cina"};
 final String[] mealLabels={"Mic dejun","Prânz","Cină"};
 final LinkedHashMap<String,JSONObject> ingredients=new LinkedHashMap<>(), cuisines=new LinkedHashMap<>(), recipes=new LinkedHashMap<>();
 final ArrayList<String> stores=new ArrayList<>(), plan=new ArrayList<>();
 final LinkedHashSet<String> selected=new LinkedHashSet<>(), favorites=new LinkedHashSet<>(), checked=new LinkedHashSet<>();
 SharedPreferences prefs;
 LinearLayout root, body;
 int tab=0, people=2, days=3, budget=150, store=0, revision=0;
 boolean demo=false, onlyFavorites=false;
 String query="";
 String[] planSlots=new String[0];

 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  getWindow().setStatusBarColor(CREAM);getWindow().setNavigationBarColor(CREAM);
  getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  prefs=getSharedPreferences("culinary",MODE_PRIVATE);
  try{
   JSONObject data=new JSONObject(readAsset("catalog.json"));
   loadMap(data.getJSONArray("ingredients"),ingredients);
   loadMap(data.getJSONArray("cuisines"),cuisines);
   loadMap(data.getJSONArray("recipes"),recipes);
   JSONArray a=data.getJSONArray("stores");for(int i=0;i<a.length();i++)stores.add(a.getString(i));
   people=Math.max(1,Math.min(12,prefs.getInt("people",2))); days=Math.max(1,Math.min(14,prefs.getInt("days",3)));
   budget=Math.max(1,prefs.getInt("budget",150));store=Math.max(0,Math.min(stores.size()-1,prefs.getInt("store",0)));
   demo=prefs.getBoolean("demo",false);selected.addAll(prefs.getStringSet("cuisines",Collections.emptySet()));favorites.addAll(prefs.getStringSet("favorites",Collections.emptySet()));
   selected.retainAll(cuisines.keySet());favorites.retainAll(recipes.keySet());
   generate();render();
  }catch(Exception e){TextView t=new TextView(this);t.setPadding(24,48,24,24);t.setText("Catalogul nu a putut fi deschis. Reinstalează versiunea de test.\n"+e.getClass().getSimpleName());setContentView(t);}
 }
 String readAsset(String name)throws IOException{try(InputStream in=getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return new String(out.toByteArray(),StandardCharsets.UTF_8);}}
 void loadMap(JSONArray a,Map<String,JSONObject> m)throws JSONException{for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);m.put(x.getString("id"),x);}}
 void save(){prefs.edit().putInt("people",people).putInt("days",days).putInt("budget",budget).putInt("store",store).putBoolean("demo",demo).putStringSet("cuisines",new HashSet<>(selected)).putStringSet("favorites",new HashSet<>(favorites)).apply();}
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
 TextView action(String label,boolean primary,Runnable cb){TextView v=text(label,15,primary?Color.WHITE:GREEN,true);v.setGravity(Gravity.CENTER);v.setPadding(dp(12),dp(13),dp(12),dp(13));v.setBackground(bg(primary?GREEN:SOFT,14,false));v.setOnClickListener(w->cb.run());return v;}
 void button(LinearLayout l,String s,boolean main,Runnable cb){l.addView(action(s,main,cb),new LinearLayout.LayoutParams(-1,-2));gap(l,10);}
 void switchTab(int n){tab=n;render();}
 void render(){
  root=col();root.setBackgroundColor(CREAM);
  // Respect gesture/status-bar insets on edge-to-edge Android 15+.
  root.setOnApplyWindowInsetsListener((v,insets)->{if(android.os.Build.VERSION.SDK_INT>=30){android.graphics.Insets a=insets.getInsets(android.view.WindowInsets.Type.systemBars());v.setPadding(a.left,a.top,a.right,a.bottom);}return insets;});
  setContentView(root);root.requestApplyInsets();
  LinearLayout header=row();header.setPadding(dp(18),dp(13),dp(18),dp(12));
  TextView brand=text("culinary.",30,GREEN,true);header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
  TextView tag=text("TEST  •  v0.1",11,MUTED,true);header.addView(tag);root.addView(header);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);body=col();body.setPadding(dp(16),dp(4),dp(16),dp(18));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  if(tab==0)home();else if(tab==1)explore();else if(tab==2)menu();else if(tab==3)shopping();else profile();
  line(root);LinearLayout nav=row();nav.setBackgroundColor(WHITE);nav.setPadding(dp(3),dp(8),dp(3),dp(8));
  for(int i=0;i<tabs.length;i++){final int index=i;LinearLayout cell=col();cell.setGravity(Gravity.CENTER);TextView mark=text(new String[]{"⌂","◎","▤","☷","○"}[i],23,i==tab?GREEN:MUTED,true);mark.setGravity(Gravity.CENTER);cell.addView(mark);TextView label=text(tabs[i],10,i==tab?GREEN:MUTED,i==tab);label.setGravity(Gravity.CENTER);cell.addView(label);if(i==tab)cell.setBackground(bg(SOFT,13,false));cell.setPadding(0,dp(6),0,dp(6));cell.setOnClickListener(v->switchTab(index));nav.addView(cell,new LinearLayout.LayoutParams(0,-2,1));}root.addView(nav);
 }
 void home(){
  TextView h=text("Ce gătim azi?",32,DARK,true);body.addView(h);gap(body,6);note(body,"Meniuri din toată lumea, adaptate familiei tale.");
  LinearLayout c=card(body);c.setBackground(bg(SOFT,22,false));c.addView(text("Planul tău de mese",22,DARK,true));gap(c,9);c.addView(text(stores.get(store)+"  •  "+people+" persoane  •  "+days+" zile",15,DARK,false));gap(c,9);c.addView(text("Buget: "+budget+" lei",19,GREEN,true));gap(c,12);button(c,"Configurează meniul",true,()->switchTab(2));
  title(body,"Explorează bucătăriile");note(body,cuisines.size()+" bucătării • "+recipes.size()+" rețete în catalog");
  LinearLayout picks=row();String[] codes={"it","mx","us"};for(String code:codes){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,dp(5),0);picks.addView(action(cuisineName(code),false,()->{selected.clear();selected.add(code);save();generate();query="";onlyFavorites=false;switchTab(1);}),p);}body.addView(picks);gap(body,15);
  title(body,"Inspirație pentru azi");for(String id:new String[]{"r002","r048","r044","r053"}){JSONObject r=recipes.get(id);if(r!=null)recipeCard(body,r);}
  note(body,"Versiune de test: rețete în revizuire, fără fotografii individuale sau prețuri reale.");
 }
 String cuisineName(String id){JSONObject x=cuisines.get(id);return x==null?id:x.optString("name");}
 String mealName(String id){switch(id){case "mic_dejun":return "Mic dejun";case "pranz":return "Prânz";case "cina":return "Cină";case "gustare":return "Gustare";case "desert":return "Desert";default:return id;}}
 boolean matches(JSONObject r){return (selected.isEmpty()||selected.contains(r.optString("cuisine")))&&(!onlyFavorites||favorites.contains(r.optString("id")))&&normalize(r.optString("title")).contains(normalize(query));}
 String normalize(String s){return Normalizer.normalize(s.toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}","").trim();}
 void explore(){
  title(body,"Rețete din toată lumea");
  EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Caută o rețetă…");search.setTextColor(DARK);search.setTextSize(15);search.setBackground(bg(WHITE,14,true));search.setPadding(dp(13),dp(10),dp(13),dp(10));search.setText(query);body.addView(search);gap(body,10);
  button(body,selected.isEmpty()?"Toate bucătăriile  ▾":selected.size()+" bucătării selectate  ▾",false,this::chooseCuisines);
  CheckBox fav=new CheckBox(this);fav.setText("Doar favorite");fav.setTextColor(DARK);fav.setChecked(onlyFavorites);body.addView(fav);
  LinearLayout results=col();body.addView(results);fillResults(results);
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){query=s.toString();fillResults(results);}public void afterTextChanged(Editable e){}});
  fav.setOnCheckedChangeListener((b,v)->{onlyFavorites=v;fillResults(results);});
 }
 void fillResults(LinearLayout list){list.removeAllViews();int n=0;for(JSONObject r:recipes.values())if(matches(r)){recipeCard(list,r);n++;}if(n==0)note(list,"Nu există rețete care să corespundă filtrelor.");}
 void chooseCuisines(){
  String[] keys=cuisines.keySet().toArray(new String[0]);String[] names=new String[keys.length];boolean[] state=new boolean[keys.length];
  for(int i=0;i<keys.length;i++){names[i]=cuisineName(keys[i])+" • "+cuisines.get(keys[i]).optString("region");state[i]=selected.contains(keys[i]);}
  new AlertDialog.Builder(this).setTitle("Alege bucătăriile").setMultiChoiceItems(names,state,(d,i,v)->state[i]=v).setNeutralButton("Toate",(d,w)->{selected.clear();save();generate();render();}).setNegativeButton("Anulează",null).setPositiveButton("Aplică",(d,w)->{selected.clear();for(int i=0;i<keys.length;i++)if(state[i])selected.add(keys[i]);save();generate();render();}).show();
 }
 void recipeCard(LinearLayout parent,JSONObject r){
  LinearLayout box=card(parent), horizontal=row();box.addView(horizontal);
  TextView thumb=text("◉",32,GREEN,true);thumb.setGravity(Gravity.CENTER);thumb.setBackground(bg(SOFT,15,false));thumb.setContentDescription("Ilustrație provizorie");horizontal.addView(thumb,new LinearLayout.LayoutParams(dp(62),dp(76)));
  LinearLayout desc=col();desc.setPadding(dp(12),0,dp(5),0);horizontal.addView(desc,new LinearLayout.LayoutParams(0,-2,1));desc.addView(text(cuisineName(r.optString("cuisine"))+" • "+mealName(r.optString("meal")),11,GREEN,true));gap(desc,5);desc.addView(text(r.optString("title"),17,DARK,true));gap(desc,5);desc.addView(text(r.optInt("minutes")+" min  •  "+people+" porții",13,MUTED,false));
  String id=r.optString("id");TextView heart=text(favorites.contains(id)?"♥":"♡",25,GREEN,true);heart.setGravity(Gravity.CENTER);horizontal.addView(heart,new LinearLayout.LayoutParams(dp(42),dp(48)));heart.setContentDescription("Adaugă sau scoate din favorite");heart.setOnClickListener(v->{if(!favorites.add(id))favorites.remove(id);save();heart.setText(favorites.contains(id)?"♥":"♡");if(tab==1&&onlyFavorites)render();});
  box.setOnClickListener(v->detail(r));
 }
 void detail(JSONObject r){
  ScrollView scroll=new ScrollView(this);LinearLayout l=col();l.setPadding(dp(20),dp(10),dp(20),dp(18));scroll.addView(l);l.addView(text(cuisineName(r.optString("cuisine"))+" • "+mealName(r.optString("meal")),14,GREEN,true));gap(l,8);
  l.addView(text(r.optInt("minutes")+" minute • "+people+" porții",15,DARK,false));gap(l,12);title(l,"Ingrediente");JSONArray a=r.optJSONArray("ingredients");
  if(a!=null)for(int i=0;i<a.length();i++){JSONObject link=a.optJSONObject(i), x=ingredients.get(link.optString("id"));if(x==null)continue;double q=link.optDouble("quantity")*people/Math.max(1,r.optInt("servings",2));l.addView(text("•  "+quantity(q)+" "+x.optString("unit")+"  "+x.optString("name"),15,DARK,false));gap(l,6);}
  gap(l,10);title(l,"Mod de preparare");String[] steps=r.optString("steps").split("(?<=\\.)\\s+");int n=1;for(String s:steps){if(!s.trim().isEmpty()){l.addView(text(n+++". "+s.trim(),15,DARK,false));gap(l,9);}}
  note(l,"Rețetă în revizuire. Verifică ingredientele și etichetele produselor pentru alergeni. Date nutriționale și fotografii verificate: indisponibile.");
  new AlertDialog.Builder(this).setTitle(r.optString("title")).setView(scroll).setPositiveButton("Închide",null).show();
 }
 String quantity(double n){return String.format(Locale.forLanguageTag("ro-RO"),n==Math.rint(n)?"%.0f":"%.1f",n);}
 String money(long bani){return String.format(Locale.forLanguageTag("ro-RO"),"%.2f lei",bani/100.0);}
 void chooseStore(){String[] a=stores.toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Alege supermarketul").setSingleChoiceItems(a,store,(d,w)->{store=w;demo=false;save();generate();d.dismiss();render();}).setNegativeButton("Anulează",null).show();}
 void chooseNumber(String heading,int current,int max,java.util.function.IntConsumer done){NumberPicker p=new NumberPicker(this);p.setMinValue(1);p.setMaxValue(max);p.setValue(current);new AlertDialog.Builder(this).setTitle(heading).setView(p).setPositiveButton("Aplică",(d,w)->{done.accept(p.getValue());save();generate();render();}).setNegativeButton("Anulează",null).show();}
 void chooseBudget(){EditText v=new EditText(this);v.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);v.setText(String.valueOf(budget));new AlertDialog.Builder(this).setTitle("Buget total în lei").setView(v).setPositiveButton("Aplică",(d,w)->{try{budget=Math.max(1,Math.min(100000,Integer.parseInt(v.getText().toString())));save();generate();render();}catch(NumberFormatException e){Toast.makeText(this,"Buget invalid",Toast.LENGTH_SHORT).show();}}).setNegativeButton("Anulează",null).show();}
 void menu(){
  title(body,"Planul de mese");LinearLayout c=card(body);
  button(c,"Magazin: "+stores.get(store)+"  ▾",false,this::chooseStore);
  LinearLayout pair=row();pair.addView(action(people+" persoane",false,()->chooseNumber("Număr de persoane",people,12,x->people=x)),new LinearLayout.LayoutParams(0,-2,1));View space=new View(this);pair.addView(space,new LinearLayout.LayoutParams(dp(8),1));pair.addView(action(days+" zile",false,()->chooseNumber("Număr de zile",days,14,x->days=x)),new LinearLayout.LayoutParams(0,-2,1));c.addView(pair);gap(c,10);
  button(c,"Buget: "+budget+" lei",false,this::chooseBudget);button(c,selected.isEmpty()?"Toate bucătăriile":selected.size()+" bucătării selectate",false,this::chooseCuisines);
  Switch sw=new Switch(this);sw.setText("Simulare de prețuri fictive");sw.setTextColor(DARK);sw.setChecked(demo);c.addView(sw);sw.setOnCheckedChangeListener((b,v)->{demo=v;save();generate();render();});gap(c,8);
  note(c,demo?"Prețuri DEMO, fără legătură cu "+stores.get(store)+".":"Nu avem încă un catalog de prețuri verificat pentru magazin. Bugetul nu poate fi garantat.");
  button(c,"Generează alt meniu",true,()->{revision++;generate();render();});
  if(demo){LinearLayout total=card(body);total.addView(text("Cost coș simulat: "+money(cost(aggregate(plan))),21,GREEN,true));note(total,"Ambalaje întregi fictive • buget "+budget+" lei");}
  for(int day=0;day<days;day++){title(body,"Ziua "+(day+1));for(int m=0;m<3;m++){String id=planSlots[day*3+m];if(id==null){LinearLayout missing=card(body);missing.addView(text(mealLabels[m],15,DARK,true));note(missing,"Nicio opțiune potrivită pentru filtrele și bugetul curent.");}else recipeCard(body,recipes.get(id));}}
  button(body,"Vezi lista de cumpărături",true,()->switchTab(3));
 }
 void generate(){
  plan.clear();checked.clear();planSlots=new String[days*3];Set<String> used=new HashSet<>();
  for(int k=0;k<planSlots.length;k++){String meal=mealKeys[k%3];ArrayList<String> cand=new ArrayList<>();for(JSONObject r:recipes.values())if(meal.equals(r.optString("meal"))&&(selected.isEmpty()||selected.contains(r.optString("cuisine"))))cand.add(r.optString("id"));
   if(cand.isEmpty())continue;Collections.rotate(cand,-Math.floorMod(revision+k/3,cand.size()));cand.sort(Comparator.comparing(used::contains));
   for(String id:cand){ArrayList<String> proposed=new ArrayList<>(plan);proposed.add(id);if(!demo||cost(aggregate(proposed))<=budget*100L){plan.add(id);used.add(id);planSlots[k]=id;break;}}
  }
 }
 LinkedHashMap<String,Double> aggregate(List<String> ids){LinkedHashMap<String,Double> q=new LinkedHashMap<>();for(String id:ids){JSONObject r=recipes.get(id);if(r==null)continue;JSONArray a=r.optJSONArray("ingredients");if(a==null)continue;for(int i=0;i<a.length();i++){JSONObject li=a.optJSONObject(i);String x=li.optString("id");if(x.equals("i150"))continue;q.put(x,q.getOrDefault(x,0.0)+li.optDouble("quantity")*people/Math.max(1,r.optInt("servings",2)));}}return q;}
 int pack(JSONObject i){String unit=i.optString("unit"),category=i.optString("category");if(unit.equals("buc"))return 10;if(category.equals("condimente"))return 30;if(unit.equals("ml"))return 1000;if(category.equals("carne")||category.equals("peste"))return 500;return 500;}
 int price(JSONObject i){String c=i.optString("category");if(c.equals("carne")||c.equals("peste"))return 1400;if(c.equals("condimente"))return 350;if(i.optString("unit").equals("buc"))return 1100;if(c.equals("lactate"))return 750;return 550;}
 long cost(Map<String,Double> q){long total=0;for(Map.Entry<String,Double> e:q.entrySet()){JSONObject i=ingredients.get(e.getKey());if(i!=null)total+=(long)Math.ceil(e.getValue()/pack(i))*price(i);}return total;}
 void shopping(){
  title(body,"Lista de cumpărături");note(body,stores.get(store)+" • "+people+" persoane • "+days+" zile");
  LinkedHashMap<String,Double> q=aggregate(plan);LinearLayout summary=card(body);
  summary.addView(text(demo?money(cost(q)):"Preț total indisponibil",25,GREEN,true));gap(summary,6);note(summary,q.size()+" ingrediente diferite. "+(demo?"Ambalaje și prețuri fictive.":"Cantități necesare; nu reprezintă inventarul magazinului."));
  if(q.isEmpty()){note(body,"Generează un meniu pentru a crea lista.");button(body,"Configurează meniul",true,()->switchTab(2));return;}
  for(Map.Entry<String,Double> e:q.entrySet()){JSONObject i=ingredients.get(e.getKey());if(i==null)continue;String id=e.getKey();LinearLayout c=card(body),r=row();c.addView(r);CheckBox cb=new CheckBox(this);cb.setContentDescription("Bifează "+i.optString("name"));cb.setChecked(checked.contains(id));r.addView(cb);LinearLayout details=col();details.addView(text(i.optString("name"),16,DARK,true));details.addView(text(quantity(e.getValue())+" "+i.optString("unit")+(demo?" • "+(long)Math.ceil(e.getValue()/pack(i))+" ambalaje DEMO":""),13,MUTED,false));r.addView(details,new LinearLayout.LayoutParams(0,-2,1));if(demo)r.addView(text(money((long)Math.ceil(e.getValue()/pack(i))*price(i)),14,GREEN,true));cb.setOnCheckedChangeListener((b,v)->{if(v)checked.add(id);else checked.remove(id);});}
 }
 void profile(){
  title(body,"Profilul tău");LinearLayout c=card(body);c.setBackground(bg(SOFT,20,false));c.addView(text("Mănânci bine.\nCheltuiești mai puțin.",25,DARK,true));gap(c,14);c.addView(text("5 lei / lună",32,GREEN,true));gap(c,10);note(c,"Abonament unic, fără reclame și fără versiune gratuită la lansare.");button(c,"Abonament – indisponibil în test",true,()->new AlertDialog.Builder(this).setTitle("Culinary • test intern").setMessage("Nu se efectuează nicio plată. Google Play Billing și validarea abonamentului pe server trebuie implementate înainte de lansare.").setPositiveButton("OK",null).show());
  title(body,"Preferințe");button(body,"Alege bucătăriile",false,this::chooseCuisines);button(body,"Rețetele favorite ("+favorites.size()+")",false,()->{onlyFavorites=true;query="";switchTab(1);});
  note(body,"Catalog local: "+recipes.size()+" rețete, "+ingredients.size()+" ingrediente. Nu sunt colectate date personale în acest prototip. Rețetele sunt redactate pentru proiect și necesită verificare.");
 }
 @Override public void onBackPressed(){if(tab!=0)switchTab(0);else super.onBackPressed();}
}
