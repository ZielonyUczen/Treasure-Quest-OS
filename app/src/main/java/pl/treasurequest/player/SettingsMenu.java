package pl.treasurequest.player;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import java.util.function.Consumer;

/** Settings presentation and typed navigation. Gameplay and persistence remain in their owners. */
final class SettingsMenu {
    enum Action {
        AUDIO("Audio i animacje"),
        THEME("Motyw graficzny"),
        GPS_DIAGNOSTICS("Diagnostyka GPS"),
        EXPORT_CSV("Eksport CSV"),
        VERSION("Informacje o wersji"),
        FIELD_CALIBRATION("Zaawansowane: kalibracja terenowa"),
        EXPORT_ADVENTURE("Eksport przygody GPS"),
        CAMERA("Zadania kamerowe QR"),
        BACKUP("Kopia zapasowa danych"),
        RESTORE("Przywróć kopię zapasową");

        final String label;
        Action(String label) { this.label = label; }
    }

    private SettingsMenu() {}

    static void show(Activity activity, Consumer<Action> dispatch) {
        Action[] actions = Action.values();
        String[] labels = new String[actions.length];
        for (int i = 0; i < actions.length; i++) labels[i] = actions[i].label;
        new AlertDialog.Builder(activity)
                .setTitle("Ustawienia")
                .setItems(labels, (dialog, which) -> dispatch.accept(actions[which]))
                .show();
    }

    static void showVersion(Activity activity) {
        String version;
        try {
            PackageInfo info = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            long code = Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
            version = "Wersja: " + info.versionName + " (build " + code + ")";
        } catch (PackageManager.NameNotFoundException e) {
            version = "Nie można odczytać wersji aplikacji.";
        }
        new AlertDialog.Builder(activity)
                .setTitle(Action.VERSION.label)
                .setMessage("Treasure Quest OS\n" + version + "\nP11/P12 candidate · 3D alpha\nAndroid · GPS · OSM · LAN\n© OpenStreetMap contributors (mapy)")
                .setPositiveButton("OK", null)
                .show();
    }
}
