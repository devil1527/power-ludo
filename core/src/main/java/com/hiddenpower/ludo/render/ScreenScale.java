package com.hiddenpower.ludo.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;

/**
 * Responsive layout system — the LibGDX equivalent of CSS media queries.
 *
 * <h3>How it works</h3>
 * <p>A fixed <em>virtual canvas</em> of {@value #VW} × {@value #VH} units is defined.
 * Every screen renders into this canvas using percentages of the virtual width/height
 * (equivalent to CSS {@code %}, {@code vw}, {@code vh} units).
 * A {@link FitViewport} then automatically scales and letterboxes that canvas to fit
 * <em>any</em> physical device screen — no hardcoded pixel values anywhere.</p>
 *
 * <h3>Usage (equivalent CSS shown in comments)</h3>
 * <pre>{@code
 * // In show():
 * camera   = ScreenScale.newCamera();
 * viewport = ScreenScale.newViewport(camera);
 *
 * // In render():
 * viewport.apply();
 * shapeRenderer.setProjectionMatrix(camera.combined);
 * spriteBatch.setProjectionMatrix(camera.combined);
 *
 * // In resize():
 * viewport.update(width, height, true);
 *
 * // Sizing (like CSS vw / vh):
 * float btnW = VW * 0.65f;    // 65vw
 * float btnH = VH * 0.085f;   // 8.5vh
 *
 * // Fonts (like CSS font-size: 12vw):
 * BitmapFont title = ScreenScale.font(VW * 0.12f, color, true);
 *
 * // Touch input — replaces the broken "float worldY = screenHeight - screenY":
 * Vector3 t = ScreenScale.unproject(viewport, screenX, screenY);
 * if (t.x >= btnX && t.x <= btnX + btnW && t.y >= btnY && t.y <= btnY + btnH) { ... }
 * }</pre>
 */
public final class ScreenScale {

    // ── Virtual canvas (portrait phone baseline) ───────────────────────────────
    /** Virtual screen width — equivalent to CSS {@code 100vw}. */
    public static final float VW = 480f;
    /** Virtual screen height — equivalent to CSS {@code 100vh}. */
    public static final float VH = 800f;

    private ScreenScale() {}

    // ── Viewport factory ───────────────────────────────────────────────────────

    /** Creates a new orthographic camera centred on the virtual canvas. */
    public static OrthographicCamera newCamera() {
        OrthographicCamera cam = new OrthographicCamera();
        cam.setToOrtho(false, VW, VH);
        return cam;
    }

    /**
     * Creates a {@link FitViewport} that maps the virtual canvas onto any physical
     * screen, letterboxing only if necessary (equivalent to CSS {@code aspect-ratio}).
     */
    public static FitViewport newViewport(OrthographicCamera camera) {
        return new FitViewport(VW, VH, camera);
    }

    // ── Font generation ────────────────────────────────────────────────────────

    /**
     * Generates a {@link BitmapFont} that appears at {@code virtualSize} units on the
     * virtual canvas.  The underlying texture is generated at the actual physical pixel
     * size for crisp rendering on every DPI — equivalent to CSS {@code font-size} in
     * {@code vw} with high-DPI support.
     *
     * @param virtualSize  size in virtual pixels (e.g. {@code VW * 0.12f} ≈ 57 units)
     * @param color        font colour
     * @param border       whether to add a dark stroke border
     */
    public static BitmapFont font(float virtualSize, Color color, boolean border) {
        // Scale up to physical pixels so the texture is sharp, then scale back down
        // so it renders at exactly `virtualSize` world units.
        float physicalScale = Gdx.graphics.getWidth() / VW;
        int   physicalPx    = Math.max(8, Math.round(virtualSize * physicalScale));
        BitmapFont f = Fonts.generate(physicalPx, color, border);
        f.getData().setScale(1f / physicalScale);
        return f;
    }

    // ── Touch coordinate conversion ────────────────────────────────────────────

    /**
     * Converts a raw Android/desktop touch coordinate (physical pixels, Y=0 at top)
     * to virtual canvas coordinates (Y=0 at bottom) — replaces every occurrence of
     * {@code float worldY = screenHeight - screenY} in the old code.
     */
    public static Vector3 unproject(FitViewport viewport, int screenX, int screenY) {
        Vector3 v = new Vector3(screenX, screenY, 0f);
        viewport.unproject(v);
        return v;
    }

    // ── Legacy stubs (kept so existing call-sites still compile) ──────────────
    /** @deprecated Use {@code VW * fraction} instead. */
    @Deprecated public static void  update(int w, int h) {}
    /** @deprecated Use {@code VW * fraction} or {@code VH * fraction} instead. */
    @Deprecated public static float dp(float v) { return v; }
    /** @deprecated Use {@link #font(float, Color, boolean)} instead. */
    @Deprecated public static int   sp(float v) { return (int) v; }
}
