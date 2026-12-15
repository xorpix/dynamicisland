package dev.android.dynamicisland.island.window;

import static org.junit.Assert.*;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.Region;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.View;
import android.widget.FrameLayout;
import dev.android.dynamicisland.island.graphics.GlyphIcon;
import dev.android.dynamicisland.island.model.IslandItem;
import dev.android.dynamicisland.island.view.IslandHost;
import dev.android.dynamicisland.settings.ModuleSettings;
import java.time.Duration;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowChoreographer;
import org.robolectric.shadows.ShadowSystemClock;
import org.robolectric.util.ReflectionHelpers;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "en-rUS-w384dp-h800dp-mdpi")
public class StatusCraftWindowTest {
    // The clock and notification icons occupy the left edge. Network speed starts just past the camera.
    private static final int WIDTH = 384, HEIGHT = 160, CX = 192, CY = 22;
    private static final int ROW = 45, LEFT = 81, RIGHT = 212;

    private static final class Fixture implements AutoCloseable {
        final IslandWindow window;
        final FrameLayout root;
        final SharedPreferences prefs;
        final Region touches;
        final Bitmap image = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        final int[] pixels = new int[WIDTH * ROW];

        Fixture(boolean iMotion, boolean alwaysVisible) {
            ShadowChoreographer.setFrameDelay(Duration.ofMillis(16));
            ShadowChoreographer.setPaused(true);
            var context = RuntimeEnvironment.getApplication();
            prefs = context.getSharedPreferences("statuscraft-test", 0);
            prefs.edit().clear().putBoolean(ModuleSettings.KEY_I_MODE, iMotion)
                    .putBoolean(ModuleSettings.KEY_ALWAYS_VISIBLE, alwaysVisible)
                    .putBoolean(ModuleSettings.KEY_AMBIENT_GLOW, false)
                    .putInt(ModuleSettings.KEY_PILL_OUTLINE, ModuleSettings.PILL_OUTLINE_NONE).commit();
            ModuleSettings.configurePreview(prefs);
            window = new IslandWindow(context, IslandHost.NONE, null);
            root = ReflectionHelpers.getField(window, "root");
            touches = ReflectionHelpers.getField(window, "touchRegion");
            window.setWindowHeight(HEIGHT);
            root.measure(View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(HEIGHT, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, WIDTH, HEIGHT);
            window.view.setGeometry(WIDTH, CX, CY, 16, false);
            window.setStatusCraft(ROW, LEFT, RIGHT);
        }

        void drawAfter(int frames) {
            for (int i = 0; i < frames; i++) {
                ShadowSystemClock.advanceBy(Duration.ofMillis(16));
                window.view.doFrame(SystemClock.uptimeMillis() * 1_000_000L);
                Choreographer.getInstance().removeFrameCallback(window.view);
            }
            window.invalidateTouchRegion();
            image.eraseColor(Color.TRANSPARENT);
            root.draw(new Canvas(image));
            image.getPixels(pixels, 0, WIDTH, 0, 0, WIDTH, ROW);
        }

        void assertIconColumnsClear() {
            for (int y = 0; y < ROW; y++) {
                for (int x = 0; x < WIDTH; x++) {
                    if ((x < LEFT || x >= RIGHT) && pixels[y * WIDTH + x] != Color.TRANSPARENT) {
                        fail("Island painted over a status icon at " + x + ", " + y);
                    }
                }
            }
            assertFalse(new Region(touches).op(0, 0, LEFT, ROW, Region.Op.INTERSECT));
            assertFalse(new Region(touches).op(RIGHT, 0, WIDTH, ROW, Region.Op.INTERSECT));
        }

        void assertLensCovered() {
            for (int y = -8; y <= 8; y++) {
                for (int x = -8; x <= 8; x++) {
                    if (x * x + y * y <= 64) assertEquals(Color.BLACK, image.getPixel(CX + x, CY + y));
                }
            }
        }

        @Override public void close() {
            Choreographer.getInstance().removeFrameCallback(window.view);
            image.recycle();
            prefs.edit().clear().commit();
            ModuleSettings.configurePreview(prefs);
        }
    }

    private static IslandItem power() {
        IslandItem item = new IslandItem("power");
        item.kind = IslandItem.Kind.EVENT;
        item.icon = GlyphIcon.of(GlyphIcon.Kind.POWER_SAVE);
        item.title = item.compactLabel = "Power saving";
        item.trailing = IslandItem.Trailing.TEXT;
        item.trailingText = "Off";
        item.fullWidth = true;
        return item;
    }

    private static void checkActivePills(boolean iMotion) {
        try (Fixture f = new Fixture(iMotion, false)) {
            IslandItem primary = power();
            f.window.view.setItems(List.of(primary));
            assertEquals(iMotion, f.window.view.usesIMotion());
            for (int frames : new int[]{2, 4, 8, 16, 90}) {
                f.drawAfter(frames);
                f.assertIconColumnsClear();
            }
            f.assertLensCovered();
            assertTrue(f.touches.contains(CX, CY));
            int text = 0;
            for (int y = CY - 9; y <= CY + 9; y++) {
                for (int x = CX - 44; x < CX - 9; x++) {
                    if (Color.red(f.image.getPixel(x, y)) > 150) text++;
                }
            }
            assertTrue("The value must be readable on the left of the lens", text > 8);

            // Add the second item after landing, so the classic split needs no delayed callback.
            IslandItem other = new IslandItem("torch");
            other.kind = IslandItem.Kind.EVENT;
            other.icon = GlyphIcon.of(GlyphIcon.Kind.TORCH);
            other.title = "Flashlight";
            f.window.view.setItems(List.of(primary, other));
            for (int frames : new int[]{3, 5, 12, 100}) {
                f.drawAfter(frames);
                f.assertIconColumnsClear();
            }
            f.assertLensCovered();
            // Scan the actual rendered row from the lens to the left, across the gap into the bubble.
            int x = CX;
            while (x >= LEFT && Color.alpha(f.image.getPixel(x, CY)) > 128) x--;
            int mainLeft = x + 1;
            while (x >= LEFT && Color.alpha(f.image.getPixel(x, CY)) <= 128) x--;
            int bubbleRight = x;
            while (x >= LEFT && Color.alpha(f.image.getPixel(x, CY)) > 128) x--;
            assertTrue("Main pill still wraps the camera", mainLeft < CX - 20);
            assertTrue("A separate bubble fits to the left", bubbleRight - x >= 24);
            assertTrue(f.touches.contains((bubbleRight + x + 1) / 2, CY));
            assertTrue(f.touches.contains(CX, CY));

            f.window.view.setItems(List.of(primary));
            f.window.setStatusCraft(0, 0, 0);
            f.drawAfter(130);
            RectF normal = new RectF();
            f.window.view.getCoverageBounds(normal);
            assertEquals(CX, normal.centerX(), 1f);
            assertTrue("Normal full-width popup returns", normal.left < LEFT && normal.right > RIGHT);
            assertTrue(f.touches.contains(RIGHT + 15, CY));
            assertEquals(255, Color.alpha(f.image.getPixel(RIGHT + 15, CY)));

            // Change the setting live. The outgoing full-width layer cannot wait for the next spring tick.
            f.window.setStatusCraft(ROW, LEFT, RIGHT);
            f.drawAfter(0);
            f.assertIconColumnsClear();
        }
    }

    @Test public void classicKeepsCameraAndMovesSecondaryLeft() { checkActivePills(false); }
    @Test public void iMotionKeepsCameraAndMovesSecondaryLeft() { checkActivePills(true); }

    @Test public void idleCameraRemainsCoveredWithoutTakingTouches() {
        for (boolean iMotion : new boolean[]{false, true}) {
            try (Fixture f = new Fixture(iMotion, true)) {
                f.window.view.setItems(List.of());
                f.drawAfter(120);
                f.assertIconColumnsClear();
                f.assertLensCovered();
                assertTrue(f.touches.isEmpty());
            }
        }
    }

    @Test public void wideLayersCanFillBothSidesBelowTheIconRow() {
        try (Fixture f = new Fixture(false, false)) {
            View layer = new View(f.root.getContext());
            layer.setBackgroundColor(Color.BLUE);
            f.root.addView(layer, WIDTH, HEIGHT);
            layer.layout(0, 0, WIDTH, HEIGHT);
            f.drawAfter(0);
            f.assertIconColumnsClear();
            assertEquals(Color.BLUE, f.image.getPixel(CX, CY));
            assertEquals(Color.BLUE, f.image.getPixel(5, ROW));
            assertEquals(Color.BLUE, f.image.getPixel(WIDTH - 5, ROW));
        }
    }
}
