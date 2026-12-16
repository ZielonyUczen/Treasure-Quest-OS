package pl.treasurequest.player;
import java.util.Locale;
final class DemoRules {
 private DemoRules(){}
 static boolean point(double x,double y){return Double.isFinite(x)&&Double.isFinite(y)&&x>=0&&x<=640&&y>=0&&y<=172;}
 static int next(int stage,boolean arrived,boolean correct){return stage>=0&&stage<4&&arrived&&correct?stage+1:stage;}
 static boolean matches(String a,String b){return a!=null&&b!=null&&!a.trim().isEmpty()&&normalize(a).equals(normalize(b));}
 private static String normalize(String s){return s.trim().replaceAll("\\s+"," ").toLowerCase(new Locale("pl","PL"));}
}
