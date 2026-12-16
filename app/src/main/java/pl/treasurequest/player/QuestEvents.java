package pl.treasurequest.player;
final class QuestEvents {
 enum Event { START, ARRIVAL, WRONG, KEY, FINAL }
 private QuestEvents(){}
 static Event progress(int before,int after){if(before<0||after>4||after<=before)return null;return after==4?Event.FINAL:Event.KEY;}
 static String title(Event e,int stage){
  switch(e){case START:return "Przygoda rozpoczyna się";case ARRIVAL:return "Punkt odnaleziony";case WRONG:return "Spróbuj ponownie";case KEY:return "Fragment klucza "+Math.min(3,stage)+"/3";case FINAL:return "Skarb zdobyty!";default:throw new AssertionError();}
 }
 static String narration(Event e,int stage){
  switch(e){case START:return "Witajcie, poszukiwacze przygód! Odszukajcie trzy fragmenty klucza.";case ARRIVAL:return "Brawo! Punkt odnaleziony.";case WRONG:return "Spróbuj jeszcze raz. Możesz skorzystać z podpowiedzi.";case KEY:return stage==3?"Wszystkie fragmenty klucza zdobyte! Czas odnaleźć skarb.":"Brawo! Zdobyto fragment klucza numer "+stage+". Czas na kolejną misję.";case FINAL:return "Gratulacje, poszukiwacze! Skarb jest wasz. Przygoda zakończona!";default:throw new AssertionError();}
 }
}
