package ro.culinary.app;
import java.math.BigDecimal;
import java.math.RoundingMode;
public final class BasketMath {
 private BasketMath(){}
 public static final class Line {
  public final long packs,checkoutBani,usedBani;public final double remainder;
  Line(long p,long c,long u,double r){packs=p;checkoutBani=c;usedBani=u;remainder=r;}
 }
 public static Line calculate(double need,double pack,long bani){
  if(!Double.isFinite(need)||!Double.isFinite(pack)||need<=0||pack<=0||bani<=0||bani>100000000||need/pack>1000000)throw new IllegalArgumentException("Invalid price or quantity");
  BigDecimal n=BigDecimal.valueOf(need),p=BigDecimal.valueOf(pack),price=BigDecimal.valueOf(bani);
  // Normalize tiny floating point noise from recipe scaling.
  BigDecimal ratio=n.divide(p,9,RoundingMode.HALF_UP);
  long count=ratio.setScale(0,RoundingMode.CEILING).longValueExact();
  count=Math.max(1,count);
  long total=Math.multiplyExact(count,bani),used=ratio.multiply(price).setScale(0,RoundingMode.HALF_UP).longValueExact();
  return new Line(count,total,Math.min(total,used),Math.max(0,count*pack-need));
 }
}
