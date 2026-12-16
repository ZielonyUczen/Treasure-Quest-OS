package pl.treasurequest.player;

import org.junit.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

public class OfflineHttpSourceTest {
    @Test(expected = IllegalArgumentException.class)
    public void rejectsPlainHttp() {
        new OfflineHttpSource("http://example.invalid/pkg", "test", new AtomicBoolean(false));
    }

    @Test
    public void rejectsTraversalPath() throws Exception {
        OfflineHttpSource source = new OfflineHttpSource("https://example.invalid/pkg", "test", new AtomicBoolean(false));
        try {
            source.open("../manifest.json");
            fail("should reject traversal");
        } catch (java.io.IOException expected) {
            assertTrue(expected.getMessage().contains("ścieżka"));
        }
    }

    @Test(expected = java.io.IOException.class)
    public void rejectsEmptyPath() throws Exception {
        OfflineHttpSource source = new OfflineHttpSource("https://example.invalid/pkg", "test", new AtomicBoolean(false));
        source.open("");
    }
}