package pl.treasurequest.player;
public class QuestEventsTest {
 static int n;
 static void check(boolean b){if(!b)throw new AssertionError("event "+(n+1));n++;}
 public static void main(String[] args){
  check(QuestEvents.progress(0,1)==QuestEvents.Event.KEY);
  check(QuestEvents.progress(2,3)==QuestEvents.Event.KEY);
  check(QuestEvents.progress(3,4)==QuestEvents.Event.FINAL);
  check(QuestEvents.progress(1,1)==null);
  check(QuestEvents.progress(3,2)==null);
  check(QuestEvents.progress(0,5)==null);
  check(QuestEvents.title(QuestEvents.Event.KEY,2).contains("2/3"));
  check(QuestEvents.narration(QuestEvents.Event.KEY,3).contains("Wszystkie"));
  check(QuestEvents.narration(QuestEvents.Event.FINAL,4).contains("Gratulacje"));
  System.out.println("PASS: "+n+" reward event assertions");
 }
}
