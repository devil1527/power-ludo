package com.hiddenpower.ludo.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import java.util.HashMap;
import java.util.Map;

/**
 * Loads Kenney CC0 button/panel textures and draws them as scalable nine-patches,
 * so menus use real game-style graphics instead of flat rectangles.
 * <p>Textures load lazily (needs a GL context). Colors: blue, green, red, yellow, grey.</p>
 */
public final class UiSkin {

    private static final Map<String, Texture> textures = new HashMap<>();
    private static final Map<String, NinePatch> patches = new HashMap<>();
    private static boolean loaded = false;

    private UiSkin() { }

    /** Lazily loads the button/panel textures and builds nine-patches. */
    private static void ensureLoaded() {
        if (loaded) return;
        String[] colors = { "blue", "green", "red", "yellow", "grey" };
        for (String c : colors) {
            loadPatch(c + "_button", "assets/ui/" + c + "_button00.png", 8, 8, 8, 12);
            loadPatch(c + "_panel", "assets/ui/" + c + "_panel.png", 12, 12, 12, 12);
        }
        loaded = true;
    }

    private static void loadPatch(String key, String path, int l, int r, int t, int b) {
        try {
            Texture tex = new Texture(Gdx.files.internal(path));
            tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            textures.put(key, tex);
            patches.put(key, new NinePatch(tex, l, r, t, b));
        } catch (Exception e) {
            Gdx.app.error("UiSkin", "Failed to load " + path + ": " + e.getMessage());
        }
    }

    /** Draws a button of the given color. Falls back silently if the texture is missing. */
    public static void drawButton(SpriteBatch batch, String color, float x, float y, float w, float h) {
        ensureLoaded();
        NinePatch np = patches.get(color + "_button");
        if (np != null) np.draw(batch, x, y, w, h);
    }

    /** Draws a panel of the given color. */
    public static void drawPanel(SpriteBatch batch, String color, float x, float y, float w, float h) {
        ensureLoaded();
        NinePatch np = patches.get(color + "_panel");
        if (np != null) np.draw(batch, x, y, w, h);
    }

    /** Returns true if a texture set is available (assets loaded successfully). */
    public static boolean isAvailable() {
        ensureLoaded();
        return patches.containsKey("blue_button");
    }

    /** Disposes all loaded textures. */
    public static void dispose() {
        for (Texture t : textures.values()) t.dispose();
        textures.clear();
        patches.clear();
        loaded = false;
    }
}
