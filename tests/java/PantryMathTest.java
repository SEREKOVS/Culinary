package ro.culinary.app;
import java.util.*;
public class PantryMathTest {
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 static void equal(double actual,double expected,String message){check(Math.abs(actual-expected)<1e-6,message+": "+actual);}
 public static void main(String[] args){
  check(PantryMath.validDate("2028-02-29"),"valid leap date");
  check(!PantryMath.validDate("2027-02-29")&&!PantryMath.validDate("2026-2-01")&&!PantryMath.validDate("2026-13-01"),"reject invalid date");
  List<PantryMath.Lot> lots=Arrays.asList(
   new PantryMath.Lot("a","rice",300,"2026-12-11"),
   new PantryMath.Lot("b","rice",500,"2026-12-15"),
   new PantryMath.Lot("c","rice",100,"2026-12-10"),
   new PantryMath.Lot("d","eggs",6,""),
   new PantryMath.Lot("e","rice",200,""));
  PantryMath.Allocator a=new PantryMath.Allocator(lots);
  equal(a.take("rice",400,"2026-12-11"),0,"oldest usable first");
  equal(a.remaining.get("a"),0,"first lot used");
  equal(a.remaining.get("b"),400,"second lot partly used");
  equal(a.remaining.get("c"),100,"expired remains unused");
  equal(a.take("rice",500,"2026-12-12"),0,"use remaining and undated lot");
  equal(a.take("rice",200,"2026-12-16"),100,"no double counting");
  equal(a.take("eggs",8,"2026-12-12"),2,"pieces and partial coverage");
  equal(a.take("eggs",1,"2026-12-12"),1,"no duplicate allocation");
  equal(new PantryMath.Allocator(lots).take("rice",600,"2026-12-16"),400,"future expiry excluded");
  equal(new PantryMath.Allocator(lots).take("missing",2,"2026-12-11"),2,"unknown item");
  System.out.println("PantryMath: all checks passed");
 }
}
