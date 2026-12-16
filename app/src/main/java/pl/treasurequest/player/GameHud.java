package pl.treasurequest.player;
import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Bounded, scrollable mission sheet leaves the world view room to breathe.
 * Uses the available window height, including keyboard resizing. */
final class GameHud extends LinearLayout {
 private Sheet sheet;
 GameHud(Context c){super(c);setOrientation(VERTICAL);}
 LinearLayout makeSheet(){
  sheet=new Sheet(getContext());sheet.setFillViewport(false);sheet.setClipToPadding(false);
  LinearLayout body=new LinearLayout(getContext());body.setOrientation(VERTICAL);sheet.addView(body,new ScrollView.LayoutParams(-1,-2));addView(sheet,new LinearLayout.LayoutParams(-1,-2));return body;
 }
 void revealMission(){if(sheet!=null)sheet.smoothScrollTo(0,0);}
 @Override protected void onMeasure(int w,int h){
  if(sheet!=null){int height=View.MeasureSpec.getSize(h);sheet.limit=height>0?(int)(height*.48f):Integer.MAX_VALUE;}
  super.onMeasure(w,h);
 }
 private static final class Sheet extends ScrollView {
  int limit=Integer.MAX_VALUE;
  Sheet(Context c){super(c);}
  @Override protected void onMeasure(int w,int h){
   int cap=View.MeasureSpec.getMode(h)==View.MeasureSpec.UNSPECIFIED?limit:Math.min(limit,View.MeasureSpec.getSize(h));
   super.onMeasure(w,cap==Integer.MAX_VALUE?h:View.MeasureSpec.makeMeasureSpec(Math.max(0,cap),View.MeasureSpec.AT_MOST));
  }
 }
}
