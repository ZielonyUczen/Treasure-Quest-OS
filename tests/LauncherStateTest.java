package pl.treasurequest.player;
public class LauncherStateTest {
 static int n;
 static void check(boolean b){if(!b)throw new AssertionError("launcher "+(n+1));n++;}
 public static void main(String[] args){
  check(!LauncherState.canContinue(false,0));check(LauncherState.canContinue(true,0));check(LauncherState.canContinue(true,3));check(!LauncherState.canContinue(true,4));check(!LauncherState.canContinue(true,-1));
  check(LauncherState.earnedKeys(0,1)==1);check(LauncherState.earnedKeys(0,3)==3);check(LauncherState.earnedKeys(3,4)==0);check(LauncherState.earnedKeys(2,2)==0);check(LauncherState.earnedKeys(3,1)==0);check(LauncherState.earnedKeys(0,5)==0);
  check(LauncherState.completed(3,4));check(LauncherState.completed(0,4));check(!LauncherState.completed(4,4));check(!LauncherState.completed(2,3));
  System.out.println("PASS: "+n+" launcher assertions");
 }
}
