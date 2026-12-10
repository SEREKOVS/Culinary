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
 final String[] mealKeys={"mic_dejun","gustare","pranz","cina"};
 final String[] mealLabels={"Mic dejun","Gustare","Prânz","Cină"};
 final LinkedHashMap<String,JSONObject> ingredients=new LinkedHashMap<>(), cuisines=new LinkedHashMap<>(), recipes=new LinkedHashMap<>();
 final ArrayList<String> stores=new ArrayList<>(), plan=new ArrayList<>();
 final LinkedHashSet<String> selected=new LinkedHashSet<>(), favorites=new LinkedHashSet<>(), checked=new LinkedHashSet<>();
 SharedPreferences prefs;
 LinearLayout root, body;
 int tab=0, people=2, days=7, budget=250, store=0, revision=0, onboarding=0, dayIndex=0, tasteIndex=0;
 boolean setupDone=false;
 JSONObject activeRecipe=null;
 int detailTab=0,cookIndex=0;
 boolean cooking=false;
 final LinkedHashSet<String> liked=new LinkedHashSet<>(), skipped=new LinkedHashSet<>();
 final ArrayList<String> tasteDeck=new ArrayList<>();
 JSONObject photoCredits=new JSONObject();
 final android.util.LruCache<String,android.graphics.Bitmap> photos=new android.util.LruCache<>(12*1024*1024){@Override protected int sizeOf(String k,android.graphics.Bitmap v){return v.getByteCount();}};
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
   people=Math.max(1,Math.min(12,prefs.getInt("people",2))); days=Math.max(1,Math.min(14,prefs.getInt("days",7)));
   budget=Math.max(1,prefs.getInt("budget",250));store=Math.max(0,Math.min(stores.size()-1,prefs.getInt("store",0)));
   demo=prefs.getBoolean("demo",false);selected.addAll(prefs.getStringSet("cuisines",Collections.emptySet()));favorites.addAll(prefs.getStringSet("favorites",Collections.emptySet()));
   selected.retainAll(cuisines.keySet());favorites.retainAll(recipes.keySet());
   liked.addAll(prefs.getStringSet("liked",Collections.emptySet()));skipped.addAll(prefs.getStringSet("skipped",Collections.emptySet()));liked.retainAll(recipes.keySet());skipped.retainAll(recipes.keySet());setupDone=prefs.getBoolean("onboarding_v2",false);try{photoCredits=new JSONObject(readAsset("photos/credits.json"));}catch(Exception ignored){}
   generate();render();
  }catch(Exception e){TextView t=new TextView(this);t.setPadding(24,48,24,24);t.setText("Catalogul nu a putut fi deschis. Reinstalează versiunea de test.\n"+e.getClass().getSimpleName());setContentView(t);}
 }
 String readAsset(String name)throws IOException{try(InputStream in=getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return new String(out.toByteArray(),StandardCharsets.UTF_8);}}
 void loadMap(JSONArray a,Map<String,JSONObject> m)throws JSONException{for(int i=0;i<a.length();i++){JSONObject x=a.getJSONObject(i);m.put(x.getString("id"),x);}}
 void save(){prefs.edit().putInt("people",people).putInt("days",days).putInt("budget",budget).putInt("store",store).putBoolean("demo",demo).putStringSet("cuisines",new HashSet<>(selected)).putStringSet("favorites",new HashSet<>(favorites)).putStringSet("liked",new HashSet<>(liked)).putStringSet("skipped",new HashSet<>(skipped)).putBoolean("onboarding_v2",setupDone).apply();}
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
  activeRecipe=null;cooking=false;
  if(!setupDone){renderSetup();return;}
  root=col();root.setBackgroundColor(CREAM);
  // Respect gesture/status-bar insets on edge-to-edge Android 15+.
  applyInsets(root);
  setContentView(root);root.requestApplyInsets();
  LinearLayout header=row();header.setPadding(dp(18),dp(13),dp(18),dp(12));
  TextView brand=text("culinary.",30,GREEN,true);header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
  TextView tag=text("Meniul tău",12,MUTED,true);header.addView(tag);root.addView(header);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);body=col();body.setPadding(dp(16),dp(4),dp(16),dp(18));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  if(tab==0)home();else if(tab==1)explore();else if(tab==2)menu();else if(tab==3)shopping();else profile();
  line(root);LinearLayout nav=row();nav.setBackgroundColor(WHITE);nav.setPadding(dp(3),dp(8),dp(3),dp(8));
  for(int i=0;i<tabs.length;i++){final int index=i;LinearLayout cell=col();cell.setGravity(Gravity.CENTER);TextView mark=text(new String[]{"⌂","◎","▤","☷","○"}[i],23,i==tab?GREEN:MUTED,true);mark.setGravity(Gravity.CENTER);cell.addView(mark);TextView label=text(tabs[i],10,i==tab?GREEN:MUTED,i==tab);label.setGravity(Gravity.CENTER);cell.addView(label);if(i==tab)cell.setBackground(bg(SOFT,13,false));cell.setPadding(0,dp(6),0,dp(6));cell.setOnClickListener(v->switchTab(index));nav.addView(cell,new LinearLayout.LayoutParams(0,-2,1));}root.addView(nav);
 }

 void applyInsets(LinearLayout view){view.setOnApplyWindowInsetsListener((v,insets)->{if(android.os.Build.VERSION.SDK_INT>=35){android.graphics.Insets a=insets.getInsets(android.view.WindowInsets.Type.systemBars());v.setPadding(a.left,a.top,a.right,a.bottom);}return insets;});}
 void subtitle(LinearLayout l,String s){l.addView(text(s,16,MUTED,false));gap(l,16);}
 void bigTitle(LinearLayout l,String s){l.addView(text(s,31,DARK,true));gap(l,8);}
 void spacer(LinearLayout l){l.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));}
 android.graphics.Bitmap bitmap(String id){android.graphics.Bitmap b=photos.get(id);if(b!=null)return b;try(InputStream in=getAssets().open("photos/"+id+".jpg")){b=android.graphics.BitmapFactory.decodeStream(in);if(b!=null)photos.put(id,b);return b;}catch(IOException e){return null;}}
 View photo(JSONObject r,int w,int h){
   FrameLayout frame=new FrameLayout(this);frame.setBackground(bg(SOFT,18,false));frame.setClipToOutline(true);
   android.graphics.Bitmap b=bitmap(r.optString("id"));if(b!=null){ImageView iv=new ImageView(this);iv.setImageBitmap(b);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);iv.setContentDescription("Fotografie ilustrativă: "+r.optString("title"));frame.addView(iv,new FrameLayout.LayoutParams(-1,-1));}
   else{LinearLayout ph=col();ph.setGravity(Gravity.CENTER);TextView symbol=text("✦",35,GREEN,true);symbol.setGravity(Gravity.CENTER);ph.addView(symbol);TextView label=text("Fotografie în pregătire",11,MUTED,false);label.setGravity(Gravity.CENTER);if(h>=140)ph.addView(label);frame.addView(ph,new FrameLayout.LayoutParams(-1,-1));}
   frame.setLayoutParams(new LinearLayout.LayoutParams(w<0?w:dp(w),dp(h)));return frame;
 }
 void photoCredit(LinearLayout l,JSONObject r){JSONObject p=photoCredits.optJSONObject(r.optString("id"));if(p==null)return;TextView v=text("Foto ilustrativă · "+p.optString("author")+" · "+p.optString("license")+" · redimensionată/decupată  ↗",11,MUTED,false);v.setOnClickListener(w->{try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(p.optString("source"))));}catch(Exception ignored){}});l.addView(v);}
 void renderSetup(){
  root=col();root.setBackgroundColor(CREAM);applyInsets(root);setContentView(root);root.requestApplyInsets();
  LinearLayout header=row();header.setPadding(dp(20),dp(15),dp(20),dp(12));header.addView(text("culinary.",30,GREEN,true),new LinearLayout.LayoutParams(0,-2,1));header.addView(text("PAS "+(onboarding+1)+" / 3",12,MUTED,true));root.addView(header);
  LinearLayout progress=row();progress.setPadding(dp(20),0,dp(20),dp(8));for(int i=0;i<3;i++){View v=new View(this);v.setBackground(bg(i<=onboarding?GREEN:LINE,4,false));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(5),1);p.setMargins(0,0,dp(5),0);progress.addView(v,p);}root.addView(progress);
  ScrollView sc=new ScrollView(this);sc.setFillViewport(true);body=col();body.setPadding(dp(20),dp(10),dp(20),dp(16));sc.addView(body);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  if(onboarding==0)setupStore();else if(onboarding==1)setupBudget();else setupTaste();
 }
 void setupStore(){
  bigTitle(body,"Unde faci\ncumpărăturile?");subtitle(body,"Alege supermarketul preferat. Culinary îți pregătește meniul și lista de ingrediente.");
  int[] colors={0xff0055a5,0xffd71920,0xffe52528,0xffd83235,0xff075ca5,0xffd72138,0xffc91e25,0xffe91b24,0xff154b87,0xfff0a300};
  for(int i=0;i<stores.size();i+=2){LinearLayout rr=row();for(int k=i;k<Math.min(i+2,stores.size());k++){final int ix=k;LinearLayout c=col();c.setGravity(Gravity.CENTER);c.setPadding(dp(9),dp(13),dp(9),dp(13));GradientDrawable d=bg(store==ix?SOFT:WHITE,18,true);if(store==ix)d.setStroke(dp(2),GREEN);c.setBackground(d);TextView logo=text(stores.get(ix).substring(0,1),24,colors[ix%colors.length],true);logo.setGravity(Gravity.CENTER);logo.setBackground(bg(Color.WHITE,12,true));c.addView(logo,new LinearLayout.LayoutParams(dp(42),dp(42)));gap(c,6);TextView n=text(stores.get(ix)+(store==ix?"  ✓":""),15,DARK,true);n.setGravity(Gravity.CENTER);c.addView(n);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,dp(7),dp(9));rr.addView(c,p);c.setOnClickListener(v->{store=ix;save();renderSetup();});}body.addView(rr);}
  note(body,"Momentan nu sunt disponibile prețuri și stocuri reale din magazine.");
  button(body,"Continuă  →",true,()->{onboarding=1;renderSetup();});
 }
 void setupBudget(){
  bigTitle(body,"Pentru cine\ngătim?");subtitle(body,"Stabilește bugetul total de cumpărături și mărimea familiei.");
  LinearLayout b=card(body);b.addView(text("Buget total",16,DARK,true));gap(b,10);LinearLayout rr=row();EditText input=new EditText(this);input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);input.setText(String.valueOf(budget));input.setSelectAllOnFocus(true);input.setTextColor(GREEN);input.setTextSize(34);input.setTypeface(Typeface.DEFAULT_BOLD);input.setBackgroundColor(Color.TRANSPARENT);rr.addView(input,new LinearLayout.LayoutParams(0,-2,1));rr.addView(text("lei",24,GREEN,true));b.addView(rr);gap(b,8);
  LinearLayout amounts=row();for(int v:new int[]{100,250,500}){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,dp(5),0);amounts.addView(action(v+" lei",false,()->input.setText(""+v)),p);}b.addView(amounts);
  LinearLayout peopleCard=card(body);peopleCard.addView(text("Câte persoane?",17,DARK,true));gap(peopleCard,12);LinearLayout pr=row();TextView count=text(""+people,30,GREEN,true);count.setGravity(Gravity.CENTER);pr.addView(action("−",false,()->{people=Math.max(1,people-1);count.setText(""+people);}),new LinearLayout.LayoutParams(dp(55),-2));pr.addView(count,new LinearLayout.LayoutParams(0,-2,1));pr.addView(action("+",false,()->{people=Math.min(12,people+1);count.setText(""+people);}),new LinearLayout.LayoutParams(dp(55),-2));peopleCard.addView(pr);
  LinearLayout dc=card(body);dc.addView(text("Pentru câte zile?",17,DARK,true));gap(dc,10);LinearLayout dr=row();for(int value:new int[]{1,3,7,14}){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,dp(4),0);TextView a=action(value+" zile",days==value,()->{});a.setOnClickListener(v->{days=value;for(int j=0;j<dr.getChildCount();j++){TextView t=(TextView)dr.getChildAt(j);boolean sel=t==a;t.setBackground(bg(sel?GREEN:SOFT,14,false));t.setTextColor(sel?Color.WHITE:GREEN);}});dr.addView(a,p);}dc.addView(dr);
  note(body,"Planul include mic dejun, gustare, prânz și cină pentru fiecare zi. Bugetul nu poate fi garantat fără prețuri reale.");
  button(body,"Continuă  →",true,()->{try{int val=Integer.parseInt(input.getText().toString());if(val<1||val>100000)throw new NumberFormatException();budget=val;save();onboarding=2;makeDeck();renderSetup();}catch(NumberFormatException e){input.setError("Introdu un buget între 1 și 100.000 lei");}});
  button(body,"Înapoi",false,()->{onboarding=0;renderSetup();});
 }
 boolean cuisineAllowed(JSONObject r){return selected.isEmpty()||selected.contains(r.optString("cuisine"));}
 boolean mealFits(JSONObject r,String meal){String m=r.optString("meal");return m.equals(meal)||(meal.equals("gustare")&&m.equals("desert"));}
 void makeDeck(){
  tasteDeck.clear();tasteIndex=0;
  // Interleave meal categories; pictured dishes first, then remaining dishes.
  ArrayList<ArrayList<String>> buckets=new ArrayList<>();for(String meal:mealKeys){ArrayList<String> b=new ArrayList<>();for(JSONObject r:recipes.values())if(cuisineAllowed(r)&&mealFits(r,meal))b.add(r.optString("id"));b.sort((a,c)->Boolean.compare(photoCredits.has(c),photoCredits.has(a)));buckets.add(b);}
  int max=0;for(ArrayList<String> b:buckets)max=Math.max(max,b.size());for(int i=0;i<max;i++)for(ArrayList<String> b:buckets)if(i<b.size())tasteDeck.add(b.get(i));
 }
 void setupTaste(){
  if(tasteDeck.isEmpty()&&tasteIndex==0)makeDeck();
  bigTitle(body,"Ce îți place\nsă mănânci?");subtitle(body,"Adaugă preparatele preferate sau treci peste ele. Culinary va alcătui automat meniul.");
  button(body,selected.isEmpty()?"Toate bucătăriile  ▾":selected.size()+" bucătării selectate  ▾",false,this::chooseCuisines);
  if(tasteIndex<tasteDeck.size()){
   JSONObject r=recipes.get(tasteDeck.get(tasteIndex));String id=r.optString("id");
   LinearLayout c=card(body);c.setPadding(dp(10),dp(10),dp(10),dp(14));c.addView(photo(r,-1,240));gap(c,12);c.addView(text(cuisineName(r.optString("cuisine"))+"   •   "+mealName(r.optString("meal")),13,GREEN,true));gap(c,6);c.addView(text(r.optString("title"),25,DARK,true));gap(c,6);note(c,r.optInt("minutes")+" min   •   "+people+" porții");photoCredit(c,r);
   LinearLayout buttons=row();LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,dp(8),0);buttons.addView(action("×  Skip",false,()->tasteVote(id,false)),p);buttons.addView(action("+  Add",true,()->tasteVote(id,true)),new LinearLayout.LayoutParams(0,-2,1));body.addView(buttons);gap(body,10);
   note(body,(tasteIndex+1)+" / "+tasteDeck.size()+" preparate   •   "+liked.size()+" adăugate");
   if(tasteIndex>0)button(body,"← Preparatul anterior",false,()->{tasteIndex--;String previous=tasteDeck.get(tasteIndex);liked.remove(previous);skipped.remove(previous);save();renderSetup();});
  }else note(body,"Ai parcurs toate preparatele din selecția ta.");
  button(body,"Generează meniul  →",true,()->{setupDone=true;save();generate();dayIndex=0;tab=0;render();});
  note(body,"Add = prioritate. Skip = exclus din meniu. Preparatele neanalizate pot completa mesele lipsă. Gustările pot include deserturi.");
  button(body,"Înapoi la buget",false,()->{onboarding=1;renderSetup();});
 }
 void tasteVote(String id,boolean yes){if(yes){liked.add(id);skipped.remove(id);}else{skipped.add(id);liked.remove(id);}tasteIndex++;save();renderSetup();}
 void restartSetup(){setupDone=false;onboarding=0;tasteIndex=0;tasteDeck.clear();save();render();}
 void dayStrip(LinearLayout l){
  HorizontalScrollView hs=new HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);LinearLayout rr=row();String[] week={"Lu","Ma","Mi","Jo","Vi","Sâ","Du"};
  java.util.Calendar date=java.util.Calendar.getInstance();for(int i=0;i<days;i++){final int d=i;LinearLayout chip=col();chip.setGravity(Gravity.CENTER);chip.setPadding(dp(4),dp(8),dp(4),dp(8));chip.setBackground(bg(i==dayIndex?GREEN:WHITE,14,i!=dayIndex));TextView top=text(week[(date.get(java.util.Calendar.DAY_OF_WEEK)+5)%7],12,i==dayIndex?Color.WHITE:MUTED,true);top.setGravity(Gravity.CENTER);chip.addView(top);gap(chip,3);TextView no=text(""+date.get(java.util.Calendar.DAY_OF_MONTH),19,i==dayIndex?Color.WHITE:DARK,true);no.setGravity(Gravity.CENTER);chip.addView(no);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(48),-2);p.setMargins(0,0,dp(6),0);rr.addView(chip,p);chip.setOnClickListener(v->{dayIndex=d;render();});date.add(java.util.Calendar.DAY_OF_MONTH,1);}hs.addView(rr);l.addView(hs);gap(l,15);
 }
 void showDay(LinearLayout l){dayIndex=Math.max(0,Math.min(days-1,dayIndex));dayStrip(l);for(int m=0;m<mealKeys.length;m++){l.addView(text(mealLabels[m],16,GREEN,true));gap(l,5);String id=planSlots[dayIndex*mealKeys.length+m];if(id==null){LinearLayout c=card(l);note(c,"Nicio rețetă potrivită. Schimbă preferințele sau bugetul de simulare.");}else recipeCard(l,recipes.get(id));}}

 void home(){
  bigTitle(body,"Ce gătim azi?");subtitle(body,"Meniuri gustoase, în funcție de magazin, buget și familie.");
  LinearLayout c=card(body);c.setBackground(bg(SOFT,22,false));c.addView(text(stores.get(store)+"   ▾",20,DARK,true));gap(c,8);c.addView(text(people+" persoane   •   "+days+" zile",15,DARK,false));gap(c,7);c.addView(text("Buget: "+budget+" lei",20,GREEN,true));gap(c,9);button(c,"Modifică preferințele",false,this::restartSetup);
  title(body,"Planul săptămânii");showDay(body);
  button(body,"Lista de cumpărături  →",true,()->switchTab(3));
  note(body,demo?"Simulare: costuri fictive, nu prețuri de magazin.":"Prețurile magazinului nu sunt încă disponibile. Gramajele sunt orientative.");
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
  new AlertDialog.Builder(this).setTitle("Alege bucătăriile").setMultiChoiceItems(names,state,(d,i,v)->state[i]=v).setNeutralButton("Toate",(d,w)->{selected.clear();save();if(!setupDone)makeDeck();generate();render();}).setNegativeButton("Anulează",null).setPositiveButton("Aplică",(d,w)->{selected.clear();for(int i=0;i<keys.length;i++)if(state[i])selected.add(keys[i]);save();if(!setupDone)makeDeck();generate();render();}).show();
 }
 void recipeCard(LinearLayout parent,JSONObject r){
  LinearLayout box=card(parent), horizontal=row();box.addView(horizontal);
  horizontal.addView(photo(r,105,102));
  LinearLayout desc=col();desc.setPadding(dp(12),0,dp(5),0);horizontal.addView(desc,new LinearLayout.LayoutParams(0,-2,1));desc.addView(text(cuisineName(r.optString("cuisine"))+" • "+mealName(r.optString("meal")),11,GREEN,true));gap(desc,5);desc.addView(text(r.optString("title"),17,DARK,true));gap(desc,5);desc.addView(text(r.optInt("minutes")+" min  •  "+people+" porții",13,MUTED,false));
  String id=r.optString("id");TextView heart=text(favorites.contains(id)?"♥":"♡",25,GREEN,true);heart.setGravity(Gravity.CENTER);horizontal.addView(heart,new LinearLayout.LayoutParams(dp(42),dp(48)));heart.setContentDescription("Adaugă sau scoate din favorite");heart.setOnClickListener(v->{if(!favorites.add(id))favorites.remove(id);save();heart.setText(favorites.contains(id)?"♥":"♡");if(tab==1&&onlyFavorites)render();});
  box.setOnClickListener(v->detail(r));
 }

 void detail(JSONObject r){activeRecipe=r;detailTab=0;cooking=false;cookIndex=0;renderRecipe();}
 void renderRecipe(){
  if(activeRecipe==null){render();return;}
  JSONObject r=activeRecipe;
  root=col();root.setBackgroundColor(CREAM);applyInsets(root);setContentView(root);root.requestApplyInsets();
  LinearLayout header=row();header.setPadding(dp(16),dp(10),dp(16),dp(10));
  header.addView(action("‹",false,()->{if(cooking){cooking=false;renderRecipe();}else render();}),new LinearLayout.LayoutParams(dp(46),dp(46)));
  TextView page=text(cooking?"Gătim împreună":"Rețetă",19,DARK,true);page.setGravity(Gravity.CENTER);header.addView(page,new LinearLayout.LayoutParams(0,-2,1));
  String id=r.optString("id");TextView heart=action(favorites.contains(id)?"♥":"♡",false,()->{if(!favorites.add(id))favorites.remove(id);save();renderRecipe();});header.addView(heart,new LinearLayout.LayoutParams(dp(46),dp(46)));root.addView(header);
  ScrollView sc=new ScrollView(this);sc.setFillViewport(true);LinearLayout l=col();l.setPadding(dp(16),dp(2),dp(16),dp(18));sc.addView(l);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  l.addView(photo(r,-1,cooking?170:270));gap(l,8);photoCredit(l,r);gap(l,12);
  l.addView(text(cuisineName(r.optString("cuisine"))+"   •   "+mealName(r.optString("meal")),13,GREEN,true));gap(l,5);
  bigTitle(l,r.optString("title"));LinearLayout meta=row();for(String x:new String[]{r.optInt("minutes")+" min",people+" porții","Rețetă draft"}){TextView t=text(x,12,DARK,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(4),dp(9),dp(4),dp(9));t.setBackground(bg(SOFT,11,false));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,dp(5),0);meta.addView(t,p);}l.addView(meta);gap(l,17);
  if(cooking){
   ArrayList<String> steps=stepsOf(r);cookIndex=Math.max(0,Math.min(cookIndex,steps.size()-1));
   LinearLayout step=card(l);step.addView(text("PASUL "+(cookIndex+1)+" DIN "+steps.size(),13,GREEN,true));gap(step,12);step.addView(text(steps.get(cookIndex),22,DARK,true));gap(step,15);note(step,"Respectă instrucțiunile de siguranță alimentară și verifică etichetele produselor.");
   if(cookIndex>0)button(l,"← Pasul anterior",false,()->{cookIndex--;renderRecipe();});
   bottomRecipeButton(cookIndex+1<steps.size()?"Următorul pas  →":"Gata, am terminat!",()->{if(cookIndex+1<steps.size()){cookIndex++;renderRecipe();}else{cooking=false;detailTab=1;renderRecipe();}});
   return;
  }
  LinearLayout tabsRow=row();String[] labels={"Ingrediente","Pași","Nutriție"};
  for(int n=0;n<labels.length;n++){final int ix=n;LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(0,0,dp(4),0);tabsRow.addView(action(labels[n],detailTab==n,()->{detailTab=ix;renderRecipe();}),p);}l.addView(tabsRow);gap(l,17);
  if(detailTab==0){
   title(l,"Ingrediente");LinearLayout serv=row();serv.addView(text("Cantități pentru "+people+" persoane",14,MUTED,false),new LinearLayout.LayoutParams(0,-2,1));serv.addView(action("−",false,()->{people=Math.max(1,people-1);save();generate();renderRecipe();}),new LinearLayout.LayoutParams(dp(42),-2));gapHorizontal(serv,5);serv.addView(action("+",false,()->{people=Math.min(12,people+1);save();generate();renderRecipe();}),new LinearLayout.LayoutParams(dp(42),-2));l.addView(serv);gap(l,10);
   LinearLayout list=card(l);JSONArray arr=r.optJSONArray("ingredients");if(arr!=null)for(int i=0;i<arr.length();i++){JSONObject link=arr.optJSONObject(i),x=ingredients.get(link.optString("id"));if(x==null)continue;double q=link.optDouble("quantity")*people/Math.max(1,r.optInt("servings",2));LinearLayout rowItem=row();rowItem.setPadding(0,dp(10),0,dp(10));TextView marker=text("•",20,GREEN,true);rowItem.addView(marker,new LinearLayout.LayoutParams(dp(18),-2));rowItem.addView(text(x.optString("name"),16,DARK,true),new LinearLayout.LayoutParams(0,-2,1));rowItem.addView(text(quantity(q)+" "+x.optString("unit"),15,GREEN,true));list.addView(rowItem);if(i+1<arr.length())line(list);}
   note(l,"Cantități orientative. Verifică ingredientele și alergenii de pe ambalaje.");
  }else if(detailTab==1){
   title(l,"Mod de preparare");int i=1;for(String step:stepsOf(r)){LinearLayout c=card(l);c.addView(text("PASUL "+(i++),12,GREEN,true));gap(c,7);c.addView(text(step,16,DARK,false));}
  }else{
   title(l,"Valori nutriționale");LinearLayout c=card(l);c.addView(text("În curs de verificare",18,DARK,true));gap(c,8);note(c,"Caloriile, proteinele, carbohidrații și grăsimile vor fi afișate numai după validarea datelor și a gramajelor.");}
  bottomRecipeButton("▶  Începe să gătești",()->{cooking=true;cookIndex=0;renderRecipe();});
 }
 void gapHorizontal(LinearLayout r,int n){r.addView(new View(this),new LinearLayout.LayoutParams(dp(n),1));}
 ArrayList<String> stepsOf(JSONObject r){ArrayList<String> steps=new ArrayList<>();for(String st:r.optString("steps").split("(?<=\\.)\\s+")){if(!st.trim().isEmpty())steps.add(st.trim());}if(steps.isEmpty())steps.add("Instrucțiunile sunt în pregătire.");return steps;}
 void bottomRecipeButton(String label,Runnable cb){LinearLayout footer=col();footer.setPadding(dp(16),dp(10),dp(16),dp(13));footer.setBackgroundColor(WHITE);line(root);footer.addView(action(label,true,cb),new LinearLayout.LayoutParams(-1,-2));root.addView(footer);}
 String quantity(double n){return String.format(Locale.forLanguageTag("ro-RO"),n==Math.rint(n)?"%.0f":"%.1f",n);}
 String money(long bani){return String.format(Locale.forLanguageTag("ro-RO"),"%.2f lei",bani/100.0);}
 void chooseStore(){String[] a=stores.toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Alege supermarketul").setSingleChoiceItems(a,store,(d,w)->{store=w;demo=false;save();generate();d.dismiss();render();}).setNegativeButton("Anulează",null).show();}
 void chooseNumber(String heading,int current,int max,java.util.function.IntConsumer done){NumberPicker p=new NumberPicker(this);p.setMinValue(1);p.setMaxValue(max);p.setValue(current);new AlertDialog.Builder(this).setTitle(heading).setView(p).setPositiveButton("Aplică",(d,w)->{done.accept(p.getValue());save();generate();render();}).setNegativeButton("Anulează",null).show();}
 void chooseBudget(){EditText v=new EditText(this);v.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);v.setText(String.valueOf(budget));new AlertDialog.Builder(this).setTitle("Buget total în lei").setView(v).setPositiveButton("Aplică",(d,w)->{try{budget=Math.max(1,Math.min(100000,Integer.parseInt(v.getText().toString())));save();generate();render();}catch(NumberFormatException e){Toast.makeText(this,"Buget invalid",Toast.LENGTH_SHORT).show();}}).setNegativeButton("Anulează",null).show();}
 void menu(){
  bigTitle(body,"Planul tău de mese");subtitle(body,stores.get(store)+" • "+people+" persoane • "+days+" zile");
  LinearLayout c=card(body);c.addView(text("Bugetul tău: "+budget+" lei",20,GREEN,true));gap(c,8);
  Switch sw=new Switch(this);sw.setText("Simulare de prețuri fictive");sw.setTextColor(DARK);sw.setChecked(demo);c.addView(sw);sw.setOnCheckedChangeListener((b,v)->{demo=v;save();generate();render();});gap(c,8);
  note(c,demo?"Coș simulat: "+money(cost(aggregate(plan)))+" · prețuri fictive.":"Cost real indisponibil. Nu putem valida bugetul la magazin.");
  button(c,"Generează alt meniu",true,()->{revision++;generate();render();});button(c,"Schimbă magazinul, bugetul și preferințele",false,this::restartSetup);
  showDay(body);button(body,"Vezi lista de cumpărături",true,()->switchTab(3));
 }
 void generate(){
  plan.clear();checked.clear();planSlots=new String[days*mealKeys.length];Set<String> used=new HashSet<>();
  for(int k=0;k<planSlots.length;k++){String meal=mealKeys[k%mealKeys.length];ArrayList<String> cand=new ArrayList<>();for(JSONObject r:recipes.values()){String id=r.optString("id");if(mealFits(r,meal)&&cuisineAllowed(r)&&!skipped.contains(id))cand.add(id);}
   if(cand.isEmpty())continue;Collections.rotate(cand,-Math.floorMod(revision+k/mealKeys.length,cand.size()));
   cand.sort(Comparator.comparing((String id)->used.contains(id)).thenComparing(id->!liked.contains(id)).thenComparing(id->!photoCredits.has(id)));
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
  title(body,"Preferințe");button(body,"Refă configurarea",false,this::restartSetup);button(body,"Alege bucătăriile",false,this::chooseCuisines);button(body,"Rețetele favorite ("+favorites.size()+")",false,()->{onlyFavorites=true;query="";switchTab(1);});
  note(body,"Catalog local: "+recipes.size()+" rețete, "+ingredients.size()+" ingrediente. Nu sunt colectate date personale în acest prototip. Rețetele sunt redactate pentru proiect și necesită verificare.");
 }
 @Override public void onBackPressed(){if(activeRecipe!=null){if(cooking){cooking=false;renderRecipe();}else render();return;}if(!setupDone&&onboarding>0){onboarding--;renderSetup();}else if(tab!=0)switchTab(0);else super.onBackPressed();}
}
