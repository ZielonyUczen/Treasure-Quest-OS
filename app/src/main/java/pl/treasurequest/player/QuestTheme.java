package pl.treasurequest.player;
import java.util.Locale;

/** Shared immutable palette; no Android dependency. */
enum QuestTheme {
 EXPLORER("Explorer","KOMPAS",0xff10261e,0xff214438,0xff98e8aa,0xfff0d477,0xff76c9fa,0xff654b29,0xffa87d45,0xff40765a,0xff176c48,18),
 PIRATE("Pirate","MAPA KAPITANA",0xff27180e,0xff4b3020,0xffffd18a,0xffffe1a5,0xff8fe5eb,0xff70401e,0xffae6d32,0xff986a41,0xff87441b,8),
 ADVENTURE("Adventure","EKSPEDYCJA",0xff252213,0xff494223,0xfff5dc82,0xffffb95f,0xff8de2ee,0xff735329,0xffad803b,0xff91804a,0xff805d05,12),
 TACTICAL("Tactical","RADAR TAKTYCZNY",0xff101b20,0xff25343c,0xffb5e5bb,0xffe6f4a1,0xff9adcf5,0xff43534a,0xff738577,0xff547168,0xff365e40,3),
 CYBERPUNK("Cyberpunk","SKANER NEON",0xff1a1030,0xff31204b,0xff79f7f5,0xffff8ce4,0xff7dfff0,0xff3d2762,0xff71429b,0xff744b98,0xff8030a5,5),
 FANTASY("Fantasy","MAGICZNY KOMPAS",0xff21162e,0xff402a50,0xffddbcff,0xffffd58c,0xff97e8f5,0xff59366d,0xff9368af,0xff805ba0,0xff8143a4,24);
 final String title,radar;
 final int background,surface,accent,gold,player,chest,lid,grid,route,radius;
 final int text=0xfffaf7f0;
 QuestTheme(String title,String radar,int background,int surface,int accent,int gold,int player,int chest,int lid,int grid,int route,int radius){
  this.title=title;this.radar=radar;this.background=background;this.surface=surface;this.accent=accent;this.gold=gold;this.player=player;this.chest=chest;this.lid=lid;this.grid=grid;this.route=route;this.radius=radius;
 }
 static QuestTheme parse(String value){
  if(value!=null)for(QuestTheme t:values())if(t.name().equals(value.trim().toUpperCase(Locale.ROOT)))return t;
  return EXPLORER;
 }
 static double contrast(int a,int b){double x=lum(a),y=lum(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
 private static double lum(int c){return .2126*linear((c>>16)&255)+.7152*linear((c>>8)&255)+.0722*linear(c&255);}
 private static double linear(int c){double v=c/255.0;return v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4);}
}
