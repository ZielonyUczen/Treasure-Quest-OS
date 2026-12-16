package pl.treasurequest.player;
import java.util.*;
public final class AdventureSceneTest {
 private static void ok(boolean v,String label){if(!v)throw new AssertionError(label);}
 public static void main(String[] args){
  Set<String> layouts=new HashSet<>();
  for(QuestTheme t:QuestTheme.values()){
   String first=signature(AdventureScene.generate(t,42),true);
   ok(first.equals(signature(AdventureScene.generate(t,42),true)),"determinism "+t);
   ok(!first.equals(signature(AdventureScene.generate(t,43),true)),"seed variation "+t);
   ok(layouts.add(signature(AdventureScene.generate(t,42),false)),"distinct geometry "+t);
   for(long seed:new long[]{0,1,-1,Long.MIN_VALUE,Long.MAX_VALUE,42,43}){
    List<AdventureScene.Shape> scene=AdventureScene.generate(t,seed);
    ok(scene.size()>=12&&scene.size()<=AdventureScene.MAX_SHAPES,"budget "+t);
    for(AdventureScene.Shape s:scene){
     ok((s.color>>>24)==255,"opaque color");
     ok(s.count()>=6&&s.count()%2==0,"polygon vertices");
     for(int i=0;i<s.count();i+=2){ok(Float.isFinite(s.at(i))&&s.at(i)>=0&&s.at(i)<=320,"x bounds");ok(Float.isFinite(s.at(i+1))&&s.at(i+1)>=0&&s.at(i+1)<=160,"y bounds");}
    }
    try{scene.clear();throw new AssertionError("mutable scene");}catch(UnsupportedOperationException expected){}
   }
  }
  System.out.println("AdventureScene: 6 distinct worlds, 42 bounded scenes, determinism and immutable list passed");
 }
 private static String signature(List<AdventureScene.Shape> shapes,boolean color){StringBuilder b=new StringBuilder();for(AdventureScene.Shape s:shapes){if(color)b.append(s.color).append(':');for(int i=0;i<s.count();i++)b.append(s.at(i)).append(',');b.append(';');}return b.toString();}
}
