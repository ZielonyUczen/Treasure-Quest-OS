package pl.treasurequest.player;
/** Bounds for local snapshots; independent of Android. */
final class LibraryRules {
 static final int MAX_ENTRIES=12, MAX_PACK_BYTES=1000000, MAX_LIBRARY_BYTES=4000000;
 private LibraryRules(){}
 static boolean stage(int value){return value>=0&&value<=4;}
 static boolean fits(int entries,int bytes){return entries>=0&&entries<=MAX_ENTRIES&&bytes>=0&&bytes<=MAX_LIBRARY_BYTES;}
 static boolean packFits(int bytes){return bytes>0&&bytes<=MAX_PACK_BYTES;}
}
