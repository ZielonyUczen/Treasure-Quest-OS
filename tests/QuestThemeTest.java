package pl.treasurequest.player;
public class QuestThemeTest {
 static int n;
 static void check(boolean b){if(!b)throw new AssertionError("theme "+(n+1));n++;}
 public static void main(String[] args){
  check(QuestTheme.values().length==6);check(QuestTheme.parse(null)==QuestTheme.EXPLORER);check(QuestTheme.parse("unknown")==QuestTheme.EXPLORER);check(QuestTheme.parse(" pirate ")==QuestTheme.PIRATE);
  java.util.Set<Integer> backgrounds=new java.util.HashSet<>();
  for(QuestTheme t:QuestTheme.values()){
   check(QuestTheme.parse(t.title)==t);check(backgrounds.add(t.background));check(QuestTheme.contrast(t.text,t.background)>=4.5);check(QuestTheme.contrast(t.text,t.surface)>=4.5);check(QuestTheme.contrast(t.accent,t.background)>=4.5);check(QuestTheme.contrast(t.gold,t.background)>=4.5);
  }
  System.out.println("PASS: "+n+" theme assertions");
 }
}
