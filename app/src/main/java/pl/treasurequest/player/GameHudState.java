package pl.treasurequest.player;
/** Read-only projection of adventure state. Never authorizes a mission. */
final class GameHudState {
 enum Phase { EMPTY,NAVIGATE,SEARCH,SOLVE,COLLECT,TREASURE,COMPLETE }
 private GameHudState(){}
 static boolean validStage(int stage){return stage>=0&&stage<=4;}
 static Phase phase(boolean pack,int stage,boolean arrived,String kind,boolean found){
  if(!pack||!validStage(stage))return Phase.EMPTY;
  if(stage==4)return Phase.COMPLETE;
  if(!arrived)return Phase.NAVIGATE;
  if(stage==3)return Phase.TREASURE;
  if("text".equals(kind))return Phase.SOLVE;
  if("qr_clue".equals(kind))return found?Phase.SOLVE:Phase.SEARCH;
  if("qr_item".equals(kind))return found?Phase.COLLECT:Phase.SEARCH;
  return Phase.NAVIGATE;
 }
 static int keys(int stage){return validStage(stage)?Math.min(stage,3):0;}
 static int earnedKeys(boolean pack,int stage){return pack&&validStage(stage)?keys(stage):0;}
 static String heading(Phase phase){
  if(phase==null)return "DZIENNIK MISJI";
  switch(phase){
   case SEARCH:return "POSZUKIWANIE";
   case COLLECT:return "PRZEDMIOT ODNALEZIONY";
   case TREASURE:return "SKRZYNIA SKARBÓW";
   case COMPLETE:return "WYPRAWA UKOŃCZONA";
   case SOLVE:return "ROZWIĄZANIE ZADANIA";
   default:return "DZIENNIK MISJI";
  }
 }
 static String keysLabel(int stage){return "Klucz "+keys(stage)+"/3";}
 static String fragmentLabel(int index){return "Fragment "+(index+1);}
 static String gpsLine(boolean fix,boolean arrived,boolean finished){
  if(finished)return "Wyprawa zakończona";
  if(!fix)return "Brak świeżego pomiaru GPS";
  return arrived?"Jesteś w obszarze zadania":"Podążaj do celu";
 }
 /** Single projection path: engine + current mission type, never a local counter. */
 static Phase project(boolean pack,AdventureEngine engine,String missionType,long now){
  if(engine==null)return Phase.EMPTY;
  String type=engine.finished()?"final":missionType;
  return phase(pack,engine.stage(),engine.arrived(now),type,engine.found(type,now));
 }
 static String direction(double bearing){
  if(!Double.isFinite(bearing)||bearing<0||bearing>=360)return "—";
  return new String[]{"N","NE","E","SE","S","SW","W","NW"}[(int)Math.floor((bearing+22.5)/45)%8];
 }
 static boolean usableFix(double lat,double lon,double accuracy,long fix,long now){
  return Double.isFinite(lat)&&Double.isFinite(lon)&&Math.abs(lat)<=90&&Math.abs(lon)<=180&&Double.isFinite(accuracy)&&accuracy>0&&accuracy<=35&&fix>=0&&now>=fix&&now-fix<=5000;
 }
}