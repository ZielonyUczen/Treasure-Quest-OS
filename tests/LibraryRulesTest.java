package pl.treasurequest.player;
public final class LibraryRulesTest {
 private static void ok(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){ok(LibraryRules.stage(0));ok(LibraryRules.stage(4));ok(!LibraryRules.stage(-1));ok(!LibraryRules.stage(5));ok(LibraryRules.fits(12,4000000));ok(!LibraryRules.fits(13,1));ok(!LibraryRules.fits(1,4000001));ok(!LibraryRules.fits(-1,0));ok(!LibraryRules.fits(1,-1));ok(LibraryRules.packFits(1000000));ok(!LibraryRules.packFits(1000001));ok(!LibraryRules.packFits(0));System.out.println("LibraryRules: 12 checks passed");}
}
