package dev.android.dynamicisland.island.graphics;

import static org.junit.Assert.*;
import org.junit.Test;

public class FramePacerTest {
    private static final long MS = 1_000_000L;
    private static final long START = 1_000 * MS;

    @Test public void limitedCallbacksCanRequestTheTargetVsyncDespiteTimerJitter() {
        for (int hz : new int[] {60, 120}) {
            for (boolean interactive : new boolean[] {false, true}) {
                FramePacer pacer = new FramePacer();
                int stride = hz / (interactive ? 60 : 30);
                assertTrue(pacer.allow(true, interactive, START));
                for (int i = 0; i < hz; i += stride) {
                    long previous = START + i * 1_000_000_000L / hz;
                    long target = START + (i + stride) * 1_000_000_000L / hz;
                    // 2 ms spent drawing, then the delayed wake-up itself arrives 3 ms late.
                    long now = previous + 2 * MS;
                    long wake = now + pacer.callbackDelayMillis(interactive, now) * MS + 3 * MS;
                    assertTrue(wake < target);
                    for (int j = 1; j < stride; j++) {
                        assertFalse(pacer.allow(true, interactive, START + (i + j) * 1_000_000_000L / hz));
                    }
                    assertTrue(pacer.allow(true, interactive, target));
                }
            }
        }
    }

    @Test public void interactionCanPromoteAnAmbientFrameWithoutBreakingTheRenderBudget() {
        FramePacer pacer = new FramePacer();
        assertTrue(pacer.allow(true, false, START));
        assertTrue(pacer.callbackDelayMillis(true, START) < pacer.callbackDelayMillis(false, START));
        assertFalse(pacer.allow(true, true, START + 8 * MS));
        assertTrue(pacer.allow(true, true, START + 16_666_667L));
        assertFalse(pacer.allow(true, false, START + 33_333_333L));
        assertTrue(pacer.allow(true, false, START + 50 * MS));
    }

    @Test public void unguardedShadeCallbacksKeepTheFullDelayAndUncappedFramesAreNeverSkipped() {
        FramePacer pacer = new FramePacer();
        assertTrue(pacer.allow(false, false, START));
        assertEquals(33, pacer.delayMillis(true, false, START));
        assertEquals(16, pacer.delayMillis(true, true, START));
        assertEquals(0, pacer.delayMillis(false, false, START));
        for (int i = 1; i <= 120; i++) {
            assertTrue(pacer.allow(false, true, START + i * 1_000_000_000L / 120));
        }
        pacer.reset();
        assertEquals(0, pacer.callbackDelayMillis(false, START + 1_001 * MS));
        assertTrue(pacer.allow(true, false, START + 1_001 * MS));
    }
}
