package pl.treasurequest.player;
final class LauncherState {
 private LauncherState(){}
 static boolean canContinue(boolean hasPack,int stage){return hasPack&&stage>=0&&stage<4;}
 static int earnedKeys(int before,int after){if(before<0||after>4||after<=before)return 0;return Math.min(after,3)-Math.min(before,3);}
 static boolean completed(int before,int after){return before>=0&&before<4&&after==4;}
}
