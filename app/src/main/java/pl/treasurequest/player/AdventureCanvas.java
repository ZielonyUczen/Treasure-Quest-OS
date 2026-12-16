package pl.treasurequest.player;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.List;
import java.util.Locale;
import static pl.treasurequest.player.AdventureGraphics.Role.*;

/** Local procedural scene. Polygon paths are built once; no per-frame geometry allocation. */
final class AdventureCanvas extends View {
 private final QuestTheme theme;
 private final boolean caption;
 private final String title;
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Path[] paths;
 private final int[] colors;
 private final Bitmap pixelWorld;
 private final Paint pixelPaint=new Paint();
 private final RectF pixelDestination=new RectF(0,0,320,160);
 private AdventureGraphics.Frame frame;
 AdventureCanvas(Context context,QuestTheme theme,boolean caption){
  this(context,theme,caption,42L);
 }
 AdventureCanvas(Context context,QuestTheme theme,boolean caption,long seed){
  super(context);this.theme=theme;this.caption=caption;title=theme.title.toUpperCase(Locale.ROOT);
  setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  List<AdventureScene.Shape> shapes=AdventureScene.generate(theme,seed);
  paths=new Path[shapes.size()];colors=new int[shapes.size()];
  for(int i=0;i<shapes.size();i++){
   AdventureScene.Shape shape=shapes.get(i);Path path=new Path();path.moveTo(shape.at(0),shape.at(1));
   for(int j=2;j<shape.count();j+=2)path.lineTo(shape.at(j),shape.at(j+1));path.close();
   paths[i]=path;colors[i]=shape.color;
  }
  // Render once at low resolution and enlarge with nearest-neighbour sampling.
  pixelWorld=Bitmap.createBitmap(80,40,Bitmap.Config.ARGB_8888);
  Canvas raster=new Canvas(pixelWorld);raster.drawColor(color(BACKGROUND));raster.scale(.25f,.25f);
  Paint blocks=new Paint();blocks.setAntiAlias(false);
  for(int i=0;i<paths.length;i++){blocks.setColor(colors[i]);raster.drawPath(paths[i],blocks);}
  pixelPaint.setFilterBitmap(false);pixelPaint.setAntiAlias(false);
 }
 private int color(AdventureGraphics.Role role){return AdventureGraphics.color(theme,role);}
 @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){
  super.onSizeChanged(w,h,oldw,oldh);frame=AdventureGraphics.fit(w,h,320,160);
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);if(frame==null||!frame.valid())return;
  paint.setStyle(Paint.Style.FILL);paint.setColor(color(BACKGROUND));c.drawRect(0,0,getWidth(),getHeight(),paint);
  c.save();c.translate(frame.x,frame.y);c.scale(frame.width/320f,frame.height/160f);c.clipRect(0,0,320,160);
  c.drawBitmap(pixelWorld,null,pixelDestination,pixelPaint);
  if(caption){paint.setColor(color(BACKGROUND));c.drawRect(0,136,320,160,paint);
   paint.setColor(color(TEXT));paint.setTypeface(Typeface.DEFAULT_BOLD);paint.setTextAlign(Paint.Align.LEFT);paint.setTextSize(15);c.drawText(title,12,153,paint);}
  c.restore();
 }
}
