package pl.treasurequest.player;
public final class GameHudStateTest {
 static void ok(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  ok(GameHudState.phase(false,0,false,"text",false)==GameHudState.Phase.EMPTY);
  ok(GameHudState.phase(true,0,false,"qr_item",true)==GameHudState.Phase.NAVIGATE);
  ok(GameHudState.phase(true,1,true,"qr_clue",false)==GameHudState.Phase.SEARCH);
  ok(GameHudState.phase(true,1,true,"qr_clue",true)==GameHudState.Phase.SOLVE);
  ok(GameHudState.phase(true,2,true,"qr_item",true)==GameHudState.Phase.COLLECT);
  ok(GameHudState.phase(true,0,true,"text",false)==GameHudState.Phase.SOLVE);
  ok(GameHudState.phase(true,3,true,"final",false)==GameHudState.Phase.TREASURE);
  ok(GameHudState.phase(true,4,false,"final",false)==GameHudState.Phase.COMPLETE);
  ok(GameHudState.phase(true,0,true,"unknown",false)==GameHudState.Phase.NAVIGATE);
  ok(GameHudState.keys(-1)==0&&GameHudState.keys(4)==3&&GameHudState.keys(2)==2);
  ok(GameHudState.direction(0).equals("N")&&GameHudState.direction(90).equals("E")&&GameHudState.direction(359).equals("N"));
  ok(GameHudState.direction(-1).equals("—")&&GameHudState.direction(Double.NaN).equals("—"));
  ok(!GameHudState.usableFix(51,0,10,1000,6001));
  ok(GameHudState.usableFix(51,0,10,1000,6000));
  ok(!GameHudState.usableFix(91,0,10,1000,1000));
  ok(!GameHudState.usableFix(51,0,36,1000,1000));
  ok(!GameHudState.usableFix(51,0,10,1001,1000));
  ok(GameHudState.earnedKeys(false,4)==0);
  ok(GameHudState.earnedKeys(true,5)==0);
  ok(GameHudState.earnedKeys(true,-1)==0);
  ok(GameHudState.earnedKeys(true,4)==3);
  ok(GameHudState.earnedKeys(true,2)==2);
  System.out.println("GameHudState: 22 checks passed");
 }
}
