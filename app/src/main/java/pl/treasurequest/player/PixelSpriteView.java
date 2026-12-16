package pl.treasurequest.player;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Crisp decorative sprite; the owning tile supplies its accessible label. */
final class PixelSpriteView extends View {
 private final PixelIcons.Icon icon;
 private final Paint paint=new Paint();
 PixelSpriteView(Context context,PixelIcons.Icon icon,int color){
  super(context);this.icon=icon;paint.setColor(color);
  setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);
  int step=Math.min(getWidth(),getHeight())/8;
  if(step==0)return;
  int left=(getWidth()-8*step)/2,top=(getHeight()-8*step)/2;
  for(int y=0;y<8;y++)for(int x=0;x<8;x++)
   if(icon.at(x,y))c.drawRect(left+x*step,top+y*step,left+(x+1)*step,top+(y+1)*step,paint);
 }
}
