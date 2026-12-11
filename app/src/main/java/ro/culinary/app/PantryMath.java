package ro.culinary.app;

import java.util.*;

/** Quantities in catalog units; expiration dates in ISO local calendar days. */
final class PantryMath {
 static final double EPS=0.000001;
 static final class Lot {
  final String id,ingredient,expiry;
  final double quantity;
  Lot(String id,String ingredient,double quantity,String expiry){this.id=id;this.ingredient=ingredient;this.quantity=quantity;this.expiry=expiry;}
 }
 static boolean validDate(String date){
  if(date==null||!date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))return false;
  java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT);f.setLenient(false);
  try{return f.format(f.parse(date)).equals(date);}catch(Exception e){return false;}
 }
 static String today(){return day(new Date());}
 static String day(Date date){return new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(date);}
 static String plusDays(long start,int offset){Calendar c=Calendar.getInstance();c.setTimeInMillis(start);c.add(Calendar.DATE,offset);return day(c.getTime());}
 static boolean usable(Lot l,String date){return Double.isFinite(l.quantity)&&l.quantity>EPS&&(l.expiry.isEmpty()||l.expiry.compareTo(date)>=0);}
 static final class Allocator {
  final List<Lot> lots;
  final Map<String,Double> remaining=new HashMap<>();
  Allocator(List<Lot> input){lots=new ArrayList<>(input);lots.sort(Comparator.comparing((Lot l)->l.expiry.isEmpty()?"9999-12-31":l.expiry).thenComparing(l->l.id));for(Lot l:lots)remaining.put(l.id,l.quantity);}
  double take(String ingredient,double demand,String date){
   double missing=Math.max(0,demand);
   for(Lot l:lots){if(missing<=EPS)break;if(!ingredient.equals(l.ingredient)||!usable(l,date))continue;double available=remaining.getOrDefault(l.id,0.0),used=Math.min(available,missing);remaining.put(l.id,available-used);missing-=used;}
   return missing>EPS?missing:0;
  }
 }
}
