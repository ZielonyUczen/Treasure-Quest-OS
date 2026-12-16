package pl.treasurequest.player;
public class FieldRulesTest {
 static int count;
 static void check(boolean ok){if(!ok)throw new AssertionError("Field test "+(count+1));count++;}
 public static void main(String[] args){
  check(FieldRules.usable(51.5,-0.1,10,5000));
  check(!FieldRules.usable(51.5,-0.1,10.1,5000));
  check(!FieldRules.usable(51.5,-0.1,5,5001));
  check(!FieldRules.usable(51.5,-0.1,5,-1));
  check(!FieldRules.usable(51.5,-0.1,0,100));
  check(!FieldRules.usable(91,-0.1,5,100));
  check(!FieldRules.usable(51.5,-0.1,Double.NaN,100));
  double[][] p={{51.5,-0.1},{51.5008,-0.1},{51.5016,-0.1},{51.5024,-0.1},{51.5032,-0.1}};
  check(FieldRules.separated(p,0,p[0][0],p[0][1]));
  check(!FieldRules.separated(p,1,51.5001,-0.1));
  check(FieldRules.separated(p,1,p[1][0],p[1][1]));
  check(!FieldRules.separated(p,4,p[0][0],p[0][1]));
  check(FieldRules.length(p,1)==0);
  check(FieldRules.length(p,5)>350&&FieldRules.length(p,5)<360);
  System.out.println("PASS: "+count+" field policy assertions");
 }
}
