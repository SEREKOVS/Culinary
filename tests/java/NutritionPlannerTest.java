package ro.culinary.app;
public class NutritionPlannerTest {
 static void check(boolean yes,String msg){if(!yes)throw new AssertionError(msg);}
 static NutritionPlanner.Day day(double kcal,double protein){NutritionPlanner.Day d=new NutritionPlanner.Day();for(int i=0;i<4;i++)d.add(new double[]{kcal/4,protein/4,50,10},true);return d;}
 public static void main(String[] args){
  NutritionPlanner.Day a=day(2000,110);
  check(a.isComplete(),"four known meals");check(a.known[0]==2000&&a.known[1]==110&&a.known[2]==200&&a.known[3]==40,"totals");
  NutritionPlanner.Day b=day(1600,70);
  check(NutritionPlanner.loss(a,2000,110)<NutritionPlanner.loss(b,2000,110),"closer targets");
  NutritionPlanner.Day c=new NutritionPlanner.Day();c.add(new double[]{500,20,50,10},true);c.add(null,true);c.add(new double[]{Double.NaN,20,50,10},true);c.add(null,false);
  check(c.planned==3&&c.complete==1&&!c.isComplete(),"missing/invalid data");check(c.known[0]==500,"partial only");
  check(NutritionPlanner.loss(c,2000,110)>NutritionPlanner.loss(a,2000,110),"prefer complete days");
  check(NutritionPlanner.loss(a,0,0)==0,"optional targets");
  check(NutritionPlanner.loss(day(2000,125),2000,110)==0,"protein target is minimum");
  NutritionPlanner.Day three=new NutritionPlanner.Day(3);for(int i=0;i<3;i++)three.add(new double[]{600,30,50,10},true);
  check(three.isComplete()&&three.known[0]==1800,"three known meals");
  check(NutritionPlanner.loss(three,1800,90)==0,"three meal targets");
  NutritionPlanner.Day missing=new NutritionPlanner.Day(3);missing.add(new double[]{600,30,50,10},true);missing.add(null,true);
  check(!missing.isComplete()&&NutritionPlanner.loss(missing,0,0)==1320,"three meal missing data");
  System.out.println("NutritionPlanner: all checks passed");
 }
}
