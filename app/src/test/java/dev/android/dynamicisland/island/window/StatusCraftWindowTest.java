package dev.android.dynamicisland.island.window;

import static org.junit.Assert.*;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Region;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.View;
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
import org.robolectric.shadows.ShadowSystemClock;
import org.robolectric.util.ReflectionHelpers;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w384dp-h800dp-mdpi")
public class StatusCraftWindowTest {
    @Test public void widePopupCannotPaintOrReceiveInputInTheReservedStrip() {
        var context = RuntimeEnvironment.getApplication();
        ModuleSettings.configurePreview(ModuleSettings.openStore(context));
        IslandWindow window = new IslandWindow(context, IslandHost.NONE, null);
        View root = ReflectionHelpers.getField(window, "root");
        window.setWindowHeight(160);
        root.measure(View.MeasureSpec.makeMeasureSpec(384, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(160, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 384, 160);
        window.view.setGeometry(384, 192, 66, 0, false);
        IslandItem item = new IslandItem("power");
        item.kind = IslandItem.Kind.EVENT;
        item.title = item.compactLabel = "Power saving";
        item.trailing = IslandItem.Trailing.TEXT;
        item.trailingText = "Off";
        item.fullWidth = true;
        window.view.setItems(List.of(item));
        for (int i = 0; i < 90; i++) {
            ShadowSystemClock.advanceBy(Duration.ofMillis(16));
            window.view.doFrame(SystemClock.uptimeMillis() * 1_000_000L);
            Choreographer.getInstance().removeFrameCallback(window.view);
        }
        // A strip temporarily extending through the pill simulates overshoot or a live position change.
        window.setReservedTop(66);
        Region touches = ReflectionHelpers.getField(window, "touchRegion");
        assertFalse(touches.contains(192, 59));
        assertTrue(touches.contains(192, 74));
        Bitmap shot = Bitmap.createBitmap(384, 160, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(shot));
        for (int y = 0; y < 66; y++) {
            for (int x = 0; x < 384; x++) assertEquals(Color.TRANSPARENT, shot.getPixel(x, y));
        }
        assertTrue(Color.alpha(shot.getPixel(192, 74)) > 0);
        window.setReservedTop(0);
        assertTrue(touches.contains(192, 59));
        root.draw(new Canvas(shot));
        assertTrue(Color.alpha(shot.getPixel(192, 59)) > 0);
    }
}
