package dev.android.dynamicisland.island;

/** Limits for a camera-anchored row alongside an independently drawn status bar. */
final class StatusBarClearance {
    private StatusBarClearance() {}

    static int rowBottom(int inset, int cutoutBottom, int measuredBarBottom, float fallbackHeight) {
        int bottom = Math.max(inset, Math.max(cutoutBottom, measuredBarBottom));
        if (inset <= 0 && measuredBarBottom <= 0) bottom = Math.max(bottom, (int) Math.ceil(fallbackHeight));
        return bottom;
    }

    // Keep the camera inside the slot even if the user has calibrated it far off centre.
    static int left(int screenWidth, int percent, float cameraX, float thickness) {
        return Math.max(0, Math.min(Math.round(screenWidth * percent / 100f),
                (int) Math.floor(cameraX - thickness)));
    }

    static int right(int screenWidth, float cameraX, float thickness, float density) {
        return Math.min(screenWidth, (int) Math.ceil(cameraX + thickness / 2f + 4f * density));
    }
}
