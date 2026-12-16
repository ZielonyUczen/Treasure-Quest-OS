package pl.treasurequest.player;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.Locale;
import static pl.treasurequest.player.AdventureGraphics.Role.*;

/** Shared Android vector cover. Geometry and shader cached on resize, no network assets. */
final class AdventureCanvas extends View {
 private final QuestTheme theme;
 private final boolean caption;
 private final String title;
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Path contours=new Path(),trail=new Path(),needle=new Path();
 private final DashPathEffect dash=new DashPathEffect(new float[]{6,5},0);
 private LinearGradient background;
 private AdventureGraphics.Frame frame;
 AdventureCanvas(Context context,QuestTheme theme,boolean caption){
  super(context);this.theme=theme;this.caption=caption;title=theme.title.toUpperCase(Locale.ROOT);
  setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  setLayerType(View.LAYER_TYPE_NONE,null);
 }
 private int color(AdventureGraphics.Role role){return AdventureGraphics.color(theme,role);}
 @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){
  super.onSizeChanged(w,h,oldw,oldh);frame=AdventureGraphics.fit(w,h,320,160);
  background=w>0&&h>0?new LinearGradient(0,0,w,h,color(SURFACE),color(BACKGROUND),Shader.TileMode.CLAMP):null;
  contours.reset();trail.reset();needle.reset();
  for(int i=0;i<9;i++){float y=i*24-16;contours.moveTo(-30,y);contours.cubicTo(60,y-64,190,y+67,350,y-24);}
  trail.moveTo(21,120);trail.lineTo(74,61);trail.lineTo(122,104);trail.lineTo(154,45);
  needle.moveTo(234,45);needle.lineTo(220,103);needle.lineTo(234,93);needle.lineTo(248,103);needle.close();
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);if(frame==null||!frame.valid()||background==null)return;
  paint.setStyle(Paint.Style.FILL);paint.setShader(background);c.drawRect(0,0,getWidth(),getHeight(),paint);paint.setShader(null);
  c.save();c.translate(frame.x,frame.y);c.scale(frame.width/320f,frame.height/160f);
  paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.2f);paint.setColor(AdventureGraphics.blend(color(BACKGROUND),color(OUTLINE),.75f));c.drawPath(contours,paint);
  paint.setStrokeWidth(2);paint.setColor(color(ACCENT));paint.setPathEffect(dash);c.drawPath(trail,paint);paint.setPathEffect(null);
  paint.setColor(color(TREASURE));c.drawCircle(234,80,51,paint);c.drawCircle(234,80,40,paint);
  for(int i=0;i<4;i++){c.save();c.rotate(i*90,234,80);c.drawLine(234,29,234,38,paint);c.restore();}
  paint.setStyle(Paint.Style.FILL);c.drawPath(needle,paint);
  paint.setColor(color(TEXT));paint.setTypeface(Typeface.DEFAULT_BOLD);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(12);c.drawText("N",234,24,paint);
  if(caption){paint.setColor(color(ACCENT));paint.setTextAlign(Paint.Align.LEFT);paint.setTextSize(16);c.drawText(title,16,151,paint);}
  paint.setTypeface(Typeface.DEFAULT);paint.setTextAlign(Paint.Align.LEFT);c.restore();
 }
}
