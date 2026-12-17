package pl.treasurequest.player;
public class RouteRulesTest {
 static void check(boolean ok){if(!ok)throw new AssertionError("Route policy");}
 public static void main(String[] args){
  check(RouteRules.usable(51.5,-0.1,12,1000));
  check(RouteRules.usable(51.5,-0.1,35,5000));
  check(!RouteRules.usable(51.5,-0.1,36,1000));
  check(!RouteRules.usable(51.5,-0.1,10,5001));
  check(!RouteRules.usable(51.5,-0.1,10,-1));
  check(!RouteRules.usable(51.5,-0.1,Double.NaN,100));
  check(!RouteRules.usable(91,-0.1,10,100));
  check(RouteRules.url(51.5,-0.1,51.501,-0.12).contains("/routed-foot/route/v1/walking/-0.100000,51.500000;-0.120000,51.501000?"));
  check(!RouteRules.url(51.5,-0.1,51.501,-0.12).contains("/driving/"));
  try{RouteRules.url(91,0,0,0);throw new AssertionError("invalid accepted");}catch(IllegalArgumentException expected){}
  System.out.println("PASS: 10 route policy assertions");
 }
}
