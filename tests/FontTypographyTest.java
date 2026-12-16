package pl.treasurequest.player;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * TQ-069 typography regression: bundled Pixelify Sans coverage for Polish
 * diacritics, static fallback policy, type scale and font licensing.
 * Pure Java (no Android runtime): the TTF cmap is parsed directly.
 */
public final class FontTypographyTest {
    private static final String[] POLISH = {
        "ą","ć","ę","ł","ń","ó","ś","ź","ż",
        "Ą","Ć","Ę","Ł","Ń","Ó","Ś","Ź","Ż"
    };

    private static void ok(boolean value, String message){
        if(!value) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        Path root = Paths.get(args.length > 0 ? args[0] : ".");
        Path regular = root.resolve("app/src/main/res/font/pixelify_sans.ttf");
        Path bold = root.resolve("app/src/main/res/font/pixelify_sans_bold.ttf");
        Path license = root.resolve("docs/OFL-Pixelify-Sans.txt");
        Path attribution = root.resolve("docs/FONT-LICENSES.md");

        ok(Files.isRegularFile(regular), "missing pixelify_sans.ttf");
        ok(Files.isRegularFile(bold), "missing pixelify_sans_bold.ttf");
        ok(Files.size(regular) > 10000, "regular font implausibly small");
        ok(Files.size(bold) > 10000, "bold font implausibly small");
        ok(isTrueType(regular), "regular font is not a TrueType/OpenType file");
        ok(isTrueType(bold), "bold font is not a TrueType/OpenType file");

        Set<Integer> regularCmap = readCmap(regular);
        Set<Integer> boldCmap = readCmap(bold);
        ok(!regularCmap.isEmpty(), "empty cmap in regular font");
        for(String character : POLISH){
            int code = (int) character.charAt(0);
            ok(regularCmap.contains(code), "regular font missing U+" + Integer.toHexString(code).toUpperCase() + " (" + character + ")");
            ok(boldCmap.contains(code), "bold font missing U+" + Integer.toHexString(code).toUpperCase() + " (" + character + ")");
        }
        for(char ascii : new char[]{'a','z','A','Z','0',' ','.','?','!'}){
            ok(regularCmap.contains((int) ascii), "regular font missing ASCII U+" + Integer.toHexString(ascii).toUpperCase());
        }

        String licenseText = new String(Files.readAllBytes(license), "UTF-8");
        ok(licenseText.contains("SIL OPEN FONT LICENSE"), "OFL.txt missing license text");
        ok(licenseText.contains("Pixelify Sans"), "OFL.txt missing copyright/attribution");
        String doc = new String(Files.readAllBytes(attribution), "UTF-8");
        ok(doc.contains("Pixelify Sans"), "attribution doc missing font name");
        ok(doc.contains("SIL OPEN FONT LICENSE"), "attribution doc missing license");

        ok(Typography.HEADING_SP > Typography.SECTION_SP, "heading must be larger than section");
        ok(Typography.SECTION_SP > Typography.BODY_SP, "section must be larger than body");
        ok(Typography.BODY_SP >= Typography.BODY_MIN_SP, "body below minimum");
        ok(Typography.BODY_MIN_SP >= 12, "body minimum must be at least 12sp");
        ok(Typography.bodyReadable(Typography.BODY_MIN_SP), "minimum body size not readable");
        ok(!Typography.bodyReadable(Typography.BODY_MIN_SP - 1), "sub-minimum body size accepted");
        ok("sans-serif".equals(Typography.FALLBACK_FAMILY), "fallback family must be system sans-serif");

        String theme = new String(Files.readAllBytes(root.resolve("app/src/main/java/pl/treasurequest/player/ThemeStyle.java")), "UTF-8");
        String launcher = new String(Files.readAllBytes(root.resolve("app/src/main/java/pl/treasurequest/player/QuestLauncher.java")), "UTF-8");
        ok(theme.contains("R.font.pixelify_sans"), "ThemeStyle does not load regular heading font");
        ok(theme.contains("R.font.pixelify_sans_bold"), "ThemeStyle does not load bold heading font");
        ok(theme.contains("Typeface.DEFAULT"), "ThemeStyle has no font fallback");
        ok(launcher.contains("ThemeStyle.headingBold"), "launcher does not use pixel headings");
        ok(launcher.contains("Typography.HEADING_SP"), "launcher heading size not wired");
        ok(launcher.contains("Typography.SECTION_SP"), "launcher section size not wired");
        ok(!launcher.contains("MONOSPACE"), "launcher still uses monospace body/heading");

        System.out.println("PASS: Pixelify Sans Polish cmap (regular+bold), OFL attribution, fallback sans-serif, type scale >=12sp, launcher wiring");
        System.out.println("      glyphs=" + regularCmap.size() + " polish=" + POLISH.length + " heading=" + Typography.HEADING_SP + "sp section=" + Typography.SECTION_SP + "sp body=" + Typography.BODY_SP + "sp min=" + Typography.BODY_MIN_SP + "sp");
    }

    private static boolean isTrueType(Path path) throws IOException {
        byte[] header = Files.readAllBytes(path);
        if(header.length < 12) return false;
        int version = ((header[0] & 0xff) << 24) | ((header[1] & 0xff) << 16) | ((header[2] & 0xff) << 8) | (header[3] & 0xff);
        return version == 0x00010000 || header[0] == 'o' && header[1] == 't' && header[2] == 't' && header[3] == 'o';
    }

    /** Minimal sfnt cmap reader: format 4 and format 12 subtables. */
    static Set<Integer> readCmap(Path font) throws IOException {
        byte[] data = Files.readAllBytes(font);
        int numTables = ((data[4] & 0xff) << 8) | (data[5] & 0xff);
        int cmapOffset = -1;
        int cmapLength = 0;
        for(int i = 0; i < numTables; i++){
            int entry = 12 + i * 16;
            String tag = new String(data, entry, 4, "US-ASCII");
            if(tag.equals("cmap")){
                cmapOffset = ((data[entry + 8] & 0xff) << 24) | ((data[entry + 9] & 0xff) << 16) | ((data[entry + 10] & 0xff) << 8) | (data[entry + 11] & 0xff);
                cmapLength = ((data[entry + 12] & 0xff) << 24) | ((data[entry + 13] & 0xff) << 16) | ((data[entry + 14] & 0xff) << 8) | (data[entry + 15] & 0xff);
                break;
            }
        }
        ok(cmapOffset >= 0, "font has no cmap table");
        byte[] cmap = Arrays.copyOfRange(data, cmapOffset, Math.min(data.length, cmapOffset + cmapLength));
        int subtables = ((cmap[2] & 0xff) << 8) | (cmap[3] & 0xff);
        Set<Integer> codes = new HashSet<>();
        for(int i = 0; i < subtables; i++){
            int record = 4 + i * 8;
            int offset = ((cmap[record + 4] & 0xff) << 24) | ((cmap[record + 5] & 0xff) << 16) | ((cmap[record + 6] & 0xff) << 8) | (cmap[record + 7] & 0xff);
            int format = ((cmap[offset] & 0xff) << 8) | (cmap[offset + 1] & 0xff);
            if(format == 4) readFormat4(cmap, offset, codes);
            else if(format == 12) readFormat12(cmap, offset, codes);
        }
        return codes;
    }

    private static void readFormat4(byte[] cmap, int start, Set<Integer> codes){
        int segX2 = ((cmap[start + 6] & 0xff) << 8) | (cmap[start + 7] & 0xff);
        int end = start + 14;
        int startCodes = end + 2 * segX2 + (segX2 % 2 == 0 ? 0 : 2);
        int deltas = startCodes + 2 * segX2;
        int rangeOffsets = deltas + 2 * segX2;
        for(int s = 0; s < segX2 / 2; s++){
            int e = u16(cmap, end + 2 * s);
            int first = u16(cmap, startCodes + 2 * s);
            int ro = (short) u16(cmap, rangeOffsets + 2 * s);
            int delta = (short) u16(cmap, deltas + 2 * s);
            if(e == 0xffff) continue;
            for(int c = first; c <= e; c++){
                int code;
                if(ro == 0) code = (c + delta) & 0xffff;
                else {
                    int glyph = (short) u16(cmap, rangeOffsets + 2 * s + ro + 2 * (c - first));
                    code = glyph == 0 ? (c + delta) & 0xffff : c + glyph;
                }
                if(code != 0) codes.add(code);
            }
        }
    }

    private static void readFormat12(byte[] cmap, int start, Set<Integer> codes){
        int groups = u32(cmap, start + 12);
        int p = start + 16;
        for(int g = 0; g < groups; g++){
            int first = u32(cmap, p);
            int last = u32(cmap, p + 8);
            p += 12;
            for(int c = first; c <= last; c++) codes.add(c);
        }
    }

    private static int u16(byte[] b, int offset){
        return ((b[offset] & 0xff) << 8) | (b[offset + 1] & 0xff);
    }

    private static int u32(byte[] b, int offset){
        return ((b[offset] & 0xff) << 24) | ((b[offset + 1] & 0xff) << 16) | ((b[offset + 2] & 0xff) << 8) | (b[offset + 3] & 0xff);
    }
}