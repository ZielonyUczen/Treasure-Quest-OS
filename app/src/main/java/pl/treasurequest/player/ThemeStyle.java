package pl.treasurequest.player;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

final class ThemeStyle {
 private ThemeStyle(){}
 static GradientDrawable panel(android.content.Context context,QuestTheme t){float d=context.getResources().getDisplayMetrics().density;GradientDrawable shape=new GradientDrawable();shape.setColor(t.surface);shape.setCornerRadius(0);shape.setStroke(Math.max(1,Math.round(2*d)),t.grid);return shape;}
 static void primary(Button b,QuestTheme t){button(b,t);GradientDrawable shape=panel(b.getContext(),t);shape.setColor(t.accent);shape.setStroke(Math.max(1,Math.round(2*b.getResources().getDisplayMetrics().density)),t.route);GradientDrawable disabled=panel(b.getContext(),t);android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();states.addState(new int[]{-android.R.attr.state_enabled},disabled);states.addState(new int[]{},shape);b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x33000000),states,null));int ink=AdventureGraphics.ink(t.accent);b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{0xffa6a6a6,ink}));b.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);}
 static void button(Button b,QuestTheme t){
  GradientDrawable shape=new GradientDrawable();shape.setColor(t.surface);shape.setCornerRadius(0);shape.setStroke(Math.max(1,Math.round(2*b.getResources().getDisplayMetrics().density)),t.accent);
  android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
  GradientDrawable disabled=new GradientDrawable();disabled.setColor(t.background);disabled.setCornerRadius(0);
  states.addState(new int[]{-android.R.attr.state_enabled},disabled);states.addState(new int[]{},shape);
  b.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x33ffffff),states,null));b.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[]{}},new int[]{0xffa6a6a6,t.text}));
 }
 static void input(EditText v,QuestTheme t){v.setTextColor(t.text);v.setHintTextColor(t.accent);v.setBackgroundTintList(ColorStateList.valueOf(t.accent));}
 static void label(TextView v,QuestTheme t){v.setTextColor(t.text);}
}
