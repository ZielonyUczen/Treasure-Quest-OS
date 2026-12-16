package pl.treasurequest.player;

/**
 * P9 / TQ-069: shared typography scale and fallback policy.
 *
 * Headings use the bundled Pixelify Sans (OFL-1.1, Polish diacritics).
 * Body text uses the system sans-serif fallback so it stays readable at
 * every font scale and if the bundled font is unavailable or fails to load.
 * No screen in this package may use a monospace family for body copy.
 */
final class Typography {
    static final int HEADING_SP = 28;
    static final int SECTION_SP = 20;
    static final int BODY_SP = 15;
    static final int BODY_MIN_SP = 12;

    static final String HEADING_REGULAR = "pixelify_sans";
    static final String HEADING_BOLD = "pixelify_sans_bold";
    static final String FALLBACK_FAMILY = "sans-serif";

    private Typography(){}

    static boolean bodyReadable(int textSp){
        return textSp >= BODY_MIN_SP;
    }
}