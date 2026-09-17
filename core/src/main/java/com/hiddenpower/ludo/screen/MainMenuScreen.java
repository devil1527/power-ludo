package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.hiddenpower.ludo.HiddenPowersLudo;
import com.hiddenpower.ludo.audio.AudioManager;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;

import static com.hiddenpower.ludo.render.ScreenScale.VH;
import static com.hiddenpower.ludo.render.ScreenScale.VW;

/**
 * Commercial-grade main menu for Power Ludo.
 * Features energized branding, glowing particle aura, full menu navigation,
 * hover/press audio feedback, and safe exit confirmation dialog.
 */
public class MainMenuScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;

    private BitmapFont titleFont;
    private BitmapFont subTitleFont;
    private BitmapFont taglineFont;
    private BitmapFont primaryBtnFont;
    private BitmapFont secondaryBtnFont;
    private BitmapFont smallBtnFont;
    private BitmapFont versionFont;
    private GlyphLayout glyphLayout;

    private final ConfirmDialog confirmDialog = new ConfirmDialog();

    private float stateTime = 0f;
    private int hoveredButton = -1; // 0=Play, 1=Modes, 2=HowToPlay, 3=Settings, 4=About, 5=Exit

    // Buttons: [x, y, w, h]
    private final float[] btnPlay     = new float[4];
    private final float[] btnModes    = new float[4];
    private final float[] btnTutorial = new float[4];
    private final float[] btnSettings = new float[4];
    private final float[] btnAbout    = new float[4];
    private final float[] btnExit     = new float[4];

    private static final Color[] ORB_COLORS = {
        new Color(0.95f, 0.20f, 0.20f, 1f), // Red Lion
        new Color(0.20f, 0.45f, 0.98f, 1f), // Blue Elephant
        new Color(0.18f, 0.85f, 0.32f, 1f), // Green Eagle
        new Color(0.98f, 0.82f, 0.12f, 1f)  // Yellow Horse
    };

    private static final int PARTICLE_COUNT = 45;
    private final float[] pX = new float[PARTICLE_COUNT];
    private final float[] pY = new float[PARTICLE_COUNT];
    private final float[] pSpeed = new float[PARTICLE_COUNT];
    private final float[] pSize  = new float[PARTICLE_COUNT];
    private final float[] pAlpha = new float[PARTICLE_COUNT];

    public MainMenuScreen(HiddenPowersLudo game) {
        this.game = game;
    }

    @Override
    public void show() {
        camera   = ScreenScale.newCamera();
        viewport = ScreenScale.newViewport(camera);
        shapeRenderer = new ShapeRenderer();
        spriteBatch   = new SpriteBatch();
        glyphLayout   = new GlyphLayout();

        titleFont        = ScreenScale.font(VW * 0.118f, new Color(1f, 0.88f, 0.28f, 1f), true);
        subTitleFont     = ScreenScale.font(VW * 0.046f, new Color(1f, 0.92f, 0.65f, 1f), true);
        taglineFont      = ScreenScale.font(VW * 0.030f, new Color(0.70f, 0.68f, 0.84f, 1f), false);
        primaryBtnFont   = ScreenScale.font(VW * 0.056f, new Color(0.10f, 0.06f, 0.02f, 1f), true);
        secondaryBtnFont = ScreenScale.font(VW * 0.040f, new Color(0.95f, 0.92f, 1f, 1f), false);
        smallBtnFont     = ScreenScale.font(VW * 0.034f, new Color(0.85f, 0.82f, 0.94f, 1f), false);
        versionFont      = ScreenScale.font(VW * 0.024f, new Color(0.45f, 0.42f, 0.55f, 1f), false);

        layout();
        initParticles();
        Gdx.input.setInputProcessor(this);
        AudioManager.getInstance().playMenuMusic();
    }

    private void layout() {
        // Main button dimensions
        float mainW = VW * 0.72f;
        float mainH = VH * 0.082f;
        float mainX = (VW - mainW) / 2f;

        // Secondary button dimensions
        float secW  = VW * 0.72f;
        float secH  = VH * 0.062f;
        float secX  = (VW - secW) / 2f;

        // Bottom row buttons (About, Exit) side-by-side
        float halfW = (secW - VW * 0.04f) / 2f;
        float halfH = VH * 0.055f;

        float baseY = VH * 0.12f;

        // 5. About & 6. Exit (bottom row)
        btnAbout[0] = secX;
        btnAbout[1] = baseY;
        btnAbout[2] = halfW;
        btnAbout[3] = halfH;

        btnExit[0]  = secX + halfW + VW * 0.04f;
        btnExit[1]  = baseY;
        btnExit[2]  = halfW;
        btnExit[3]  = halfH;

        // 4. Settings
        btnSettings[0] = secX;
        btnSettings[1] = baseY + halfH + VH * 0.016f;
        btnSettings[2] = secW;
        btnSettings[3] = secH;

        // 3. How to Play
        btnTutorial[0] = secX;
        btnTutorial[1] = btnSettings[1] + secH + VH * 0.016f;
        btnTutorial[2] = secW;
        btnTutorial[3] = secH;

        // 2. Game Modes
        btnModes[0] = secX;
        btnModes[1] = btnTutorial[1] + secH + VH * 0.016f;
        btnModes[2] = secW;
        btnModes[3] = secH;

        // 1. Play Now (Hero Button)
        btnPlay[0] = mainX;
        btnPlay[1] = btnModes[1] + secH + VH * 0.022f;
        btnPlay[2] = mainW;
        btnPlay[3] = mainH;
    }

    private void initParticles() {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pX[i]    = MathUtils.random(0, VW);
            pY[i]    = MathUtils.random(0, VH);
            pSpeed[i] = MathUtils.random(VH * 0.018f, VH * 0.055f);
            pSize[i]  = MathUtils.random(VW * 0.003f, VW * 0.009f);
            pAlpha[i] = MathUtils.random(0.15f, 0.45f);
        }
    }

    @Override
    public void render(float delta) {
        stateTime += delta;
        confirmDialog.update(delta);

        // Update floating background particles
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pY[i] += pSpeed[i] * delta;
            pX[i] += MathUtils.sin(stateTime + i) * VW * 0.015f * delta;
            if (pY[i] > VH + 10) {
                pY[i] = -10;
                pX[i] = MathUtils.random(0, VW);
            }
        }

        Gdx.gl.glClearColor(0.04f, 0.03f, 0.10f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        viewport.apply();
        shapeRenderer.setProjectionMatrix(camera.combined);
        spriteBatch.setProjectionMatrix(camera.combined);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // 1. Radial background glows
        float breathe = 0.04f + 0.02f * MathUtils.sin(stateTime * 1.2f);
        shapeRenderer.setColor(new Color(0.18f, 0.08f, 0.38f, breathe * 2f));
        shapeRenderer.circle(VW / 2f, VH * 0.65f, VW * 0.85f);
        shapeRenderer.setColor(new Color(0.25f, 0.12f, 0.52f, breathe * 2.5f));
        shapeRenderer.circle(VW / 2f, VH * 0.65f, VW * 0.45f);

        // 2. Animated shimmer stripes
        float stripeH   = VH * 0.025f;
        float stripeGap = VH * 0.063f;
        float scroll    = (stateTime * VH * 0.022f) % stripeGap;
        for (int i = -2; i < VH / stripeGap + 2; i++) {
            shapeRenderer.setColor(new Color(0.14f, 0.10f, 0.25f, 0.25f));
            shapeRenderer.rect(0, i * stripeGap + scroll, VW, stripeH);
        }

        // 3. Floating gold particles
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float twinkle = pAlpha[i] + 0.1f * MathUtils.sin(stateTime * 3f + i * 0.5f);
            shapeRenderer.setColor(new Color(1f, 0.88f, 0.40f, twinkle));
            shapeRenderer.circle(pX[i], pY[i], pSize[i]);
        }

        // 4. Orbiting elemental orbs around logo
        float cx = VW / 2f;
        float cy = VH * 0.72f;
        float orbitR = VW * 0.38f;
        for (int i = 0; i < 4; i++) {
            float angle = i * 90f + stateTime * 24f;
            float ox = cx + orbitR * MathUtils.cosDeg(angle);
            float oy = cy + orbitR * 0.55f * MathUtils.sinDeg(angle);
            float pulse = 0.55f + 0.25f * MathUtils.sin(stateTime * 2.5f + i * 1.5f);
            Color oc = ORB_COLORS[i];

            // Trail
            for (int t = 1; t <= 3; t++) {
                float ta = angle - t * 7f;
                float tx = cx + orbitR * MathUtils.cosDeg(ta);
                float ty = cy + orbitR * 0.55f * MathUtils.sinDeg(ta);
                shapeRenderer.setColor(new Color(oc.r, oc.g, oc.b, 0.05f * (4 - t)));
                shapeRenderer.circle(tx, ty, VW * 0.045f - t * VW * 0.008f);
            }
            shapeRenderer.setColor(new Color(oc.r, oc.g, oc.b, 0.10f));
            shapeRenderer.circle(ox, oy, VW * 0.080f);
            shapeRenderer.setColor(new Color(oc.r, oc.g, oc.b, pulse));
            shapeRenderer.circle(ox, oy, VW * 0.028f);
            shapeRenderer.setColor(new Color(1f, 1f, 1f, pulse * 0.7f));
            shapeRenderer.circle(ox - VW * 0.006f, oy + VW * 0.006f, VW * 0.010f);
        }

        // 5. Title Banner Plate (Glassmorphism)
        float pw = VW * 0.86f;
        float ph = VH * 0.165f;
        float px = (VW - pw) / 2f;
        float py = VH * 0.65f;

        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.35f));
        UiSkin.drawRR(shapeRenderer, px + VW * 0.010f, py - VH * 0.006f, pw, ph, VW * 0.038f);
        shapeRenderer.setColor(new Color(0.08f, 0.06f, 0.18f, 0.90f));
        UiSkin.drawRR(shapeRenderer, px, py, pw, ph, VW * 0.038f);
        shapeRenderer.setColor(new Color(0.16f, 0.11f, 0.32f, 0.6f));
        UiSkin.drawRR(shapeRenderer, px + VW * 0.008f, py + VH * 0.005f, pw - VW * 0.016f, ph - VH * 0.010f, VW * 0.028f);

        // Gold frame lines
        float goldPulse = 0.55f + 0.30f * MathUtils.sin(stateTime * 2.2f);
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.22f, goldPulse));
        shapeRenderer.rect(px + VW * 0.040f, py + ph - VH * 0.004f, pw - VW * 0.080f, VH * 0.003f);
        shapeRenderer.rect(px + VW * 0.040f, py + VH * 0.002f, pw - VW * 0.080f, VH * 0.003f);

        // Corner diamonds
        float dS = VW * 0.016f;
        drawDiamond(shapeRenderer, px + VW * 0.025f, py + VH * 0.015f, dS);
        drawDiamond(shapeRenderer, px + pw - VW * 0.025f, py + VH * 0.015f, dS);
        drawDiamond(shapeRenderer, px + VW * 0.025f, py + ph - VH * 0.015f, dS);
        drawDiamond(shapeRenderer, px + pw - VW * 0.025f, py + ph - VH * 0.015f, dS);

        // PLAY Button Pulse Glow
        float btnPulse = 0.25f + 0.18f * MathUtils.sin(stateTime * 3.5f);
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.15f, btnPulse));
        UiSkin.drawRR(shapeRenderer, btnPlay[0] - VW * 0.020f, btnPlay[1] - VH * 0.012f,
                btnPlay[2] + VW * 0.040f, btnPlay[3] + VH * 0.024f, VW * 0.038f);

        shapeRenderer.end();

        // 6. Draw Buttons
        UiSkin.drawButtonSR(shapeRenderer, "yellow", btnPlay[0], btnPlay[1], btnPlay[2], btnPlay[3]);
        UiSkin.drawButtonSR(shapeRenderer, hoveredButton == 1 ? "blue" : "grey", btnModes[0], btnModes[1], btnModes[2], btnModes[3]);
        UiSkin.drawButtonSR(shapeRenderer, hoveredButton == 2 ? "blue" : "grey", btnTutorial[0], btnTutorial[1], btnTutorial[2], btnTutorial[3]);
        UiSkin.drawButtonSR(shapeRenderer, hoveredButton == 3 ? "blue" : "grey", btnSettings[0], btnSettings[1], btnSettings[2], btnSettings[3]);
        UiSkin.drawButtonSR(shapeRenderer, hoveredButton == 4 ? "blue" : "grey", btnAbout[0], btnAbout[1], btnAbout[2], btnAbout[3]);
        UiSkin.drawButtonSR(shapeRenderer, hoveredButton == 5 ? "red" : "grey", btnExit[0], btnExit[1], btnExit[2], btnExit[3]);

        // 7. Typography
        spriteBatch.begin();

        // Title: POWER LUDO
        titleFont.setColor(new Color(1f, 0.88f, 0.28f, 1f));
        glyphLayout.setText(titleFont, "POWER LUDO");
        titleFont.draw(spriteBatch, "POWER LUDO", px + (pw - glyphLayout.width) / 2f, py + ph - VH * 0.028f);

        // Subtitle
        subTitleFont.setColor(new Color(1f, 0.94f, 0.65f, 0.95f));
        glyphLayout.setText(subTitleFont, "SUPERCHARGED BATTLE");
        subTitleFont.draw(spriteBatch, "SUPERCHARGED BATTLE", px + (pw - glyphLayout.width) / 2f, py + VH * 0.065f);

        // Tagline
        taglineFont.setColor(new Color(0.68f, 0.64f, 0.82f, 0.9f));
        String tagline = "Tactical strategy meets hidden powers";
        glyphLayout.setText(taglineFont, tagline);
        taglineFont.draw(spriteBatch, tagline, (VW - glyphLayout.width) / 2f, py - VH * 0.020f);

        // Button texts
        drawCenteredText(primaryBtnFont, "PLAY NOW", btnPlay);
        drawCenteredText(secondaryBtnFont, "GAME MODES", btnModes);
        drawCenteredText(secondaryBtnFont, "HOW TO PLAY", btnTutorial);
        drawCenteredText(secondaryBtnFont, "SETTINGS", btnSettings);
        drawCenteredText(smallBtnFont, "ABOUT", btnAbout);
        drawCenteredText(smallBtnFont, "EXIT", btnExit);

        // Version watermark
        versionFont.draw(spriteBatch, "v1.0.0 Release", VW * 0.04f, VH * 0.030f);

        spriteBatch.end();

        // 8. Exit confirmation dialog overlay (if active)
        confirmDialog.render(shapeRenderer, spriteBatch, titleFont, secondaryBtnFont, primaryBtnFont);
    }

    private void drawCenteredText(BitmapFont font, String text, float[] btn) {
        glyphLayout.setText(font, text);
        font.draw(spriteBatch, text,
                btn[0] + (btn[2] - glyphLayout.width) / 2f,
                btn[1] + btn[3] / 2f + glyphLayout.height / 2f);
    }

    private void drawDiamond(ShapeRenderer sr, float cx, float cy, float size) {
        sr.triangle(cx, cy + size, cx - size, cy, cx + size, cy);
        sr.triangle(cx, cy - size, cx - size, cy, cx + size, cy);
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector3 t = ScreenScale.unproject(viewport, screenX, screenY);

        if (confirmDialog.isVisible()) {
            return confirmDialog.touchDown(t.x, t.y);
        }

        if (isInside(t.x, t.y, btnPlay)) {
            AudioManager.getInstance().playButtonClick();
            game.showModeSelect();
            return true;
        }
        if (isInside(t.x, t.y, btnModes)) {
            AudioManager.getInstance().playButtonClick();
            game.showModeSelect();
            return true;
        }
        if (isInside(t.x, t.y, btnTutorial)) {
            AudioManager.getInstance().playButtonClick();
            game.showHowToPlay(this);
            return true;
        }
        if (isInside(t.x, t.y, btnSettings)) {
            AudioManager.getInstance().playButtonClick();
            game.showSettings(this);
            return true;
        }
        if (isInside(t.x, t.y, btnAbout)) {
            AudioManager.getInstance().playButtonClick();
            game.showAbout();
            return true;
        }
        if (isInside(t.x, t.y, btnExit)) {
            AudioManager.getInstance().playButtonClick();
            showExitConfirmation();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseMoved(int screenX, int screenY) {
        Vector3 t = ScreenScale.unproject(viewport, screenX, screenY);
        int prevHover = hoveredButton;

        if (isInside(t.x, t.y, btnPlay)) hoveredButton = 0;
        else if (isInside(t.x, t.y, btnModes)) hoveredButton = 1;
        else if (isInside(t.x, t.y, btnTutorial)) hoveredButton = 2;
        else if (isInside(t.x, t.y, btnSettings)) hoveredButton = 3;
        else if (isInside(t.x, t.y, btnAbout)) hoveredButton = 4;
        else if (isInside(t.x, t.y, btnExit)) hoveredButton = 5;
        else hoveredButton = -1;

        if (hoveredButton != prevHover && hoveredButton != -1) {
            AudioManager.getInstance().playButtonHover();
        }
        return false;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
            if (confirmDialog.isVisible()) {
                confirmDialog.hide();
            } else {
                showExitConfirmation();
            }
            return true;
        }
        return false;
    }

    private void showExitConfirmation() {
        confirmDialog.show("EXIT GAME?", "Are you sure you want to quit Power Ludo?",
                "QUIT", "CANCEL", true, new ConfirmDialog.ConfirmListener() {
                    @Override
                    public void onConfirm() {
                        game.exitGame();
                    }
                    @Override
                    public void onCancel() {
                        // Resumed
                    }
                });
    }

    private boolean isInside(float x, float y, float[] rect) {
        return x >= rect[0] && x <= rect[0] + rect[2] &&
               y >= rect[1] && y <= rect[1] + rect[3];
    }

    @Override public void resize(int width, int height) { viewport.update(width, height, true); }
    @Override public void pause()  { }
    @Override public void resume() { }
    @Override public void hide()   { AudioManager.getInstance().stopMusic(); dispose(); }

    @Override
    public void dispose() {
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (spriteBatch   != null) spriteBatch.dispose();
        if (titleFont     != null) titleFont.dispose();
        if (subTitleFont  != null) subTitleFont.dispose();
        if (taglineFont   != null) taglineFont.dispose();
        if (primaryBtnFont!= null) primaryBtnFont.dispose();
        if (secondaryBtnFont != null) secondaryBtnFont.dispose();
        if (smallBtnFont  != null) smallBtnFont.dispose();
        if (versionFont   != null) versionFont.dispose();
    }
}
