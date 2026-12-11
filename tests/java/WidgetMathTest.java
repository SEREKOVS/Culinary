package ro.culinary.app;
import java.util.*;
public class WidgetMathTest {
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 static long at(int year,int month,int day,int hour){Calendar c=Calendar.getInstance();c.clear();c.set(year,month,day,hour,0);return c.getTimeInMillis();}
 public static void main(String[] args){TimeZone.setDefault(TimeZone.getTimeZone("Europe/Bucharest"));long start=at(2026,Calendar.DECEMBER,11,17);check(WidgetMath.dayIndex(start,at(2026,Calendar.DECEMBER,11,1),7)==0,"calendar day ignores time");check(WidgetMath.dayIndex(start,at(2026,Calendar.DECEMBER,12,1),7)==1,"next day");check(WidgetMath.dayIndex(start,at(2026,Calendar.DECEMBER,18,1),7)==-1,"expired plan");check(WidgetMath.dayIndex(start,at(2026,Calendar.DECEMBER,10,1),7)==-1,"future plan");check(WidgetMath.dayIndex(at(2026,Calendar.DECEMBER,31,20),at(2027,Calendar.JANUARY,1,8),2)==1,"year rollover");check(WidgetMath.slot(1,2,3,6)==5&&WidgetMath.slot(1,3,3,6)==-1,"three meals");check(WidgetMath.slot(1,3,4,8)==7&&WidgetMath.slot(2,0,4,8)==-1,"four meals");Calendar n=Calendar.getInstance();n.setTimeInMillis(WidgetMath.nextMidnight(start));check(n.get(Calendar.DAY_OF_MONTH)==12&&n.get(Calendar.HOUR_OF_DAY)==0&&n.get(Calendar.MINUTE)==1,"midnight update");System.out.println("WidgetMath: all checks passed");}
}
