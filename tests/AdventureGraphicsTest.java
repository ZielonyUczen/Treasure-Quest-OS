package pl.treasurequest.player;
public final class AdventureGraphicsTest {
 private static void ok(boolean b){if(!b)throw new AssertionError();}
 private static void near(float a,float b){ok(Math.abs(a-b)<.001f);}
 public static void main(String[] args){
  for(QuestTheme t:QuestTheme.values()){
   ok(AdventureGraphics.color(t,AdventureGraphics.Role.BACKGROUND)==t.background);
   ok(AdventureGraphics.color(t,AdventureGraphics.Role.TREASURE)==t.gold);
   ok(AdventureGraphics.color(t,AdventureGraphics.Role.OUTLINE)==t.grid);
   ok(QuestTheme.contrast(AdventureGraphics.ink(t.accent),t.accent)>=4.5);
   ok(QuestTheme.contrast(AdventureGraphics.ink(t.gold),t.gold)>=4.5);
  }
  for(int[] size:new int[][]{{640,172},{360,150},{172,640},{1,1},{1024,1024}}){
   AdventureGraphics.Frame f=AdventureGraphics.fit(size[0],size[1],320,160);
   ok(f.width>0&&f.height>0&&f.x>=0&&f.y>=0);
   ok(f.x+f.width<=size[0]+.001f&&f.y+f.height<=size[1]+.001f);
   near(f.width/f.height,2);near(f.x+f.width/2,size[0]/2f);near(f.y+f.height/2,size[1]/2f);
   near(f.px(1),f.x+f.width);near(f.py(1),f.y+f.height);
  }
  ok(!AdventureGraphics.fit(0,10,320,160).valid());ok(!AdventureGraphics.fit(10,10,0,160).valid());ok(!AdventureGraphics.fit(Float.NaN,10,320,160).valid());
  ok(AdventureGraphics.blend(0xff000000,0xffffffff,0)==0xff000000);ok(AdventureGraphics.blend(0xff000000,0xffffffff,1)==0xffffffff);ok(AdventureGraphics.blend(0xff000000,0xffffffff,.5f)==0xff808080);ok(AdventureGraphics.blend(0xff000000,0xffffffff,-1)==0xff000000);ok(AdventureGraphics.blend(0xff000000,0xffffffff,Float.NaN)==0xff000000);
  System.out.println("AdventureGraphics: 6 palettes, 5 aspect ratios, invalid dimensions and blend checks passed");
 }
}
