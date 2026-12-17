package pl.treasurequest.player;

/** Same local metre grid as tools_harp.py. No field mission authority. */
final class HarpProjection {
    static final class Fix {
        final double east, south, accuracy;
        final long time;
        Fix(double east, double south, double accuracy, long time) {
            this.east = east;
            this.south = south;
            this.accuracy = accuracy;
            this.time = time;
        }
        boolean fresh(long now) {
            return now >= time && now - time <= GpsGate.MAX_AGE;
        }
        boolean inside() {
            return Math.max(Math.abs(east), Math.abs(south)) + accuracy <= 309;
        }
    }

    static Fix project(double lat, double lon, double accuracy, long time, long now) {
        if (!Double.isFinite(lat) || !Double.isFinite(lon) || Math.abs(lat)>90 || Math.abs(lon)>180
                || !(accuracy>0 && accuracy<=GpsGate.MAX_ACCURACY) || time<0) return null;
        Fix f = new Fix((lon+0.0)*69300, (0-lat)*111200, accuracy, time);
        return f.fresh(now) ? f : null;
    }
}
