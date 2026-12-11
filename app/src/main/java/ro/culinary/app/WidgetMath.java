package ro.culinary.app;
import java.util.*;
final class WidgetMath {
 private WidgetMath(){}
 static String date(long time){return new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(new Date(time));}
 static int dayIndex(long start,long now,int days){
  if(start<=0||days<1||days>14)return -1;
  Calendar c=Calendar.getInstance();c.setTimeInMillis(start);String today=date(now);
  for(int i=0;i<days;i++){if(date(c.getTimeInMillis()).equals(today))return i;c.add(Calendar.DATE,1);}return -1;
 }
 static int slot(int day,int meal,int meals,int count){if(day<0||(meals!=3&&meals!=4)||meal<0||meal>=meals)return -1;int i=day*meals+meal;return i<count?i:-1;}
 static long nextMidnight(long now){Calendar c=Calendar.getInstance();c.setTimeInMillis(now);c.add(Calendar.DATE,1);c.set(Calendar.HOUR_OF_DAY,0);c.set(Calendar.MINUTE,1);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);return c.getTimeInMillis();}
}
