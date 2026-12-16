package pl.treasurequest.player;
public final class CameraMissionRulesTest {
 static void ok(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  String k="TQITEM:0123456789abcdef";
  ok(CameraMissionRules.type("text"));ok(CameraMissionRules.type("qr_clue"));ok(CameraMissionRules.type("qr_item"));ok(!CameraMissionRules.type("unknown"));
  ok(CameraMissionRules.token(k));ok(!CameraMissionRules.token("TQ6:0123456789abcdef"));ok(!CameraMissionRules.token("TQITEM:short"));
  ok(CameraMissionRules.matches(k,k,true,true));ok(!CameraMissionRules.matches(k,k,false,true));ok(!CameraMissionRules.matches(k,k,true,false));ok(!CameraMissionRules.matches(k,k+"x",true,true));ok(!CameraMissionRules.matches(k,null,true,true));
  ok(CameraMissionRules.canAnswer("text",false));ok(!CameraMissionRules.canAnswer("qr_clue",false));ok(CameraMissionRules.canAnswer("qr_clue",true));ok(!CameraMissionRules.canAnswer("qr_item",true));
  System.out.println("CameraMissionRules: 16 checks passed");
 }
}
