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
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static org.hamcrest.Matchers.containsString;
import static org.junit.Assert.assertFalse;

/**
 * Runtime coverage for the P11 A3 Studio preview: the read-only dialog must open,
 * show validation warnings/errors and must not save or load a draft by itself.
 */
@RunWith(AndroidJUnit4.class)
public class StudioPreviewUiTest {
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

    private ActivityScenario<MainActivity> launchAndOpenEditor() throws Exception {
        ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class);
        awaitFocus(scenario, "studio-editor");
        onView(withText(containsString("Rozpocznij nową grę"))).perform(scrollTo(), click());
        onView(withText("Stwórz własny pakiet JSON")).inRoot(isDialog()).perform(scrollTo(), click());
        onView(withText("Demo bez GPS")).inRoot(isDialog()).perform(scrollTo(), click());
        return scenario;
    }

    @Test
    public void previewShowsWarningAndDoesNotSave() throws Exception {
        try (ActivityScenario<MainActivity> scenario = launchAndOpenEditor()) {
            onView(withText("Podgląd przygody")).perform(scrollTo(), click());
            onView(withText("Uwaga: Brak wprowadzenia fabularnego.")).inRoot(isDialog()).check(matches(isDisplayed()));
            onView(withText("Zamknij")).inRoot(isDialog()).perform(click());
            assertFalse("Preview musi być tylko odczytem: szkic nie może zostać zapisany",
                    prefs.contains("studio-field-draft"));
            assertFalse("Preview nie może wczytać przygody", prefs.contains("pack"));
        }
    }

    @Test
    public void invalidDraftIsNotSaved() throws Exception {
        try (ActivityScenario<MainActivity> scenario = launchAndOpenEditor()) {
            // The editor's first field is the adventure title; the template has a non-empty value.
            onView(withText("Tajemnica trzech kluczy")).perform(scrollTo());
            onView(withText("Tajemnica trzech kluczy")).perform(replaceText(""));
            onView(withText("Zapisz szkic")).perform(scrollTo(), click());
            assertFalse("Błąd walidacji nie może zapisać szkicu", prefs.contains("studio-field-draft"));
        }
    }
}