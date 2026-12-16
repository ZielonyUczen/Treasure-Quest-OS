package pl.treasurequest.player;
/** Pure visual tokens and geometry; no Android or gameplay dependency. */
final class AdventureGraphics {
 enum Role { BACKGROUND,SURFACE,ACCENT,TREASURE,OUTLINE,TEXT,PLAYER,ROUTE,CHEST,LID }
 private AdventureGraphics(){}
 static int color(QuestTheme theme,Role role){
  switch(role){case BACKGROUND:return theme.background;case SURFACE:return theme.surface;case ACCENT:return theme.accent;case TREASURE:return theme.gold;case OUTLINE:return theme.grid;case TEXT:return theme.text;case PLAYER:return theme.player;case ROUTE:return theme.route;case CHEST:return theme.chest;case LID:return theme.lid;default:throw new AssertionError(role);}
 }
 static int ink(int fill){return QuestTheme.contrast(0xff000000,fill)>=QuestTheme.contrast(0xffffffff,fill)?0xff000000:0xffffffff;}
 static int blend(int a,int b,float amount){
  float t=Float.isNaN(amount)?0:Math.max(0,Math.min(1,amount));int result=0;
  for(int shift=0;shift<=24;shift+=8){int x=(a>>>shift)&255,y=(b>>>shift)&255;result|=Math.round(x+(y-x)*t)<<shift;}return result;
 }
 static final class Frame {
  final float x,y,width,height;
  Frame(float x,float y,float w,float h){this.x=x;this.y=y;width=w;height=h;}
  boolean valid(){return width>0&&height>0;}
  float px(float u){return x+u*width;}float py(float v){return y+v*height;}
 }
 static Frame fit(float width,float height,float designWidth,float designHeight){
  if(!positive(width)||!positive(height)||!positive(designWidth)||!positive(designHeight))return new Frame(0,0,0,0);
  double scale=Math.min((double)width/designWidth,(double)height/designHeight);
  float w=Math.min(width,(float)(designWidth*scale)),h=Math.min(height,(float)(designHeight*scale));
  if(!positive(w)||!positive(h))return new Frame(0,0,0,0);
  return new Frame((width-w)/2,(height-h)/2,w,h);
 }
 private static boolean positive(float x){return Float.isFinite(x)&&x>0;}
}
