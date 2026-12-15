package dev.android.dynamicisland.island.graphics;

/** A per-surface render budget. Time remains real elapsed time; skipped frames never slow down clocks or springs. */
public final class FramePacer {
    private static final long INTERACTIVE_NS = 1_000_000_000L / 60;
    private static final long CONTINUOUS_NS = 1_000_000_000L / 30;
    /** Vsync timestamps can differ by a few microseconds between refresh cycles. */
    private static final long TOLERANCE_NS = 100_000;
    /** Leave time for the main looper to request vsync before the target frame. */
    private static final long REQUEST_LEAD_NS = 4_000_000;
    private long lastRendered;

    public boolean allow(boolean limited, boolean interactive, long frameNanos) {
        long interval = interval(limited, interactive);
        if (lastRendered != 0 && frameNanos >= lastRendered && frameNanos - lastRendered + TOLERANCE_NS < interval) return false;
        lastRendered = frameNanos;
        return true;
    }

    /** Delay before requesting vsync. Floor rounding lets the display choose the next suitable frame. */
    public long delayMillis(boolean limited, boolean interactive, long nowNanos) {
        return remainingNanos(limited, interactive, nowNanos) / 1_000_000;
    }

    /**
     * The island checks the actual vsync time in allow(), so it can safely wake a little early.
     * Waiting the entire interval before requesting vsync can lose a full refresh to timer jitter.
     * Shade views that draw unconditionally still use delayMillis().
     */
    public long callbackDelayMillis(boolean interactive, long nowNanos) {
        return Math.max(0, remainingNanos(true, interactive, nowNanos) - REQUEST_LEAD_NS) / 1_000_000;
    }

    private long remainingNanos(boolean limited, boolean interactive, long nowNanos) {
        if (lastRendered == 0 || nowNanos < lastRendered) return 0;
        return Math.max(0, interval(limited, interactive) - (nowNanos - lastRendered));
    }

    public void reset() { lastRendered = 0; }

    private static long interval(boolean limited, boolean interactive) {
        return limited ? (interactive ? INTERACTIVE_NS : CONTINUOUS_NS) : 0;
    }
}
