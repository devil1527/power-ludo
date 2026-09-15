package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.math.MathUtils;
import com.hiddenpower.ludo.HiddenPowersLudo;
import com.hiddenpower.ludo.audio.AudioManager;
import com.hiddenpower.ludo.render.Fonts;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;

/**
 * Main menu screen — premium dark-fantasy design with rich animations.
 * Features: animated radial background glow, orbiting colour orbs with trails,
 * glowing title plate, pulsing PLAY button, floating particles, and tagline.
 */
public class MainMenuScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont;
    private BitmapFont subTitleFont;
    private BitmapFont buttonFont;
    private BitmapFont taglineFont;
    private BitmapFont versionFont;
    private GlyphLayout glyphLayout;

    private int screenWidth  = 800;
    private int screenHeight = 800;

    // Button rect
    private float btnX, btnY, btnW, btnH;

    // Animation
    private float stateTime = 0f;
    private static final Color[] ORB_COLORS = {
        new Color(0.90f, 0.15f, 0.15f, 1f), // red
        new Color(0.15f, 0.35f, 0.92f, 1f), // blue
        new Color(0.12f, 0.75f, 0.22f, 1f), // green
        new Color(0.92f, 0.78f, 0.10f, 1f)  // yellow
    };

    // Floating particles
    private static final int PARTICLE_COUNT = 40;
    private final float[] pX = new float[PARTICLE_COUNT];
    private final float[] pY = new float[PARTICLE_COUNT];
    private final float[] pSpeed = new float[PARTICLE_COUNT];
    private final float[] pSize = new float[PARTICLE_COUNT];
    private final float[] pAlpha = new float[PARTICLE_COUNT];

    public MainMenuScreen(HiddenPowersLudo game) {
        this.game = game;
    }

    @Override
    public void show() {
        shapeRenderer = new ShapeRenderer();
        spriteBatch   = new SpriteBatch();
        glyphLayout   = new GlyphLayout();

        screenWidth  = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();
        ScreenScale.update(screenWidth, screenHeight);
        generateFonts();
        layoutButton();
        initParticles();
        Gdx.input.setInputProcessor(this);
        AudioManager.getInstance().playMenuMusic();
    }

    private void generateFonts() {
        if (titleFont    != null) titleFont.dispose();
        if (subTitleFont != null) subTitleFont.dispose();
        if (buttonFont   != null) buttonFont.dispose();
        if (taglineFont  != null) taglineFont.dispose();
        if (versionFont  != null) versionFont.dispose();
        titleFont    = Fonts.generate(ScreenScale.sp(58), new Color(1f, 0.88f, 0.30f, 1f), true);
        subTitleFont = Fonts.generate(ScreenScale.sp(36), new Color(0.92f, 0.88f, 0.98f, 1f), true);
        buttonFont   = Fonts.generate(ScreenScale.sp(28), new Color(0.12f, 0.08f, 0.02f, 1f), false);
        taglineFont  = Fonts.generate(ScreenScale.sp(16), new Color(0.65f, 0.60f, 0.80f, 1f), false);
        versionFont  = Fonts.generate(ScreenScale.sp(12), new Color(0.40f, 0.38f, 0.50f, 1f), false);
    }

    private void layoutButton() {
        btnW = Math.min(ScreenScale.dp(320), screenWidth * 0.58f);
        btnH = ScreenScale.dp(68);
        btnX = (screenWidth - btnW) / 2f;
        btnY = screenHeight * 0.18f;
    }

    private void initParticles() {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pX[i] = MathUtils.random(0, screenWidth);
            pY[i] = MathUtils.random(0, screenHeight);
            pSpeed[i] = MathUtils.random(15f, 45f);
            pSize[i] = MathUtils.random(1.5f, 4f);
            pAlpha[i] = MathUtils.random(0.15f, 0.45f);
        }
    }

    @Override
    public void render(float delta) {
        stateTime += delta;

        // Update particles
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pY[i] += pSpeed[i] * delta;
            pX[i] += MathUtils.sin(stateTime + i) * 8f * delta;
            if (pY[i] > screenHeight + 10) {
                pY[i] = -10;
                pX[i] = MathUtils.random(0, screenWidth);
            }
        }

        Gdx.gl.glClearColor(0.04f, 0.03f, 0.10f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // ── Rich background: radial gradient glow ──
        float breathe = 0.04f + 0.02f * MathUtils.sin(stateTime * 1.2f);
        shapeRenderer.setColor(new Color(0.15f, 0.08f, 0.30f, breathe));
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.55f, screenWidth * 0.85f);
        shapeRenderer.setColor(new Color(0.20f, 0.10f, 0.40f, breathe * 1.5f));
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.55f, screenWidth * 0.55f);
        shapeRenderer.setColor(new Color(0.25f, 0.12f, 0.50f, breathe * 1.8f));
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.55f, screenWidth * 0.3f);

        // ── Animated diagonal shimmer stripes ──
        float scroll = (stateTime * 18f) % 50f;
        for (int i = -2; i < screenHeight / 50 + 2; i++) {
            float y = i * 50f + scroll;
            shapeRenderer.setColor(new Color(0.14f, 0.10f, 0.25f, 0.25f));
            shapeRenderer.rect(0, y, screenWidth, 20f);
        }

        // ── Floating particles (golden dust) ──
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float twinkle = pAlpha[i] + 0.1f * MathUtils.sin(stateTime * 3f + i * 0.5f);
            shapeRenderer.setColor(new Color(1f, 0.88f, 0.40f, twinkle));
            shapeRenderer.circle(pX[i], pY[i], pSize[i]);
        }

        // ── Orbiting colour orbs with glow trails ──
        float cx = screenWidth / 2f;
        float cy = screenHeight * 0.56f;
        float orbitR = Math.min(screenWidth, screenHeight) * 0.30f;
        for (int i = 0; i < 4; i++) {
            float baseAngle = i * 90f;
            float angle = baseAngle + stateTime * 22f;
            float ox = cx + orbitR * MathUtils.cosDeg(angle);
            float oy = cy + orbitR * 0.6f * MathUtils.sinDeg(angle); // elliptical orbit
            float pulse = 0.50f + 0.25f * MathUtils.sin(stateTime * 2.5f + i * 1.5f);
            Color oc = ORB_COLORS[i];

            // Trail (3 fading circles behind)
            for (int t = 1; t <= 3; t++) {
                float trailAngle = angle - t * 8f;
                float tx = cx + orbitR * MathUtils.cosDeg(trailAngle);
                float ty = cy + orbitR * 0.6f * MathUtils.sinDeg(trailAngle);
                shapeRenderer.setColor(new Color(oc.r, oc.g, oc.b, 0.05f * (4 - t)));
                shapeRenderer.circle(tx, ty, 28f - t * 5f);
            }

            // Outer glow
            shapeRenderer.setColor(new Color(oc.r, oc.g, oc.b, 0.08f));
            shapeRenderer.circle(ox, oy, 48f);
            // Mid glow
            shapeRenderer.setColor(new Color(oc.r, oc.g, oc.b, 0.20f));
            shapeRenderer.circle(ox, oy, 28f);
            // Core
            shapeRenderer.setColor(new Color(oc.r, oc.g, oc.b, pulse));
            shapeRenderer.circle(ox, oy, 16f);
            // Highlight
            shapeRenderer.setColor(new Color(1f, 1f, 1f, pulse * 0.5f));
            shapeRenderer.circle(ox - 4f, oy + 4f, 6f);
        }

        // ── Title plate (glassmorphism panel) ──
        float pw = Math.min(ScreenScale.dp(520), screenWidth * 0.82f);
        float ph = ScreenScale.dp(130);
        float px = (screenWidth - pw) / 2f;
        float py = screenHeight * 0.58f;

        // Panel shadow
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.3f));
        UiSkin.drawRR(shapeRenderer, px + 5, py - 5, pw, ph, 18f);
        // Panel body (frosted glass effect)
        shapeRenderer.setColor(new Color(0.08f, 0.06f, 0.18f, 0.88f));
        UiSkin.drawRR(shapeRenderer, px, py, pw, ph, 18f);
        // Inner glow edge
        shapeRenderer.setColor(new Color(0.15f, 0.10f, 0.28f, 0.6f));
        UiSkin.drawRR(shapeRenderer, px + 4, py + 4, pw - 8, ph - 8, 14f);
        // Gold border lines
        float goldPulse = 0.5f + 0.3f * MathUtils.sin(stateTime * 2f);
        shapeRenderer.setColor(new Color(1f, 0.82f, 0.22f, goldPulse));
        shapeRenderer.rect(px + 20, py + ph - 3, pw - 40, 2f);
        shapeRenderer.rect(px + 20, py + 1, pw - 40, 2f);
        // Side accents
        shapeRenderer.rect(px + 1, py + 20, 2f, ph - 40);
        shapeRenderer.rect(px + pw - 3, py + 20, 2f, ph - 40);

        // ── Decorative corner diamonds ──
        float dSize = 8f;
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.22f, 0.7f));
        drawDiamond(shapeRenderer, px + 12, py + 12, dSize);
        drawDiamond(shapeRenderer, px + pw - 12, py + 12, dSize);
        drawDiamond(shapeRenderer, px + 12, py + ph - 12, dSize);
        drawDiamond(shapeRenderer, px + pw - 12, py + ph - 12, dSize);

        // ── PLAY button pulse glow ──
        float btnPulse = 0.20f + 0.18f * MathUtils.sin(stateTime * 3.5f);
        shapeRenderer.setColor(new Color(1f, 0.82f, 0.12f, btnPulse));
        UiSkin.drawRR(shapeRenderer, btnX - 10, btnY - 10, btnW + 20, btnH + 20, 18f);

        shapeRenderer.end();

        // ── Draw button ──
        UiSkin.drawButtonSR(shapeRenderer, "yellow", btnX, btnY, btnW, btnH);

        // ── Text ──
        spriteBatch.begin();

        // Title — centered in plate
        titleFont.setColor(new Color(1f, 0.88f, 0.28f, 1f));
        glyphLayout.setText(titleFont, "HIDDEN POWERS");
        titleFont.draw(spriteBatch, "HIDDEN POWERS", px + (pw - glyphLayout.width) / 2f, py + ph - 22);

        // Subtitle — centered
        subTitleFont.setColor(new Color(0.92f, 0.88f, 0.98f, 0.95f));
        glyphLayout.setText(subTitleFont, "LUDO");
        subTitleFont.draw(spriteBatch, "LUDO", px + (pw - glyphLayout.width) / 2f, py + 52f);

        // Tagline — centered
        taglineFont.setColor(new Color(0.62f, 0.58f, 0.78f, 0.85f));
        String tagline = "The Ludo you've never played before";
        glyphLayout.setText(taglineFont, tagline);
        taglineFont.draw(spriteBatch, tagline, (screenWidth - glyphLayout.width) / 2f, py - 16f);

        // Button text — centered
        buttonFont.setColor(new Color(0.10f, 0.06f, 0.02f, 1f));
        glyphLayout.setText(buttonFont, "PLAY NOW");
        buttonFont.draw(spriteBatch, "PLAY NOW", btnX + (btnW - glyphLayout.width) / 2f, btnY + btnH / 2f + glyphLayout.height / 2f);

        // Version — bottom right
        versionFont.draw(spriteBatch, "v1.0", screenWidth - 50f, 18f);

        spriteBatch.end();
    }

    private void drawDiamond(ShapeRenderer sr, float cx, float cy, float size) {
        sr.triangle(cx, cy + size, cx - size, cy, cx + size, cy);
        sr.triangle(cx, cy - size, cx - size, cy, cx + size, cy);
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        float worldY = screenHeight - screenY;
        if (screenX >= btnX && screenX <= btnX + btnW && worldY >= btnY && worldY <= btnY + btnH) {
            game.showModeSelect();
            return true;
        }
        return false;
    }

    @Override
    public void resize(int width, int height) {
        screenWidth  = width;
        screenHeight = height;
        ScreenScale.update(width, height);
        generateFonts();
        layoutButton();
    }

    @Override public void pause()  { }
    @Override public void resume() { }
    @Override public void hide()   { AudioManager.getInstance().stopMusic(); dispose(); }

    @Override
    public void dispose() {
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (spriteBatch   != null) spriteBatch.dispose();
        if (titleFont     != null) titleFont.dispose();
        if (subTitleFont  != null) subTitleFont.dispose();
        if (buttonFont    != null) buttonFont.dispose();
        if (taglineFont   != null) taglineFont.dispose();
        if (versionFont   != null) versionFont.dispose();
    }
}
