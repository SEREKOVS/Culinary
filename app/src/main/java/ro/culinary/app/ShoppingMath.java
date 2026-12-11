package ro.culinary.app;
final class ShoppingMath {
 private ShoppingMath(){}
 static double quantity(double value){if(!Double.isFinite(value)||value<=0||value>1000000)throw new IllegalArgumentException("Invalid quantity");return value;}
 static double remainingExtra(double extra,double purchased){if(!Double.isFinite(extra)||extra<0)throw new IllegalArgumentException("Invalid extra");quantity(purchased);return Math.max(0,extra-purchased);}
 static double remainingExtra(double extra,double purchased,double planCovered){if(!Double.isFinite(planCovered)||planCovered<0)throw new IllegalArgumentException("Invalid coverage");quantity(purchased);if(!Double.isFinite(extra)||extra<0)throw new IllegalArgumentException("Invalid extra");return Math.max(0,extra-Math.max(0,purchased-planCovered));}
 static long paid(String input){String x=input.trim().replace(',','.');if(x.isEmpty())return -1;long cents=new java.math.BigDecimal(x).movePointRight(2).longValueExact();if(cents<0||cents>100000000)throw new IllegalArgumentException("Invalid paid amount");return cents;}
 static double suggested(double need,double pack,long price){quantity(need);try{return quantity(BasketMath.calculate(need,pack,price).packs*pack);}catch(RuntimeException e){return need;}}
}
