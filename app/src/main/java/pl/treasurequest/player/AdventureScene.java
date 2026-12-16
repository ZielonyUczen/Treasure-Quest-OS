package pl.treasurequest.player;

import java.util.*;
/** Deterministic, bounded, platform-independent artwork in a 320 x 160 coordinate space. */
final class AdventureScene {
 static final int MAX_SHAPES=128;
 static final class Shape {
  final int color;private final float[] xy;
  private Shape(int color,float... xy){this.color=color;this.xy=xy.clone();}
  int count(){return xy.length;}float at(int i){return xy[i];}
 }
 private final List<Shape> shapes=new ArrayList<>();
 private final QuestTheme t;private final Random random;
 private AdventureScene(QuestTheme theme,long seed){t=Objects.requireNonNull(theme);random=new Random(seed^(0x9e3779b97f4a7c15L*(theme.ordinal()+1)));}
 static List<Shape> generate(QuestTheme theme,long seed){AdventureScene b=new AdventureScene(theme,seed);b.build();return Collections.unmodifiableList(b.shapes);}
 private int mix(int a,int b,int percent){float f=percent/100f;int out=0xff000000;for(int s=0;s<=16;s+=8)out|=Math.round(((a>>>s)&255)*(1-f)+((b>>>s)&255)*f)<<s;return out;}
 private void poly(int color,float... xy){if(shapes.size()>=MAX_SHAPES)throw new IllegalStateException("Scene budget");shapes.add(new Shape(color,xy));}
 private void rect(int color,float x,float y,float w,float h){poly(color,x,y,x+w,y,x+w,y+h,x,y+h);}
 private void disc(int color,float x,float y,float r){float[] v=new float[32];for(int i=0;i<16;i++){double a=i*Math.PI/8;v[2*i]=x+(float)Math.cos(a)*r;v[2*i+1]=y+(float)Math.sin(a)*r;}poly(color,v);}
 private void ridge(int color,int baseline,int height){float[] v=new float[24];v[0]=0;v[1]=160;for(int i=0;i<10;i++){v[2+i*2]=i*(320f/9);v[3+i*2]=baseline-random.nextInt(height);}v[22]=320;v[23]=160;poly(color,v);}
 private void tree(int x,int y,int h,int color){rect(t.background,x-2,y-h/3f,4,h/3f);poly(color,x,y-h,x-h/3f,y-h/4f,x+h/3f,y-h/4f);poly(color,x,y-h*.74f,x-h*.4f,y-5,x+h*.4f,y-5);}
 private void build(){
  rect(t.background,0,0,320,160);for(int i=0;i<8;i++)rect(mix(t.surface,t.background,i*10),0,i*20,320,20);
  int sunX=226+random.nextInt(27),sunY=34+random.nextInt(9);disc(mix(t.surface,t.gold,42),sunX,sunY,27);disc(t.gold,sunX,sunY,18);
  int far=mix(t.background,t.grid,65),mid=mix(t.background,t.surface,75);
  switch(t){
   case EXPLORER:
    ridge(far,105,52);ridge(mid,134,38);
    for(int i=0;i<9;i++)tree(18+i*35,142,27+random.nextInt(29),mix(t.background,t.grid,35+i%3*12));
    poly(t.background,0,143,108,131,167,143,320,136,320,160,0,160);poly(t.gold,132,160,158,141,177,138,153,160);break;
   case PIRATE:
    rect(mix(t.background,t.player,28),0,82,320,78);for(int i=0;i<9;i++){int y=88+i*7,x=random.nextInt(240);rect(mix(t.background,t.player,48),x,y,36+random.nextInt(30),1);}
    poly(t.lid,0,135,45,111,101,117,143,160,0,160);poly(t.background,47,112,52,54,58,54,55,112);poly(t.background,54,56,32,64,26,80,60,72);poly(t.background,53,60,78,52,83,70,59,75);
    poly(t.chest,183,115,276,115,259,130,201,130);rect(t.background,228,59,3,56);poly(t.text,225,63,196,108,225,108);poly(t.gold,234,69,258,108,234,108);break;
   case ADVENTURE:
    ridge(far,113,52);ridge(mid,136,35);rect(t.chest,39,123,242,17);rect(t.lid,60,109,200,14);
    for(int i=0;i<4;i++){int x=76+i*48;rect(t.lid,x,64,17,45);rect(t.gold,x-4,60,25,6);rect(t.chest,x-4,106,25,4);}
    poly(t.lid,60,59,160,20,260,59);poly(t.chest,94,53,160,29,226,53);poly(t.background,0,151,80,139,245,143,320,150,320,160,0,160);break;
   case TACTICAL:
    ridge(far,105,47);ridge(mid,143,36);for(int i=0;i<8;i++)rect(mix(t.surface,t.accent,20),20+i*40,74,1,86);
    for(int i=0;i<5;i++)rect(mix(t.surface,t.accent,20),0,80+i*18,320,1);
    poly(t.background,125,160,153,111,174,87,181,87,170,114,154,160);poly(t.accent,137,160,159,111,162,111,142,160);
    for(int i=0;i<3;i++){int x=38+i*97,y=94+random.nextInt(24);disc(t.background,x,y,8);disc(t.accent,x,y,3);}break;
   case CYBERPUNK:
    for(int i=0;i<10;i++){int x=i*32,h=30+random.nextInt(61),y=140-h;rect(mix(t.background,t.grid,36+i%3*13),x,y,28,h);rect(t.accent,x+2,y,24,2);for(int j=0;j<3;j++)rect(j%2==0?t.gold:t.player,x+5,y+7+j*7,4,3);}
    poly(t.background,0,141,320,141,320,160,0,160);poly(t.gold,40,160,146,143,152,143,75,160);poly(t.accent,245,160,168,143,174,143,280,160);break;
   case FANTASY:
    for(int i=0;i<12;i++){int x=6+random.nextInt(308),y=6+random.nextInt(65);disc(t.text,x,y,1);}
    ridge(far,116,46);ridge(mid,141,30);rect(t.chest,111,91,99,50);
    for(int i=0;i<3;i++){int x=96+i*52,y=i==1?52:72;rect(t.lid,x,y,25,141-y);poly(t.gold,x-4,y,x+12,y-24,x+29,y);rect(t.background,x+10,y+10,5,12);}
    poly(t.background,145,141,145,116,150,107,161,102,172,107,177,116,177,141);poly(t.background,0,148,80,138,220,143,320,149,320,160,0,160);break;
   default:throw new AssertionError(t);
  }
 }
}
