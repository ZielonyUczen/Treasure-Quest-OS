package pl.treasurequest.player;
/** Original monochrome 8x8 sprites; bit 7 is the left edge. */
final class PixelIcons {
 private PixelIcons(){}
 enum Icon {
  PLAY(0,64,96,112,120,112,96,64), PLUS(0,24,24,126,126,24,24,0),
  QUILL(3,7,14,28,56,112,96,192), COMPASS(24,60,102,90,90,102,60,24),
  TEAM(102,102,0,102,255,255,102,0), BOOK(0,126,66,90,90,66,126,0),
  STAR(24,24,255,126,60,60,102,0), THEME(60,126,219,255,231,126,60,0),
  GEAR(24,90,126,231,231,126,90,24), CHIP(36,126,195,219,219,195,126,36),
  KEY(112,136,136,115,31,10,0,0), CHEST(0,126,129,255,153,129,126,0),
  LOCK(24,36,36,126,90,90,126,0);
  private final int[] rows;
  Icon(int... rows){this.rows=rows;}
  boolean at(int x,int y){return x>=0&&x<8&&y>=0&&y<8&&(rows[y]&(128>>x))!=0;}
 }
}
