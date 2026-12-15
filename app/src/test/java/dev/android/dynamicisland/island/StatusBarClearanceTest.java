package dev.android.dynamicisland.island;

import static org.junit.Assert.*;
import org.junit.Test;

public class StatusBarClearanceTest {
    @Test public void clipOnlyTheIconRowAndAllowFullCardsBelowIt() {
        assertEquals(180, StatusBarClearance.rowBottom(180, 125, 174, 120f));
        assertEquals(190, StatusBarClearance.rowBottom(180, 190, 174, 120f));
        assertEquals(205, StatusBarClearance.rowBottom(180, 125, 205, 120f));
        assertEquals(121, StatusBarClearance.rowBottom(0, 88, 0, 120.5f));
        assertEquals(150, StatusBarClearance.rowBottom(0, 150, 0, 120f));
    }

    @Test public void screenshotLeavesTimeAndNetworkSpeedClearAtEveryPillHeight() {
        // 1536 px screenshot. Clock and notification end around x=272, network speed begins near x=883.
        for (float density : new float[]{3.5f, 3.75f, 4f, 4.25f}) {
            for (int pct = -20; pct <= 40; pct++) {
                float thickness = 30f * density * (1 + pct / 100f);
                int left = StatusBarClearance.left(1536, 21, 768, thickness);
                int right = StatusBarClearance.right(1536, 768, thickness, density);
                assertTrue(left > 272);
                assertTrue(right < 883);
                assertTrue(left <= 768 - thickness / 2);
                assertTrue(right >= 768 + thickness / 2);
            }
        }
    }

    @Test public void calibrationKeepsTheCameraInsideTheSlot() {
        assertEquals(30, StatusBarClearance.left(384, 35, 60, 30));
        assertEquals(0, StatusBarClearance.left(384, 35, 24, 30));
        assertEquals(384, StatusBarClearance.right(384, 380, 30, 1));
    }
}
