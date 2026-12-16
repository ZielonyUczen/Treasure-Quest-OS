package pl.treasurequest.player;
import java.util.HashSet;
public final class PixelIconsTest {
 private static void ok(boolean value){if(!value)throw new AssertionError("pixel icon");}
 public static void main(String[] args){
  HashSet<Long> masks=new HashSet<>();
  for(PixelIcons.Icon icon:PixelIcons.Icon.values()){
   long mask=0;int count=0;
   for(int y=0;y<8;y++)for(int x=0;x<8;x++)if(icon.at(x,y)){mask|=1L<<(y*8+x);count++;}
   ok(count>0&&count<64);ok(masks.add(mask));
   ok(!icon.at(-1,0)&&!icon.at(8,0)&&!icon.at(0,-1)&&!icon.at(0,8));
  }
  ok(masks.size()==13);
  ok(PixelIcons.Icon.KEY.at(1,0)&&!PixelIcons.Icon.KEY.at(0,0));
  System.out.println("PASS: thirteen unique pixel icons and bounds");
 }
}
