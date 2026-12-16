package pl.treasurequest.player;
public final class GameHudStateTest {
 static int checks;
 static void ok(boolean b){checks++;if(!b)throw new AssertionError();}
 public static void main(String[] args){
  // phase matrix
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

  // valid stages, labels, headings
  ok(!GameHudState.validStage(-1)&&!GameHudState.validStage(5));
  ok(GameHudState.validStage(0)&&GameHudState.validStage(4));
  ok(GameHudState.keys(5)==0);
  ok(GameHudState.keysLabel(0).equals("Klucz 0/3"));
  ok(GameHudState.keysLabel(2).equals("Klucz 2/3"));
  ok(GameHudState.keysLabel(4).equals("Klucz 3/3"));
  ok(GameHudState.fragmentLabel(0).equals("Fragment 1"));
  ok(GameHudState.fragmentLabel(2).equals("Fragment 3"));
  ok(GameHudState.heading(null).equals("DZIENNIK MISJI"));
  ok(GameHudState.heading(GameHudState.Phase.EMPTY).equals("DZIENNIK MISJI"));
  ok(GameHudState.heading(GameHudState.Phase.NAVIGATE).equals("DZIENNIK MISJI"));
  ok(GameHudState.heading(GameHudState.Phase.SEARCH).equals("POSZUKIWANIE"));
  ok(GameHudState.heading(GameHudState.Phase.SOLVE).equals("ROZWIĄZANIE ZADANIA"));
  ok(GameHudState.heading(GameHudState.Phase.COLLECT).equals("PRZEDMIOT ODNALEZIONY"));
  ok(GameHudState.heading(GameHudState.Phase.TREASURE).equals("SKRZYNIA SKARBÓW"));
  ok(GameHudState.heading(GameHudState.Phase.COMPLETE).equals("WYPRAWA UKOŃCZONA"));

  // gps lines
  ok(GameHudState.gpsLine(false,false,false).equals("Brak świeżego pomiaru GPS"));
  ok(GameHudState.gpsLine(true,true,true).equals("Wyprawa zakończona"));
  ok(GameHudState.gpsLine(true,true,false).equals("Jesteś w obszarze zadania"));
  ok(GameHudState.gpsLine(true,false,false).equals("Podążaj do celu"));

  // phase edge cases
  ok(GameHudState.phase(true,5,true,"text",false)==GameHudState.Phase.EMPTY);
  ok(GameHudState.phase(true,-1,true,"text",false)==GameHudState.Phase.EMPTY);
  ok(GameHudState.phase(true,4,true,"text",true)==GameHudState.Phase.COMPLETE);
  ok(GameHudState.phase(true,3,true,"bogus",false)==GameHudState.Phase.TREASURE);
  ok(GameHudState.phase(true,1,true,"bogus",false)==GameHudState.Phase.NAVIGATE);
  ok(GameHudState.phase(true,2,true,"qr_item",false)==GameHudState.Phase.SEARCH);
  ok(GameHudState.phase(true,2,true,"qr_item",true)==GameHudState.Phase.COLLECT);

  // direction boundaries
  ok(GameHudState.direction(22.4999).equals("N"));
  ok(GameHudState.direction(22.5).equals("NE"));
  ok(GameHudState.direction(337.4).equals("NW"));
  ok(GameHudState.direction(337.5).equals("N"));
  ok(GameHudState.direction(360).equals("—"));
  ok(GameHudState.direction(Double.POSITIVE_INFINITY).equals("—"));

  // usableFix edges
  ok(GameHudState.usableFix(51,0,35,1000,6000));
  ok(!GameHudState.usableFix(51,0,35.0001,1000,6000));
  ok(!GameHudState.usableFix(51,0,0,1000,1000));
  ok(!GameHudState.usableFix(51,0,-5,1000,1000));
  ok(!GameHudState.usableFix(51,0,10,-1,1000));
  ok(!GameHudState.usableFix(Double.NaN,0,10,1000,1000));
  ok(!GameHudState.usableFix(51,Double.POSITIVE_INFINITY,10,1000,1000));
  ok(!GameHudState.usableFix(51,0,Double.NaN,1000,1000));
  ok(GameHudState.usableFix(90,180,10,1000,1000));
  ok(!GameHudState.usableFix(90.0001,0,10,1000,1000));
  ok(!GameHudState.usableFix(0,180.0001,10,1000,1000));

  // project: single read-only path from AdventureEngine
  ok(GameHudState.project(true,null,"text",1000)==GameHudState.Phase.EMPTY);
  AdventureEngine e=new AdventureEngine();
  ok(GameHudState.project(true,e,"text",1000)==GameHudState.Phase.NAVIGATE);
  long t=10000;
  for(int i=0;i<3;i++){long at=t+2500L*i;e.sample(0,5,30,at,at);}
  ok(e.arrived(t+5000));
  long a1=t+5000;
  ok(e.arrived(a1+100));
  ok(GameHudState.project(true,e,"text",a1+100)==GameHudState.Phase.SOLVE);
  ok(GameHudState.project(false,e,"text",a1+100)==GameHudState.Phase.EMPTY);
  ok(e.complete("text",true,a1+200));
  long s=a1+3000;
  reArrive(e,s);
  long a2=s+5000;
  ok(GameHudState.project(true,e,"text",a2+100)==GameHudState.Phase.SOLVE);
  String clue="TQITEM:0123456789abcdef0123456789abcdef";
  ok(e.beginScan("qr_clue",clue,a2+200));
  ok(e.acceptScan(clue,a2+201));
  ok(GameHudState.project(true,e,"qr_clue",a2+300)==GameHudState.Phase.SOLVE);
  ok(e.complete("qr_clue",true,a2+400));
  long s2=a2+3000;
  reArrive(e,s2);
  long a3=s2+5000;
  ok(GameHudState.project(true,e,"qr_item",a3+100)==GameHudState.Phase.SEARCH);
  String item="TQITEM:fedcba9876543210fedcba9876543210";
  ok(e.beginScan("qr_item",item,a3+200));
  ok(e.acceptScan(item,a3+201));
  ok(GameHudState.project(true,e,"qr_item",a3+300)==GameHudState.Phase.COLLECT);
  ok(e.complete("qr_item",true,a3+400));
  long s3=a3+3000;
  reArrive(e,s3);
  long a4=s3+5000;
  ok(GameHudState.project(true,e,"qr_item",a4+100)==GameHudState.Phase.TREASURE);
  ok(e.complete("final",true,a4+200));
  ok(GameHudState.project(true,e,"final",a4+300)==GameHudState.Phase.COMPLETE);
  ok(GameHudState.project(false,e,"final",a4+300)==GameHudState.Phase.EMPTY);

  System.out.println("GameHudState: "+checks+" checks passed");
 }

 private static void reArrive(AdventureEngine engine,long t){
  engine.revokeArrival();
  for(int i=0;i<3;i++){long at=t+2500L*i;engine.sample(0,5,30,at,at);}
  ok(engine.arrived(t+5000));
 }
}