package pl.treasurequest.player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Wynik trasy: prawdziwa trasa wstępnie policzona albo jawnie oznaczona linia prosta. */
enum RouteKind { PRECOMPUTED, STRAIGHT_LINE, NONE }

final class RouteOutcome {
    final RouteKind kind;
    final List<double[]> line;      // [lat, lon]
    final double distanceM;
    final double durationS;
    final String routeId;
    final String packageId;
    final String dataVintageUtc;
    final String reason;
    final String message;

    private RouteOutcome(RouteKind kind, List<double[]> line, double distanceM, double durationS,
                         String routeId, String packageId, String dataVintageUtc,
                         String reason, String message) {
        this.kind = kind; this.line = line; this.distanceM = distanceM; this.durationS = durationS;
        this.routeId = routeId; this.packageId = packageId; this.dataVintageUtc = dataVintageUtc;
        this.reason = reason; this.message = message;
    }

    boolean isRoute() { return kind == RouteKind.PRECOMPUTED; }

    static RouteOutcome precomputed(PrecomputedRoute r, OfflinePackage p) {
        List<double[]> line = new ArrayList<>(r.coords.size());
        for (double[] c : r.coords) line.add(new double[]{c[1], c[0]});
        String mins = String.format(java.util.Locale.ROOT, "%d", Math.max(1, Math.round(r.durationS / 60.0)));
        return new RouteOutcome(RouteKind.PRECOMPUTED, Collections.unmodifiableList(line), r.distanceM, r.durationS,
                r.routeId, p.manifest.packageId, p.manifest.dataVintageUtc, null,
                "Trasa wstępnie policzona: " + Math.round(r.distanceM) + " m · ok. " + mins
                        + " min · dane " + p.manifest.dataVintageUtc + " (bez turn-by-turn i auto-reroutingu)");
    }

    static RouteOutcome straight(double startLat, double startLon, double targetLat, double targetLon) {
        double d = GpsGate.distance(startLat, startLon, targetLat, targetLon);
        List<double[]> line = Collections.unmodifiableList(Arrays.asList(new double[]{startLat, startLon}, new double[]{targetLat, targetLon}));
        return new RouteOutcome(RouteKind.STRAIGHT_LINE, Collections.unmodifiableList(line), d, 0,
                null, null, null, "BRAK_TRASY_W_PAKIETIE",
                "Brak trasy w pakiecie · linia prosta " + Math.round(d) + " m — to nie jest trasa (radar/dystans)");
    }

    static RouteOutcome none(String reason, String message) {
        return new RouteOutcome(RouteKind.NONE, Collections.emptyList(), 0, 0, null, null, null, reason, message);
    }
}

final class OfflineRouting {
    private OfflineRouting() {}

    /**
     * Zwraca trasę tylko z pakietu (profil foot, etap i końce zgodne). Bez pakietu lub po wygaśnięciu
     * nie zwraca linii udającej trasę; linia prosta jest osobnym, oznaczonym wynikiem.
     */
    static RouteOutcome resolve(OfflinePackage pkg, double startLat, double startLon,
                               double targetLat, double targetLon, int stage, long nowMillis) {
        if (!GpsGate.valid(startLat, startLon) || !GpsGate.valid(targetLat, targetLon))
            return RouteOutcome.none("ZLE_WSPOLRZEDNE", "Nieprawidłowe współrzędne startu lub celu");
        if (pkg == null)
            return RouteOutcome.none("BRAK_PAKIETU", "Brak pakietu offline dla tego obszaru · radar i dystans prostej działają lokalnie");
        if (pkg.isExpired(nowMillis))
            return RouteOutcome.none("WYGASNIE", "Pakiet offline wygasł (" + pkg.manifest.expiresUtc()
                    + ") · odświeżenie po zgodzie; brak trasy");
        List<PrecomputedRoute> routes;
        try {
            routes = pkg.routes();
        } catch (OfflineException e) {
            return RouteOutcome.none("USZKODZONY_PAKIET", "Pakiet offline jest uszkodzony: " + e.getMessage());
        }
        PrecomputedRoute best = null;
        for (PrecomputedRoute r : routes) {
            if (!r.matches(stage, startLat, startLon, targetLat, targetLon)) continue;
            if (best == null || r.distanceM < best.distanceM
                    || (r.distanceM == best.distanceM && r.routeId.compareTo(best.routeId) < 0)) best = r;
        }
        if (best != null) return RouteOutcome.precomputed(best, pkg);
        return RouteOutcome.straight(startLat, startLon, targetLat, targetLon);
    }
}