package pl.treasurequest.player;

/** Original 8x8 repeating texture masks; small contrast variations preserve legibility. */
final class PixelMaterial {
 enum Kind { WOOD, STONE, GRASS }
 private PixelMaterial(){}
 static Kind forTheme(QuestTheme t){
  switch(t){case PIRATE:case ADVENTURE:return Kind.WOOD;case EXPLORER:return Kind.GRASS;default:return Kind.STONE;}
 }
 static int shade(Kind k,int x,int y){
  int a=x&7,b=y&7;
  switch(k){
   case WOOD:return b==0||b==4?-1:(b==1||b==5?1:((a+3*b)%7==0?1:0));
   case STONE:return b==0||b==4||((a+(b<4?0:4))&7)==0?-1:((a+2*b)%5==0?1:0);
   case GRASS:return ((a*5+b*3+a*b)&7)==0?-1:((a*3+b*5)&7)==1?1:0;
   default:throw new AssertionError(k);
  }
 }
}
