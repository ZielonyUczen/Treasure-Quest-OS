package pl.treasurequest.player;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;

/** Illustrated progress only. Never supplies positions to the navigation engine. */
final class ExpeditionArt extends View {
 static final int NIGHT=0xff10171c, GOLD=0xffebc778, INK=0xff382311;
 private static Bitmap atlas;
 private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 private final float unit;
 private final DashPathEffect dash;
 private static final int[] EDGE={0,378,752,1130,1536};
 public ExpeditionArt(Context context){this(context,-1,null);}
 private final int stage;
 private final JSONObject demo;
 private int item=-1;
 private final Rect crop=new Rect();
 private final RectF destination=new RectF();

 ExpeditionArt(Context c,int stage,JSONObject demo){
  super(c);
  this.stage=stage;
  this.demo=demo;
  unit=getResources().getDisplayMetrics().density;
  dash=new DashPathEffect(new float[]{5*unit,4*unit},0);
  if(atlas==null)atlas=BitmapFactory.decodeResource(getResources(),R.drawable.expedition);
  setContentDescription("Mapa skarbów · schemat wyprawy, bez nawigacji GPS");
 }
 void select(int index){item=index;invalidate();}

 static GradientDrawable frame(int color,int line){
  GradientDrawable shape=new GradientDrawable();
  shape.setColor(color);
  shape.setStroke(2,line);
  return shape;
 }
 static void action(Button button,boolean primary){
  GradientDrawable face=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
   primary?new int[]{0xffffe3a0,0xffce994a}:new int[]{0xff263039,0xff161c22});
  face.setStroke(2,primary?0xff845022:0xff947545);
  button.setBackground(new android.graphics.drawable.RippleDrawable(
   android.content.res.ColorStateList.valueOf(0x55ffffff),face,null));
  button.setTextColor(primary?INK:GOLD);
  button.setTypeface(Typeface.SERIF,Typeface.BOLD);
  button.setPadding(12,8,12,8);
 }
 static void parchment(LinearLayout panel){
  GradientDrawable paper=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
   new int[]{0xffd4ac71,0xffffedc6,0xfff3dbaf,0xffc89e63});
  paper.setStroke(3,0xff936533);
  panel.setBackground(paper);
  for(int i=0;i<panel.getChildCount();i++){
   View v=panel.getChildAt(i);
   if(v instanceof EditText){
    EditText input=(EditText)v;
    input.setTextColor(INK);input.setHintTextColor(0xff725234);
    input.setBackgroundTintList(android.content.res.ColorStateList.valueOf(INK));
   }
   if(v instanceof TextView && !(v instanceof Button) && !(v instanceof EditText)){
    TextView t=(TextView)v;
    t.setTextColor(INK);
    if(t.getTypeface()!=null&&t.getTypeface().isBold())t.setTypeface(Typeface.SERIF,Typeface.BOLD);
   }
  }
 }
 @Override protected void onMeasure(int widthSpec,int heightSpec){
  super.onMeasure(widthSpec,heightSpec);
  if(item<0 && MeasureSpec.getMode(heightSpec)!=MeasureSpec.EXACTLY){
   setMeasuredDimension(getMeasuredWidth(),resolveSize(Math.round(getMeasuredWidth()*642f/1536),heightSpec));
  }
 }
 @Override protected void onDraw(Canvas c){
  float w=getWidth(),h=getHeight();
  if(item>=0){

   crop.set(EDGE[item],646,EDGE[item+1],1024);
   float scale=Math.min(w/crop.width(),h/crop.height());
   float dx=crop.width()*scale/2,dy=crop.height()*scale/2;
   dx*=.9f;dy*=.9f;
   destination.set(w/2-dx,h/2-dy,w/2+dx,h/2+dy);
   c.drawBitmap(atlas,crop,destination,brush);
   return;
  }
  crop.set(0,0,1536,642);
  destination.set(0,0,w,h);
  c.drawBitmap(atlas,crop,destination,brush);
  if(stage<0)return;
  float[] x={.22f,.42f,.63f,.78f},y={.62f,.33f,.56f,.41f};
  float r=14*unit;
  for(int i=0;i<4;i++){
   if(demo!=null){
    JSONObject point=i<3?demo.optJSONArray("missions").optJSONObject(i):demo.optJSONObject("treasure");
    x[i]=(float)point.optDouble("x")/640;
    y[i]=(float)point.optDouble("y")/172;
   }
   x[i]=Math.max(r+5,Math.min(w-r-5,w*x[i]));
   y[i]=Math.max(r+5,Math.min(h-r-5,h*y[i]));
   if(i>0){
    brush.setStrokeWidth(4*unit);brush.setColor(0xbb201208);
    c.drawLine(x[i-1],y[i-1],x[i],y[i],brush);
    brush.setStrokeWidth(2*unit);brush.setColor(GOLD);
    brush.setPathEffect(dash);
    c.drawLine(x[i-1],y[i-1],x[i],y[i],brush);
    brush.setPathEffect(null);
   }
  }
  brush.setTextAlign(Paint.Align.CENTER);brush.setTypeface(Typeface.DEFAULT_BOLD);brush.setTextSize(15*unit);
  for(int i=0;i<4;i++){
   brush.setColor(NIGHT);c.drawCircle(x[i],y[i],r+2*unit,brush);
   brush.setColor(i==stage?Color.WHITE:GOLD);c.drawCircle(x[i],y[i],r,brush);
   brush.setColor(i==stage?0xff952e18:i<stage?0xff145344:NIGHT);
   c.drawCircle(x[i],y[i],r-2*unit,brush);
   brush.setColor(Color.WHITE);
   c.drawText(i<stage?"✓":i==3?"✦":""+(i+1),x[i],y[i]-(brush.ascent()+brush.descent())/2,brush);
  }
 }
}
