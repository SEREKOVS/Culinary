package ro.culinary.app;
public class ShoppingMathTest {
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args){
  check(ShoppingMath.suggested(750,500,500)==1000,"whole purchased packages");
  check(ShoppingMath.suggested(3,10,1100)==10,"pieces in pack");
  check(ShoppingMath.remainingExtra(500,200)==300,"partial extra purchase");
  check(ShoppingMath.remainingExtra(500,800)==0,"extra fulfilled");
  check(ShoppingMath.remainingExtra(200,200,200)==200,"partial planned purchase does not consume extra twice");
  check(ShoppingMath.remainingExtra(200,700,500)==0,"complete purchase covers planned and extra");
  check(ShoppingMath.remainingExtra(200,600,500)==100,"only surplus covers extra");
  check(ShoppingMath.remainingExtra(200,100,0)==100,"unallocated purchased stock covers extra");
  check(ShoppingMath.paid("")==-1&&ShoppingMath.paid("0")==0&&ShoppingMath.paid("12,34")==1234,"unknown and real zero differ");
  boolean invalid=false;try{ShoppingMath.paid("1.234");}catch(RuntimeException e){invalid=true;}check(invalid,"fractional bani rejected");
  invalid=false;try{ShoppingMath.quantity(Double.NaN);}catch(RuntimeException e){invalid=true;}check(invalid,"nonfinite rejected");
  System.out.println("ShoppingMath: all checks passed");
 }
}
