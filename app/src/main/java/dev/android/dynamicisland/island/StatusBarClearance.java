package dev.android.dynamicisland.island;

/** Geometry for status bars drawn in a separate window, whose individual icons System UI cannot move. */
final class StatusBarClearance {
    // Allow for the compact touch padding (4 dp), animated stretch and the pill outline.
    private static final float GAP_DP = 6f;

    private StatusBarClearance() {}

    static int reservedTop(int inset, int cutoutBottom, int measuredBarBottom, float fallbackHeight,
                           int extraDp, float density) {
        int bottom = Math.max(inset, Math.max(cutoutBottom, measuredBarBottom));
        // A cutout alone need not span the whole row. Insets may be absent before the window attaches.
        if (inset <= 0 && measuredBarBottom <= 0) bottom = Math.max(bottom, (int) Math.ceil(fallbackHeight));
        return bottom + (int) Math.ceil(Math.max(0, extraDp) * density);
    }

    static float centerY(int reservedTop, float thickness, float density) {
        return reservedTop + GAP_DP * density + thickness / 2f;
    }
}
