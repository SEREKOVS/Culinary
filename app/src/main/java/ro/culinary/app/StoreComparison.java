package ro.culinary.app;
import java.util.*;

final class StoreComparison {
 static final class Result {
  final int store,total,known;
  final long checkout;
  Result(int store,int total,int known,long checkout){if(total<0||known<0||known>total||checkout<0)throw new IllegalArgumentException();this.store=store;this.total=total;this.known=known;this.checkout=checkout;}
  boolean complete(){return total>0&&known==total;}
 }
 static List<Result> sort(List<Result> results){
  List<Result> ordered=new ArrayList<>(results);
  ordered.sort(Comparator.comparingInt((Result r)->r.complete()?0:1).thenComparingLong(r->r.complete()?r.checkout:0).thenComparing(Comparator.comparingInt((Result r)->r.known).reversed()).thenComparingInt(r->r.store));
  return ordered;
 }
 static long difference(List<Result> results){
  long min=Long.MAX_VALUE,max=0;int count=0;for(Result r:results)if(r.complete()){min=Math.min(min,r.checkout);max=Math.max(max,r.checkout);count++;}
  return count<2?-1:max-min;
 }
 static int completeCount(List<Result> results){int n=0;for(Result r:results)if(r.complete())n++;return n;}
 static boolean better(boolean candidateStale,String candidateDate,long candidateTotal,boolean bestStale,String bestDate,long bestTotal){
  if(candidateStale!=bestStale)return !candidateStale;
  int date=candidateDate.compareTo(bestDate);
  return date>0||date==0&&candidateTotal<bestTotal;
 }
}
