package pl.treasurequest.player;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.SystemClock;
import java.util.Collections;
import java.util.Set;
import org.godotengine.godot.Godot;
import org.godotengine.godot.GodotActivity;
import org.godotengine.godot.plugin.GodotPlugin;
import org.godotengine.godot.plugin.UsedByGodot;

public final class KingdomActivity extends GodotActivity {
    private static final int GPS_REQUEST = 481;
    private LivePosition position;

    @Override public Set<GodotPlugin> getHostPlugins(Godot engine) {
        if (position == null) position = new LivePosition(engine);
        return Collections.singleton(position);
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == GPS_REQUEST && position != null && position.enabled) position.start(false);
    }

    @Override protected void onPause() {
        if (position != null) position.unsubscribe();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (position != null && position.enabled) position.start(false);
    }

    public final class LivePosition extends GodotPlugin implements LocationListener {
        private volatile HarpProjection.Fix fix;
        private volatile String status = "off";
        private boolean enabled;
        private double anchorLat = Double.NaN, anchorLon;
        private LocationManager manager;

        LivePosition(Godot godot) { super(godot); }
        @Override public String getPluginName() { return "HarpLive"; }

        @UsedByGodot public void follow(boolean on) {
            runOnUiThread(() -> {
                enabled = on;
                anchorLat = Double.NaN;
                unsubscribe();
                if (on) start(true);
            });
        }

        private void unsubscribe() {
            if (manager != null) manager.removeUpdates(this);
            manager = null;
            fix = null;
            status = enabled ? "waiting" : "off";
        }

        private void start(boolean ask) {
            if (!enabled || manager != null || !getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) return;
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                status = "permission";
                if (ask) requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION}, GPS_REQUEST);
                return;
            }
            try {
                manager = getSystemService(LocationManager.class);
                if (manager == null || manager.getProvider(LocationManager.GPS_PROVIDER)==null) {
                    status = "disabled";
                    return;
                }
                status = manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ? "waiting" : "disabled";
                manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this);
            } catch (SecurityException | IllegalArgumentException ex) {
                status = "permission";
                manager = null;
            }
        }

        @Override public void onLocationChanged(Location location) {
            if (!enabled || manager == null) return;
            long time = location.getElapsedRealtimeNanos()/1000000L;
            if (fix != null && time <= fix.time) return;
            boolean first = Double.isNaN(anchorLat);
            double lat = location.getLatitude(), lon = location.getLongitude();
            HarpProjection.Fix next = HarpProjection.project(lat, lon, first ? lat : anchorLat, first ? lon : anchorLon,
                    location.getAccuracy(), time, SystemClock.elapsedRealtime());
            if (first && next != null) { anchorLat = lat; anchorLon = lon; }
            status = next == null ? "weak" : next.inside() ? "waiting" : "outside";
            fix = next != null && next.inside() ? next : null;
        }
        @Override public void onProviderDisabled(String name) { fix=null; status="disabled"; }
        @Override public void onProviderEnabled(String name) { status="waiting"; }
        @Override public void onStatusChanged(String name, int code, Bundle extras) {}

        @UsedByGodot public String sample() {
            HarpProjection.Fix f = fix;
            if (f == null) return status;
            if (!f.fresh(SystemClock.elapsedRealtime())) return "stale";
            return f.east + "," + f.south + "," + Math.round(f.accuracy);
        }
    }
}
