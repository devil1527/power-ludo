package com.hiddenpower.ludo.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * Pure ShapeRenderer-based UI skin — no external texture files needed.
 * Draws premium dark-themed buttons and panels with rounded rect approximations,
 * gold borders, and colour variants for different states.
 *
 * <p>Colors: yellow (gold/primary), blue, green, red, grey (disabled).</p>
 */
public final class UiSkin {

    private UiSkin() { }

    // ──────────── Button ────────────

    /**
     * Draws a premium styled button using a ShapeRenderer.
     * The ShapeRenderer must NOT be between begin/end when this is called.
     */
    public static void drawButtonSR(ShapeRenderer sr, String color, float x, float y, float w, float h) {
        float r = 10f;
        sr.begin(ShapeRenderer.ShapeType.Filled);

        // Shadow
        sr.setColor(new Color(0f, 0f, 0f, 0.35f));
        drawRR(sr, x + 3, y - 3, w, h, r);

        // Border
        sr.setColor(borderColor(color));
        drawRR(sr, x - 2, y - 2, w + 4, h + 4, r + 2);

        // Body
        sr.setColor(bodyColor(color));
        drawRR(sr, x, y, w, h, r);

        // Top shine
        sr.setColor(new Color(1f, 1f, 1f, 0.12f));
        drawRR(sr, x + 3, y + h * 0.55f, w - 6, h * 0.38f, r - 2);

        sr.end();
    }

    /**
     * Draws a panel (non-interactive container) using ShapeRenderer.
     */
    public static void drawPanelSR(ShapeRenderer sr, String color, float x, float y, float w, float h) {
        float r = 12f;
        sr.begin(ShapeRenderer.ShapeType.Filled);

        // Shadow
        sr.setColor(new Color(0f, 0f, 0f, 0.30f));
        drawRR(sr, x + 4, y - 4, w, h, r);

        // Border glow
        sr.setColor(borderColor(color));
        drawRR(sr, x - 2, y - 2, w + 4, h + 4, r + 2);

        // Body
        sr.setColor(panelBodyColor(color));
        drawRR(sr, x, y, w, h, r);

        // Shine stripe
        sr.setColor(new Color(1f, 1f, 1f, 0.06f));
        drawRR(sr, x + 4, y + h * 0.65f, w - 8, h * 0.28f, r - 3);

        sr.end();
    }

    // ──────────── Legacy SpriteBatch stubs (no-ops — graceful fallback) ────────────

    /** Legacy stub. Screens should use {@link #drawButtonSR} with a ShapeRenderer. */
    public static void drawButton(SpriteBatch batch, String color, float x, float y, float w, float h) {
        // no-op: texture-based path removed; use drawButtonSR
    }

    /** Legacy stub. */
    public static void drawPanel(SpriteBatch batch, String color, float x, float y, float w, float h) {
        // no-op
    }

    /** Always true — no textures needed. */
    public static boolean isAvailable() { return true; }

    /** No-op. */
    public static void dispose() { }

    // ──────────── Colour helpers ────────────

    private static Color bodyColor(String color) {
        switch (color) {
            case "yellow": return new Color(0.85f, 0.65f, 0.10f, 1f);
            case "blue":   return new Color(0.18f, 0.32f, 0.75f, 1f);
            case "green":  return new Color(0.15f, 0.58f, 0.22f, 1f);
            case "red":    return new Color(0.72f, 0.12f, 0.12f, 1f);
            default:       return new Color(0.28f, 0.26f, 0.30f, 1f);
        }
    }

    private static Color panelBodyColor(String color) {
        switch (color) {
            case "yellow": return new Color(0.22f, 0.17f, 0.05f, 0.92f);
            case "blue":   return new Color(0.08f, 0.10f, 0.22f, 0.92f);
            case "green":  return new Color(0.06f, 0.18f, 0.08f, 0.92f);
            case "red":    return new Color(0.22f, 0.06f, 0.06f, 0.92f);
            default:       return new Color(0.14f, 0.13f, 0.15f, 0.92f);
        }
    }

    private static Color borderColor(String color) {
        switch (color) {
            case "yellow": return new Color(1.00f, 0.85f, 0.30f, 1f);
            case "blue":   return new Color(0.40f, 0.55f, 1.00f, 1f);
            case "green":  return new Color(0.30f, 0.90f, 0.40f, 1f);
            case "red":    return new Color(1.00f, 0.30f, 0.30f, 1f);
            default:       return new Color(0.50f, 0.48f, 0.52f, 1f);
        }
    }

    /**
     * Draws a filled rounded rectangle.
     * Assumes the ShapeRenderer is already in Filled mode and begin() was called.
     */
    public static void drawRR(ShapeRenderer sr, float x, float y, float w, float h, float r) {
        if (r <= 0) { sr.rect(x, y, w, h); return; }
        r = Math.min(r, Math.min(w / 2f, h / 2f));
        sr.rect(x + r, y, w - 2 * r, h);
        sr.rect(x, y + r, w, h - 2 * r);
        sr.circle(x + r,     y + r,     r);
        sr.circle(x + w - r, y + r,     r);
        sr.circle(x + r,     y + h - r, r);
        sr.circle(x + w - r, y + h - r, r);
    }
}
