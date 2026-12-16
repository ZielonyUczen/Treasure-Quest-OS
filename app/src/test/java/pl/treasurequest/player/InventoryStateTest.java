package pl.treasurequest.player;

import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.*;

/** Inventory is derived from the engine stage; no local counters, no chest authority. */
public class InventoryStateTest {
 private static JSONObject pack() throws Exception {
  String[][] words={{"Zagadka","stół","Hint"},{"Znajdź mapę","3","Hint"},{"Odszukaj klucz","klucz","Hint"}};
  String[] types={"qr_clue","qr_clue","qr_item"};
  String[] clues={"Mapa","Złoty klucz","Skrzynia"};
  String[] tokens={"TQITEM:0123456789abcdef0123456789abcdef","TQITEM:11111111111111111111111111111111","TQITEM:fedcba9876543210fedcba9876543210"};
  return StudioDraft.build(StudioDraft.template(QuestTheme.PIRATE,true),"Test ekwipunku",QuestTheme.PIRATE,"Łatwy","Fabuła",false,words,types,clues,tokens,
   new double[][]{{51.50,-.1},{51.501,-.1},{51.502,-.1},{51.503,-.1},{51.504,-.1}});
 }

 @Test public void noPackShowsEmptyState() throws Exception {
  assertFalse(InventoryState.valid(null,0));
  assertEquals(0,InventoryState.earnedKeys(null,0));
  assertEquals(3,InventoryState.entries(null,0).length);
  for(InventoryState.Entry e:InventoryState.entries(null,0))assertFalse(e.earned);
  assertEquals("Wybierz przygodę, aby zdobywać skarby.",InventoryState.message(null,0));
 }

 @Test public void stageZeroHasNoFragments() throws Exception {
  JSONObject p=pack();
  assertTrue(InventoryState.valid(p,0));
  assertEquals(0,InventoryState.earnedKeys(p,0));
  assertEquals("Zdobądź wszystkie fragmenty, aby dotrzeć do finału.",InventoryState.message(p,0));
  for(InventoryState.Entry e:InventoryState.entries(p,0))assertFalse(e.earned);
 }

 @Test public void firstFragmentEarnedWithClue() throws Exception {
  JSONObject p=pack();
  InventoryState.Entry[] entries=InventoryState.entries(p,1);
  assertEquals(1,InventoryState.earnedKeys(p,1));
  assertTrue(entries[0].earned);
  assertEquals("Mapa",entries[0].clue);
  assertFalse(entries[1].earned);
  assertFalse(entries[2].earned);
  assertEquals("Zdobądź wszystkie fragmenty, aby dotrzeć do finału.",InventoryState.message(p,1));
 }

 @Test public void secondFragmentEarnedWithClue() throws Exception {
  JSONObject p=pack();
  InventoryState.Entry[] entries=InventoryState.entries(p,2);
  assertEquals(2,InventoryState.earnedKeys(p,2));
  assertTrue(entries[0].earned&&entries[1].earned);
  assertEquals("Złoty klucz",entries[1].clue);
  assertFalse(entries[2].earned);
 }

 @Test public void thirdStageHasAllKeysAndTreasureHint() throws Exception {
  JSONObject p=pack();
  assertEquals(3,InventoryState.earnedKeys(p,3));
  assertFalse(InventoryState.complete(p,3));
  for(InventoryState.Entry e:InventoryState.entries(p,3))assertTrue(e.earned);
  assertEquals("Wszystkie klucze zebrane. Odszukaj skrzynię.",InventoryState.message(p,3));
 }

 @Test public void completedStageShowsVirtualChest() throws Exception {
  JSONObject p=pack();
  assertTrue(InventoryState.complete(p,4));
  assertEquals(3,InventoryState.earnedKeys(p,4));
  for(InventoryState.Entry e:InventoryState.entries(p,4))assertTrue(e.earned);
  assertEquals("Wirtualny skarb zdobyty!",InventoryState.message(p,4));
 }

 @Test public void invalidStagesAreRejected() throws Exception {
  JSONObject p=pack();
  assertFalse(InventoryState.valid(p,-1));
  assertFalse(InventoryState.valid(p,5));
  assertEquals(0,InventoryState.earnedKeys(p,-1));
  assertEquals(0,InventoryState.earnedKeys(p,5));
  assertEquals("Nieprawidłowy postęp gry.",InventoryState.message(p,-1));
  assertEquals("Nieprawidłowy postęp gry.",InventoryState.message(p,5));
  for(InventoryState.Entry e:InventoryState.entries(p,5))assertFalse(e.earned);
 }

 @Test public void truncatedPackIsInvalid() throws Exception {
  JSONObject p=pack();
  p.getJSONArray("missions").remove(2);
  assertFalse(InventoryState.valid(p,4));
  assertEquals(0,InventoryState.earnedKeys(p,4));
  assertEquals("Nieprawidłowy postęp gry.",InventoryState.message(p,4));
 }

 @Test public void nonArrayMissionsIsInvalid() throws Exception {
  JSONObject p=pack();
  p.put("missions","nie-missions");
  assertFalse(InventoryState.valid(p,2));
  assertEquals("Nieprawidłowy postęp gry.",InventoryState.message(p,2));
 }

 @Test public void nonObjectMissionIsInvalid() throws Exception {
  JSONObject p=pack();
  p.getJSONArray("missions").put(1,"tekst");
  assertFalse(InventoryState.valid(p,2));
  assertEquals(0,InventoryState.earnedKeys(p,2));
 }

 @Test public void emptyClueStillEarnedButHasNoText() throws Exception {
  JSONObject p=pack();
  p.getJSONArray("missions").getJSONObject(0).put("camera_clue","");
  InventoryState.Entry[] entries=InventoryState.entries(p,1);
  assertTrue(entries[0].earned);
  assertEquals("",entries[0].clue);
  assertEquals(1,InventoryState.earnedKeys(p,1));
 }

 @Test public void keysNeverExceedThree() throws Exception {
  JSONObject p=pack();
  for(int stage=0;stage<=4;stage++)assertEquals(Math.min(stage,3),InventoryState.earnedKeys(p,stage));
 }

 @Test public void keysMatchHudAndFragmentCount() throws Exception {
  JSONObject p=pack();
  for(int stage=0;stage<=4;stage++){
   assertEquals(GameHudState.keys(stage),InventoryState.earnedKeys(p,stage));
   assertEquals(InventoryState.FRAGMENTS,InventoryState.entries(p,stage).length);
   int earned=0;
   for(InventoryState.Entry e:InventoryState.entries(p,stage))if(e.earned)earned++;
   assertEquals(Math.min(stage,3),earned);
  }
 }
}