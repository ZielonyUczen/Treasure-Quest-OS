package pl.treasurequest.player;
public final class PixelMaterialTest {
 private static void ok(boolean value){if(!value)throw new AssertionError("pixel texture");}
 public static void main(String[] args){
  for(PixelMaterial.Kind k:PixelMaterial.Kind.values()){
   boolean light=false,dark=false,flat=false;
   for(int y=0;y<8;y++)for(int x=0;x<8;x++){
    int s=PixelMaterial.shade(k,x,y);ok(s>=-1&&s<=1);
    ok(s==PixelMaterial.shade(k,x+8,y-8));
    light|=s==1;dark|=s==-1;flat|=s==0;
   }
   ok(light&&dark&&flat);
  }
  for(QuestTheme t:QuestTheme.values())ok(PixelMaterial.forTheme(t)!=null);
  ok(PixelMaterial.forTheme(QuestTheme.EXPLORER)==PixelMaterial.Kind.GRASS);
  ok(PixelMaterial.forTheme(QuestTheme.PIRATE)==PixelMaterial.Kind.WOOD);
  ok(PixelMaterial.forTheme(QuestTheme.TACTICAL)==PixelMaterial.Kind.STONE);
  System.out.println("PASS: three periodic pixel materials and six theme mappings");
 }
}
