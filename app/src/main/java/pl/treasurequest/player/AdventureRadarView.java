package pl.treasurequest.player;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Offline north-up compass, explicitly not a map or a walking route. */
final class AdventureRadarView extends View {
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Path arrow=new Path();
 private final Typeface heading=Typeface.create(Typeface.MONOSPACE,Typeface.BOLD);
 private QuestTheme t=QuestTheme.EXPLORER;
 private boolean valid,complete,hasPack;
 private double distance,bearing;
 private String distanceText="Oczekiwanie na GPS",directionText="—",goalText="CEL";
 AdventureRadarView(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);}
 void update(QuestTheme theme,boolean pack,int stage,boolean fix,double metres,double degrees){
  t=theme;hasPack=pack;complete=stage==4;valid=pack&&!complete&&fix&&Double.isFinite(metres)&&metres>=0&&Double.isFinite(degrees)&&degrees>=0&&degrees<360;
  distance=valid?metres:0;bearing=valid?degrees:0;
  goalText=stage==3?"SKARB":"MISJA "+(stage+1);
  distanceText=!pack?"Wybierz przygodę":complete?"Skarb zdobyty!":valid?Math.round(distance)+" m":"Oczekiwanie na GPS";
  directionText=valid?GameHudState.direction(bearing)+" · "+Math.round(bearing)%360+"°":"—";
  setContentDescription(distanceText+(valid?", kierunek celu "+directionText+", w linii prostej":""));invalidate();
 }
 private void fill(int color){p.setColor(color);p.setStyle(Paint.Style.FILL);}
 private void stroke(int color,float width){p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);}
 private void text(Canvas c,String s,float x,float y,float size,int color,Paint.Align align,boolean bold){
  fill(color);p.setTextAlign(align);p.setTextSize(size);p.setTypeface(bold?heading:Typeface.DEFAULT);c.drawText(s,x,y,p);
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);float w=getWidth(),h=getHeight();if(w<1||h<1)return;
  c.drawColor(t.background);float size=Math.min(w,h),cx=w/2,cy=h*.50f,unit=size/320f;
  c.save();c.translate(cx,cy);c.scale(unit,unit);
  fill(t.surface);c.drawRect(-124,-124,124,124,p);
  for(int i=1;i<=3;i++){float r=38*i;stroke(t.grid,2);c.drawRect(-r,-r,r,r,p);}
  stroke(t.grid,1);c.drawLine(-122,0,122,0,p);c.drawLine(0,-122,0,122,p);
  for(int i=0;i<36;i++){double a=i*Math.PI/18;float x=(float)Math.sin(a),y=-(float)Math.cos(a);stroke(i%9==0?t.accent:t.grid,i%9==0?2.5f:1);c.drawLine(119*x,119*y,(i%9==0?108:114)*x,(i%9==0?108:114)*y,p);}
  text(c,"N",0,-135,17,t.gold,Paint.Align.CENTER,true);text(c,"E",139,6,15,t.text,Paint.Align.CENTER,true);text(c,"S",0,147,15,t.text,Paint.Align.CENTER,true);text(c,"W",-139,6,15,t.text,Paint.Align.CENTER,true);
  if(valid){
   double a=Math.toRadians(bearing);float dx=(float)Math.sin(a),dy=-(float)Math.cos(a);
   float length=(float)Math.max(32,Math.min(98,98*distance/Math.max(30,distance)));
   stroke(t.gold,3.5f);c.drawLine(0,0,dx*length,dy*length,p);
   c.save();c.translate(dx*length,dy*length);c.rotate((float)bearing);arrow.reset();arrow.moveTo(-4,-16);arrow.lineTo(4,-16);arrow.lineTo(4,-8);arrow.lineTo(12,-8);arrow.lineTo(12,0);arrow.lineTo(4,0);arrow.lineTo(4,12);arrow.lineTo(-4,12);arrow.lineTo(-4,0);arrow.lineTo(-12,0);arrow.lineTo(-12,-8);arrow.lineTo(-4,-8);arrow.close();fill(t.gold);c.drawPath(arrow,p);c.restore();
   fill(t.player);c.drawRect(-8,-8,8,8,p);stroke(t.text,2);c.drawRect(-8,-8,8,8,p);
   text(c,"TY",0,25,11,t.player,Paint.Align.CENTER,true);
  }else if(complete){text(c,"3/3",0,8,38,t.gold,Paint.Align.CENTER,true);}
  else {text(c,hasPack?"GPS":"QUEST",0,7,24,t.text,Paint.Align.CENTER,true);}
  c.restore();
  float density=getResources().getDisplayMetrics().density,top=Math.min(22*density,h*.1f),bottom=Math.max(top+8,h-12*density);
  text(c,complete?"UKOŃCZONO":hasPack?goalText:"EKSPEDYCJA",12*density,top,12*density,t.accent,Paint.Align.LEFT,true);
  if(valid){text(c,directionText,w-12*density,top,12*density,t.gold,Paint.Align.RIGHT,true);}
  // Keep distance at an edge, not over the compass in a short window.
  text(c,distanceText,w/2,bottom,Math.min(20*density,h*.10f),t.text,Paint.Align.CENTER,true);
 }
}
