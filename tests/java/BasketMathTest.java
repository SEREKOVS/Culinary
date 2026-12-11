package ro.culinary.app;
public class BasketMathTest {
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args){
  BasketMath.Line x=BasketMath.calculate(750,500,439);
  check(x.packs==2&&x.checkoutBani==878&&x.usedBani==659&&x.remainder==250,"whole packs and proportional consumption");
  x=BasketMath.calculate(1000,1000,205);check(x.packs==1&&x.checkoutBani==205&&x.usedBani==205,"exact pack");
  x=BasketMath.calculate(1000.00000000001,1000,205);check(x.packs==1,"floating point noise");
  x=BasketMath.calculate(3,10,1100);check(x.packs==1&&x.usedBani==330,"pieces");
  boolean invalid=false;try{BasketMath.calculate(10,0,500);}catch(IllegalArgumentException ex){invalid=true;}check(invalid,"zero pack rejected");
  System.out.println("BasketMath: all checks passed");
 }
}
