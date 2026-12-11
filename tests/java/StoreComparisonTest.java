package ro.culinary.app;
import java.util.*;
public class StoreComparisonTest {
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 public static void main(String[] args){
  List<StoreComparison.Result> raw=Arrays.asList(new StoreComparison.Result(0,4,2,100),new StoreComparison.Result(1,4,4,500),new StoreComparison.Result(2,4,4,450),new StoreComparison.Result(3,4,0,0),new StoreComparison.Result(4,4,3,200));
  List<StoreComparison.Result> sorted=StoreComparison.sort(raw);
  check(sorted.get(0).store==2&&sorted.get(1).store==1,"only complete baskets ranked by cost");
  check(sorted.get(2).store==4&&sorted.get(3).store==0&&sorted.get(4).store==3,"partial coverage sorted, not by subtotal");
  check(StoreComparison.difference(raw)==50,"difference complete baskets only");
  check(StoreComparison.difference(Collections.singletonList(raw.get(1)))==-1,"one basket not comparable");
  check(StoreComparison.difference(Arrays.asList(raw.get(0),raw.get(3)))==-1,"no complete baskets");
  check(!new StoreComparison.Result(0,0,0,0).complete(),"empty basket not a comparison");
  check(StoreComparison.better(false,"2026-12-10",900,true,"2026-11-01",200),"recent beats stale");
  check(!StoreComparison.better(true,"2026-11-01",100,false,"2026-12-10",900),"stale price does not beat recent");
  check(StoreComparison.better(false,"2026-12-11",700,false,"2026-12-11",900),"same date lower basket price");
  check(StoreComparison.better(false,"2026-12-11",900,false,"2026-12-10",100),"newer observation first");
  System.out.println("StoreComparison: all checks passed");
 }
}
