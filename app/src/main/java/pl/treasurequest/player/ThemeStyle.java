package pl.treasurequest.player;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

final class ThemeStyle {
 private ThemeStyle(){}
 static Typeface heading(Context context){return font(context,R.font.pixelify_sans);}
 static Typeface headingBold(Context context){return font(context,R.font.pixelify_sans_bold);}
 static Typeface body(Context context){return Typeface.DEFAULT;}
 private static Typeface font(Context context,int res){
  try{return context.getResources().getFont(res);}catch(RuntimeException e){return Typeface.DEFAULT;}
 }
 static GradientDrawable panel(android.content.Context context,QuestTheme t){float d=context.getResources().getDisplayMetrics().density;GradientDrawable shape=new MaterialPanel(t,d);shape.setColor(t.surface);shape.setCornerRadius(0);shape.setStroke(Math.max(1,Math.round(2*d)),t.grid);return shape;}
 static void primary(Button b,QuestTheme t){button(b,t);GradientDrawable shape=new GradientDrawable();shape.setColor(t.accent);shape.setCornerRadius(0);shape.setStroke(Math.max(1,Math.round(2*b.getResources().getDisplayMetrics().density)),t.route);GradientDrawable disabled=panel(b.getContext(),t);android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();states.addState(new int[]{-android.R.attr.state_enabled},disabled);states.addState(new int[]{},shape);b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x33000000),states,null));int ink=AdventureGraphics.ink(t.accent);b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{0xffa6a6a6,ink}));b.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);}
 static void button(Button b,QuestTheme t){
  GradientDrawable shape=new GradientDrawable();shape.setColor(t.surface);shape.setCornerRadius(0);shape.setStroke(Math.max(1,Math.round(2*b.getResources().getDisplayMetrics().density)),t.accent);
  android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
  GradientDrawable disabled=new GradientDrawable();disabled.setColor(t.background);disabled.setCornerRadius(0);
  states.addState(new int[]{-android.R.attr.state_enabled},disabled);states.addState(new int[]{},shape);
  b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x33ffffff),states,null));b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{0xffa6a6a6,t.text}));
 }
 private static final class MaterialPanel extends GradientDrawable {
  private final android.graphics.Paint texture=new android.graphics.Paint();
  private final int inset;
  MaterialPanel(QuestTheme t,float density){
   inset=Math.max(1,Math.round(3*density));
   android.graphics.Bitmap tile=android.graphics.Bitmap.createBitmap(8,8,android.graphics.Bitmap.Config.ARGB_8888);
   PixelMaterial.Kind kind=PixelMaterial.forTheme(t);
   for(int y=0;y<8;y++)for(int x=0;x<8;x++){
    int shade=PixelMaterial.shade(kind,x,y);
    tile.setPixel(x,y,shade<0?0x10000000:shade>0?0x10ffffff:0x00000000);
   }
   android.graphics.BitmapShader shader=new android.graphics.BitmapShader(tile,android.graphics.Shader.TileMode.REPEAT,android.graphics.Shader.TileMode.REPEAT);
   android.graphics.Matrix matrix=new android.graphics.Matrix();
   float scale=Math.max(1,Math.round(2*density));matrix.setScale(scale,scale);shader.setLocalMatrix(matrix);
   texture.setShader(shader);texture.setFilterBitmap(false);
  }
  @Override public void draw(android.graphics.Canvas canvas){
   super.draw(canvas);android.graphics.Rect b=getBounds();
   if(b.width()>2*inset&&b.height()>2*inset)canvas.drawRect(b.left+inset,b.top+inset,b.right-inset,b.bottom-inset,texture);
  }
 }
 static void input(EditText v,QuestTheme t){v.setTextColor(t.text);v.setHintTextColor(t.accent);v.setBackgroundTintList(ColorStateList.valueOf(t.accent));}
 static void label(TextView v,QuestTheme t){v.setTextColor(t.text);}
}
