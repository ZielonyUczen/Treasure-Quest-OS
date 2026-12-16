package pl.treasurequest.player;
/** Camera markers are local game clues, not security credentials or physical-lock authorization. */
final class CameraMissionRules {
 static final String CLUE="qr_clue", ITEM="qr_item", TEXT="text";
 private CameraMissionRules(){}
 static boolean type(String s){return TEXT.equals(s)||CLUE.equals(s)||ITEM.equals(s);}
 static boolean token(String s){return s!=null&&s.matches("TQITEM:[A-Za-z0-9_-]{16,64}");}
 static boolean matches(String expected,String actual,boolean arrived,boolean current){
  return arrived&&current&&token(expected)&&expected.equals(actual);
 }
 static boolean canAnswer(String type,boolean found){return TEXT.equals(type)||(CLUE.equals(type)&&found);}
}
