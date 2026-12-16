package pl.treasurequest.player;

/** Ograniczenia pakietu offline (P12). Wartości z planu A5, bez pobierania danych. */
final class OfflineLimits {
    static final int SCHEMA_VERSION = 1;
    static final int MAX_ZOOM = 14;              // z15 dopiero po pomiarze małego bbox (spike)
    static final int MIN_ZOOM = 0;
    static final int MAX_FILES = 200;
    static final int MAX_ROUTES = 200;
    static final int MAX_ROUTE_POINTS = 10000;
    static final int MIN_ROUTE_POINTS = 2;
    static final long MAX_PACKAGE_BYTES = 150L * 1024 * 1024;
    static final long MAX_TOTAL_BYTES = 250L * 1024 * 1024;
    static final long MAX_MANIFEST_BYTES = 256L * 1024;
    static final long MAX_FILE_BYTES = 16L * 1024 * 1024;
    static final long MIN_FREE_MARGIN = 8L * 1024 * 1024;
    static final int MAX_PACKAGES = 2;
    static final int MAX_EXPIRY_DAYS = 180;
    static final int WARN_DAYS = 30;
    static final int CRITICAL_DAYS = 7;
    static final double MAX_BBOX_SPAN_DEG = 20.0;
    static final double ENDPOINT_TOLERANCE_M = 150.0;
    static final double MIN_SPEED_MPS = 0.5;
    static final double MAX_SPEED_MPS = 5.0;
    static final double MIN_DISTANCE_RATIO = 0.90;   // trasa nie może być krótsza niż linia prosta
}