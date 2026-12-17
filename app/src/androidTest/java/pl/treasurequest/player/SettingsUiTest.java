package pl.treasurequest.player;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static org.hamcrest.Matchers.containsString;

/**
 * Regression for L-22: settings item 4 must open the version dialog, not the
 * P7.5 CAMERA info dialog. The test clicks the launcher settings row, picks
 * "Informacje o wersji" and checks the candidate build marker.
 */
@RunWith(AndroidJUnit4.class)
public class SettingsUiTest {
    private SharedPreferences prefs;

    @Before
    public void setup() {
        Context c = InstrumentationRegistry.getInstrumentation().getTargetContext();
        prefs = c.getSharedPreferences("MainActivity", Context.MODE_PRIVATE);
        prefs.edit().clear().commit();
    }

    @After
    public void cleanup() {
        prefs.edit().clear().commit();
    }

    private void awaitFocus(ActivityScenario<MainActivity> scenario, String name) throws Exception {
        long deadline = SystemClock.elapsedRealtime() + 30000L;
        while (SystemClock.elapsedRealtime() < deadline) {
            final boolean[] focused = {false};
            scenario.onActivity(a -> focused[0] = a.hasWindowFocus() && !a.getWindow().getDecorView().isLayoutRequested());
            if (focused[0]) return;
            SystemClock.sleep(250);
        }
        throw new AssertionError("Activity did not gain stable window focus: " + name);
    }

    @Test
    public void settingsVersionShowsVersionDialog() throws Exception {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            awaitFocus(scenario, "settings-launch");
            onView(withText("Ustawienia")).perform(scrollTo(), click());
            onView(withText("Informacje o wersji")).inRoot(isDialog()).perform(click());
            onView(withText(containsString("P11/P12 candidate"))).inRoot(isDialog()).check(matches(isDisplayed()));
            onView(withText("OK")).inRoot(isDialog()).perform(click());
        }
    }
}
