package ro.culinary.app;

/** Pure, dependency-free nutrition ranking. Missing values are never treated as zero. */
public final class NutritionPlanner {
 private NutritionPlanner(){}
 public static final class Day {
  public final double[] known = new double[4];
  public int complete, planned;
  public final int expected;
  public Day(){this(4);}
  public Day(int expected){if(expected!=3&&expected!=4)throw new IllegalArgumentException("Expected 3 or 4 meals");this.expected=expected;}
  public void add(double[] n,boolean exists){
   if(!exists)return;planned++;
   if(n==null||n.length!=4)return;
   for(double v:n)if(!Double.isFinite(v)||v<0)return;
   complete++;for(int i=0;i<4;i++)known[i]+=n[i];
  }
  public boolean isComplete(){return planned==expected&&complete==expected;}
 }
 /** Lower score is better. A complete day may be compared with voluntary targets. */
 public static double loss(Day d,int kcal,int protein){
  double loss=(d.expected-d.planned)*1000.0+(d.planned-d.complete)*320.0;
  if(!d.isComplete())return loss;
  if(kcal>0)loss+=Math.min(180,100*Math.abs(d.known[0]-kcal)/kcal);
  if(protein>0)loss+=Math.min(90,65*Math.max(0,protein-d.known[1])/protein);
  return loss;
 }
}
