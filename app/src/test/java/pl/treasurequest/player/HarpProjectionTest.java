package pl.treasurequest.player;

import org.junit.Test;
import static org.junit.Assert.*;

public class HarpProjectionTest {
    @Test public void mapMatchesOfflineMetreGrid() {
        HarpProjection.Fix fix = HarpProjection.project(0+.001,-0.0+.001,5,200,300);
        assertEquals(69.3,fix.east,.001);
        assertEquals(-111.2,fix.south,.001);
        assertTrue(fix.inside());
    }

    @Test public void localizationHasNoStaleOrInvalidSamples() {
        assertNull(HarpProjection.project(51,-.2,16,0,0));
        assertNull(HarpProjection.project(51,-.2,0,0,0));
        assertNull(HarpProjection.project(51,-.2,5,400,300));
        assertNull(HarpProjection.project(51,-.2,5,0,5001));
        assertNull(HarpProjection.project(Double.NaN,-.2,5,0,0));
        assertFalse(HarpProjection.project(51,-.2,5,0,0).fresh(5001));
    }

    @Test public void wholeAccuracyCircleMustFitOnMap() {
        assertFalse(HarpProjection.project(0,-0.0+306/69300.0,5,1,1).inside());
        assertFalse(HarpProjection.project(51.56,-.2,5,1,1).inside());
    }
}
