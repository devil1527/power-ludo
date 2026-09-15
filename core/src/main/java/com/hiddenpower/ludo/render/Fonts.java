package com.hiddenpower.ludo.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;

/**
 * Central font factory. Generates crisp BitmapFonts from a bundled TTF via FreeType,
 * so text is smooth at any size instead of the blocky default bitmap font.
 * <p>Falls back to the default BitmapFont if the TTF is missing.</p>
 */
public final class Fonts {

    private static final String FONT_PATH = "fonts/main.ttf";

    /** Extended character set: ASCII + common Unicode symbols used in UI text. */
    private static final String CHARS =
        FreeTypeFontGenerator.DEFAULT_CHARS + "\u2014\u2013\u2190\u2192\u2191\u2193\u2022\u00b7\u2605\u2606\u2713\u2717\u00ab\u00bb\u2018\u2019\u201c\u201d";

    private Fonts() { }

    /**
     * Generates a crisp font at the given pixel size with a subtle dark border for legibility.
     * The caller owns the returned BitmapFont and must dispose it.
     */
    public static BitmapFont generate(int sizePx, Color color, boolean withBorder) {
        try {
            FreeTypeFontGenerator gen = new FreeTypeFontGenerator(Gdx.files.internal(FONT_PATH));
            FreeTypeFontParameter param = new FreeTypeFontParameter();
            param.size = sizePx;
            param.characters = CHARS;
            param.color = color != null ? color : Color.WHITE;
            param.minFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
            param.magFilter = com.badlogic.gdx.graphics.Texture.TextureFilter.Linear;
            if (withBorder) {
                param.borderWidth = Math.max(1f, sizePx * 0.04f);
                param.borderColor = new Color(0f, 0f, 0f, 0.55f);
            }
            param.shadowOffsetX = 1;
            param.shadowOffsetY = 1;
            param.shadowColor = new Color(0f, 0f, 0f, 0.35f);
            BitmapFont font = gen.generateFont(param);
            gen.dispose();
            return font;
        } catch (Exception e) {
            Gdx.app.error("Fonts", "Failed to generate TTF font, using default: " + e.getMessage());
            BitmapFont fallback = new BitmapFont();
            if (color != null) fallback.setColor(color);
            return fallback;
        }
    }

    /** Convenience: white font of the given size with border. */
    public static BitmapFont generate(int sizePx) {
        return generate(sizePx, Color.WHITE, true);
    }
}
