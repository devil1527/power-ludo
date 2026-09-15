package com.hiddenpower.ludo.render;

/**
 * Central screen-scale utility.
 *
 * <p>All UI sizes in this game were originally tuned for an 800×800 virtual canvas.
 * On real phones the physical pixel dimensions vary wildly (720×1280, 1080×2400, etc.).
 * This class computes a single {@code scale} factor that screens and renderers multiply
 * against every hardcoded size, keeping the layout proportional on every device.</p>
 *
 * <p>The reference dimension is 480 dp (the short side of a "normal" phone).
 * Using the <em>shorter</em> side of the screen means portrait phones scale up while
 * wide desktop windows don't over-inflate the UI.</p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * // In show() and resize():
 * ScreenScale.update(width, height);
 *
 * // When sizing anything:
 * float btnH = ScreenScale.dp(68);   // 68 "virtual dp" → real pixels
 * int  fontSize = ScreenScale.sp(40); // 40 "virtual sp" → real pixels
 * }</pre>
 */
public final class ScreenScale {

    /** Reference short-side in virtual pixels (matches the original 800px canvas at ~1.67× density). */
    private static final float REFERENCE = 480f;

    /** Computed scale factor; 1.0 on a 480-px-short screen, >1 on larger screens. */
    private static float scale = 1f;

    private ScreenScale() { }

    /**
     * Must be called whenever the screen size is known or changes
     * (typically in {@code show()} and {@code resize()}).
     */
    public static void update(int screenWidth, int screenHeight) {
        float shortSide = Math.min(screenWidth, screenHeight);
        scale = shortSide / REFERENCE;
    }

    /** Returns the current scale factor. */
    public static float getScale() { return scale; }

    /**
     * Converts a layout dimension given in "virtual dp" to real screen pixels.
     * Use for widths, heights, gaps, radii, etc.
     */
    public static float dp(float virtualDp) {
        return virtualDp * scale;
    }

    /**
     * Converts a font size given in "virtual sp" to a rounded integer pixel size
     * suitable for {@link Fonts#generate(int, com.badlogic.gdx.graphics.Color, boolean)}.
     */
    public static int sp(float virtualSp) {
        return Math.max(8, Math.round(virtualSp * scale));
    }
}
