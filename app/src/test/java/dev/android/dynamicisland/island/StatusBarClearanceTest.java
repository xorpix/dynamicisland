package dev.android.dynamicisland.island;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class StatusBarClearanceTest {
    @Test public void usesTheLowestEdgeOfTheBarAndCutout() {
        assertEquals(180, StatusBarClearance.reservedTop(180, 125, 174, 120f, 0, 4f));
        assertEquals(190, StatusBarClearance.reservedTop(180, 190, 174, 120f, 0, 4f));
        assertEquals(205, StatusBarClearance.reservedTop(180, 125, 205, 120f, 0, 4f));
        assertEquals(264, StatusBarClearance.reservedTop(180, 125, 174, 120f, 21, 4f));
    }

    @Test public void preAttachFallbackAndOldNegativeOffsetCannotMoveThePillIntoTheBar() {
        assertEquals(121, StatusBarClearance.reservedTop(0, 88, 0, 120.5f, -16, 4f));
        assertEquals(150, StatusBarClearance.reservedTop(0, 150, 0, 120f, -1, 4f));
        assertEquals(129, StatusBarClearance.reservedTop(120, 88, 0, 120f, 3, 2.75f));
    }

    @Test public void allSizesLeaveTheFourDpCompactTouchPaddingBelowTheReservedStrip() {
        for (float density : new float[] {1, 2.625f, 3.5f, 4f}) {
            for (int pct = -20; pct <= 40; pct++) {
                float thickness = 30f * density * (1 + pct / 100f);
                for (int extra = 0; extra <= 64; extra++) {
                    int top = StatusBarClearance.reservedTop(180, 120, 170, 120, extra, density);
                    float center = StatusBarClearance.centerY(top, thickness, density);
                    assertTrue(center - thickness / 2f - 4 * density >= top);
                }
            }
        }
    }
}
