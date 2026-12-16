package pl.treasurequest.player;
public final class AdventureEngineTest {
 private static void ok(boolean b){if(!b)throw new AssertionError();}
 private static void arrive(AdventureEngine e,long t){e.sample(2,5,30,t,t);e.sample(2,5,30,t+2500,t+2500);e.sample(2,5,30,t+5000,t+5000);ok(e.arrived(t+5000));}
 public static void main(String[] args){
  AdventureEngine e=new AdventureEngine();String token="TQITEM:0123456789abcdef";
  ok(e.stage()==0&&!e.finished()&&!e.arrived(0));ok(!e.complete("text",true,0));
  arrive(e,1000);ok(e.keys()==0);ok(!e.complete("text",false,6000));ok(e.complete("text",true,6000));ok(e.stage()==1&&e.keys()==1&&!e.arrived(6000));
  arrive(e,7000);ok(!e.complete("qr_clue",true,12000));ok(e.beginScan("qr_clue",token,12000));e.revokeArrival();
  ok(!e.complete("qr_clue",true,12001));ok(!e.acceptScan("wrong",12001));ok(!e.acceptScan(token,12002));
  arrive(e,13000);ok(e.beginScan("qr_clue",token,18000));e.revokeArrival();ok(e.acceptScan(token,18001));ok(!e.acceptScan(token,18002));ok(e.found("qr_clue",18002));ok(!e.complete("qr_clue",true,18002));
  arrive(e,19000);ok(e.complete("qr_clue",true,24000));ok(e.stage()==2&&!e.found("qr_clue",24000));
  arrive(e,25000);ok(e.beginScan("qr_item",token,30000));e.revokeArrival();ok(!e.acceptScan(token,150001));
  arrive(e,151000);ok(e.beginScan("qr_item",token,156000));e.revokeArrival();ok(e.acceptScan(token,156001));arrive(e,157000);ok(e.complete("qr_item",true,162000));ok(e.stage()==3&&e.keys()==3);
  arrive(e,163000);ok(e.sample(40,5,30,169000,169000).equals("OUTSIDE"));ok(!e.arrived(169000));ok(!e.complete("final",true,169000));
  arrive(e,170000);ok(!e.arrived(180001));ok(!e.complete("final",true,180001));arrive(e,181000);ok(e.complete("final",true,186000));ok(e.finished()&&e.keys()==3);ok(!e.complete("final",true,186001));
  e.restore(1);ok(!e.arrived(187000)&&e.stage()==1);arrive(e,188000);ok(e.beginScan("qr_item",token,193000));e.restore(1);ok(!e.acceptScan(token,193001));ok(!e.sync(0));ok(e.sync(3)&&e.stage()==3);ok(!e.arrived(193002));ok(!e.sync(5));
  e.restore(0);arrive(e,194000);e.sample(2,5,30,203000,203000);ok(!e.arrived(203000));e.restore(99);ok(e.stage()==0);
  System.out.println("AdventureEngine: state, GPS freshness, camera lifecycle and full progression checks passed");
 }
}
