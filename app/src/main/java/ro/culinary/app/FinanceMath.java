package ro.culinary.app;
import java.util.*;
final class FinanceMath {
 static Calendar start(long time,int mode){Calendar c=Calendar.getInstance();c.setTimeInMillis(time);c.set(Calendar.HOUR_OF_DAY,0);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);if(mode==1)c.add(Calendar.DATE,-(c.get(Calendar.DAY_OF_WEEK)+5)%7);if(mode==2)c.set(Calendar.DAY_OF_MONTH,1);return c;}
 static Calendar shift(Calendar start,int mode,int count){Calendar c=(Calendar)start.clone();c.add(mode==2?Calendar.MONTH:Calendar.DATE,mode==1?count*7:count);return c;}
 static boolean contains(long time,long start,long end){return time>=start&&time<end;}
 static final class Total {long cents;int known,unknown;void add(long paid){if(paid<0)unknown++;else{cents=Math.addExact(cents,paid);known++;}}}
 static boolean possibleDuplicate(String storeA,String storeB,String dayA,String dayB,long a,long b){return a>=0&&a==b&&storeA.equals(storeB)&&dayA.equals(dayB);}
}
