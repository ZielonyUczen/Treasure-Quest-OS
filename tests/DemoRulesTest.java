package pl.treasurequest.player;
public class DemoRulesTest {
 static void ok(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){ok(DemoRules.next(0,false,true)==0);ok(DemoRules.next(0,true,false)==0);ok(DemoRules.next(0,true,true)==1);ok(DemoRules.next(2,true,true)==3);ok(DemoRules.next(3,true,true)==4);ok(DemoRules.next(4,true,true)==4);ok(DemoRules.matches("  ZŁOTY   KLUCZ ","złoty klucz"));ok(!DemoRules.matches("",""));ok(DemoRules.point(640,172));ok(!DemoRules.point(-1,0));ok(!DemoRules.point(Double.NaN,0));ok(!DemoRules.point(0,173));System.out.println("DemoRules: 12 checks passed");}
}
