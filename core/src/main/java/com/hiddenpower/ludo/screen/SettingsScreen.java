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
import com.hiddenpower.ludo.config.GamePreferences;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;

import static com.hiddenpower.ludo.render.ScreenScale.VH;
import static com.hiddenpower.ludo.render.ScreenScale.VW;

/**
 * Full-featured settings screen for audio, gameplay, and accessibility preferences.
 * Accessible from both Main Menu and in-game Pause Menu.
 */
public class SettingsScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private final Screen returnScreen;

    private OrthographicCamera camera;
    private FitViewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont, sectionFont, labelFont, valueFont, btnFont, backFont;
    private GlyphLayout glyphLayout;

    private float stateTime = 0f;
    private boolean draggingMaster = false;
    private boolean draggingMusic  = false;
    private boolean draggingSfx    = false;

    // Layout coordinates
    private float backX, backY, backW, backH;
    private float resetX, resetY, resetW, resetH;

    // Sliders: [x, y, w, h]
    private final float[] sliderMaster = new float[4];
    private final float[] sliderMusic  = new float[4];
    private final float[] sliderSfx    = new float[4];

    // Toggle checkboxes: [x, y, w, h]
    private final float[] toggleScreenShake = new float[4];
    private final float[] toggleHints       = new float[4];
    private final float[] toggleFastAi      = new float[4];

    public SettingsScreen(HiddenPowersLudo game, Screen returnScreen) {
        this.game = game;
        this.returnScreen = returnScreen;
    }

    @Override
    public void show() {
        camera = ScreenScale.newCamera();
        viewport = ScreenScale.newViewport(camera);
        shapeRenderer = new ShapeRenderer();
        spriteBatch = new SpriteBatch();
        glyphLayout = new GlyphLayout();

        titleFont   = ScreenScale.font(VW * 0.082f, new Color(1f, 0.88f, 0.28f, 1f), true);
        sectionFont = ScreenScale.font(VW * 0.045f, new Color(1f, 0.82f, 0.35f, 1f), true);
        labelFont   = ScreenScale.font(VW * 0.036f, new Color(0.90f, 0.88f, 0.96f, 1f), false);
        valueFont   = ScreenScale.font(VW * 0.033f, new Color(0.72f, 0.68f, 0.85f, 1f), false);
        btnFont     = ScreenScale.font(VW * 0.040f, new Color(0.12f, 0.08f, 0.02f, 1f), false);
        backFont    = ScreenScale.font(VW * 0.033f, new Color(0.85f, 0.80f, 0.95f, 1f), false);

        layout();
        Gdx.input.setInputProcessor(this);
    }

    private void layout() {
        backX = VW * 0.04f;
        backY = VH - VH * 0.070f;
        backW = VW * 0.22f;
        backH = VH * 0.050f;

        float panelW = VW * 0.88f;
        float px = (VW - panelW) / 2f;
        float trackW = panelW * 0.55f;
        float trackH = VH * 0.016f;
        float trackX = px + panelW - trackW - VW * 0.03f;

        // Sliders
        float audioBaseY = VH * 0.70f;
        float gap = VH * 0.065f;

        sliderMaster[0] = trackX; sliderMaster[1] = audioBaseY;         sliderMaster[2] = trackW; sliderMaster[3] = trackH;
        sliderMusic[0]  = trackX; sliderMusic[1]  = audioBaseY - gap;     sliderMusic[2]  = trackW; sliderMusic[3]  = trackH;
        sliderSfx[0]    = trackX; sliderSfx[1]    = audioBaseY - gap * 2; sliderSfx[2]    = trackW; sliderSfx[3]    = trackH;

        // Toggles
        float gameBaseY = audioBaseY - gap * 3.3f;
        float boxSize = VW * 0.065f;
        float boxX = px + panelW - boxSize - VW * 0.03f;

        toggleScreenShake[0] = boxX; toggleScreenShake[1] = gameBaseY;         toggleScreenShake[2] = boxSize; toggleScreenShake[3] = boxSize;
        toggleHints[0]       = boxX; toggleHints[1]       = gameBaseY - gap;   toggleHints[2]       = boxSize; toggleHints[3]       = boxSize;
        toggleFastAi[0]      = boxX; toggleFastAi[1]      = gameBaseY - gap*2; toggleFastAi[2]      = boxSize; toggleFastAi[3]      = boxSize;

        // Reset Button
        resetW = VW * 0.55f;
        resetH = VH * 0.065f;
        resetX = (VW - resetW) / 2f;
        resetY = VH * 0.060f;
    }

    @Override
    public void render(float delta) {
        stateTime += delta;

        Gdx.gl.glClearColor(0.04f, 0.03f, 0.10f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        viewport.apply();
        shapeRenderer.setProjectionMatrix(camera.combined);
        spriteBatch.setProjectionMatrix(camera.combined);

        GamePreferences prefs = GamePreferences.getInstance();

        // 1. Background glow
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        float breathe = 0.03f + 0.015f * MathUtils.sin(stateTime);
        shapeRenderer.setColor(new Color(0.15f, 0.08f, 0.32f, breathe * 2f));
        shapeRenderer.circle(VW / 2f, VH * 0.50f, VW * 0.70f);

        // Header line
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.22f, 0.6f));
        shapeRenderer.rect(VW * 0.06f, VH * 0.88f, VW * 0.88f, VH * 0.003f);

        // Back button
        shapeRenderer.setColor(new Color(0.14f, 0.11f, 0.28f, 0.85f));
        UiSkin.drawRR(shapeRenderer, backX, backY, backW, backH, VW * 0.020f);
        shapeRenderer.setColor(new Color(0.70f, 0.65f, 0.85f, 0.7f));
        float arrowCX = backX + backW * 0.22f, arrowCY = backY + backH / 2f, arrowH = backH * 0.35f;
        shapeRenderer.triangle(arrowCX, arrowCY, arrowCX + VW * 0.025f, arrowCY + arrowH, arrowCX + VW * 0.025f, arrowCY - arrowH);

        // Sliders
        drawSliderTrack(sliderMaster, prefs.getMasterVolume(), new Color(1f, 0.85f, 0.25f, 1f));
        drawSliderTrack(sliderMusic, prefs.getMusicVolume(), new Color(0.35f, 0.65f, 1f, 1f));
        drawSliderTrack(sliderSfx, prefs.getSfxVolume(), new Color(0.30f, 0.90f, 0.45f, 1f));

        // Toggles
        drawCheckbox(toggleScreenShake, prefs.isScreenShake());
        drawCheckbox(toggleHints, prefs.isMoveHints());
        drawCheckbox(toggleFastAi, prefs.isFastAi());

        shapeRenderer.end();

        // Reset Button
        UiSkin.drawButtonSR(shapeRenderer, "yellow", resetX, resetY, resetW, resetH);

        // 2. Text rendering
        spriteBatch.begin();

        // Title
        glyphLayout.setText(titleFont, "SETTINGS");
        titleFont.draw(spriteBatch, "SETTINGS", (VW - glyphLayout.width) / 2f, VH * 0.94f);

        // Back text
        backFont.draw(spriteBatch, "BACK", backX + VW * 0.070f, backY + backH / 2f + VH * 0.010f);

        // Section: Audio
        sectionFont.draw(spriteBatch, "AUDIO CONTROLS", VW * 0.06f, VH * 0.77f);

        // Labels
        float lx = VW * 0.06f;
        labelFont.draw(spriteBatch, "Master Volume", lx, sliderMaster[1] + sliderMaster[3] + VH * 0.012f);
        valueFont.draw(spriteBatch, Math.round(prefs.getMasterVolume() * 100) + "%", sliderMaster[0] + sliderMaster[2] + VW * 0.02f, sliderMaster[1] + sliderMaster[3] + VH * 0.012f);

        labelFont.draw(spriteBatch, "Music Volume", lx, sliderMusic[1] + sliderMusic[3] + VH * 0.012f);
        valueFont.draw(spriteBatch, Math.round(prefs.getMusicVolume() * 100) + "%", sliderMusic[0] + sliderMusic[2] + VW * 0.02f, sliderMusic[1] + sliderMusic[3] + VH * 0.012f);

        labelFont.draw(spriteBatch, "Sound FX", lx, sliderSfx[1] + sliderSfx[3] + VH * 0.012f);
        valueFont.draw(spriteBatch, Math.round(prefs.getSfxVolume() * 100) + "%", sliderSfx[0] + sliderSfx[2] + VW * 0.02f, sliderSfx[1] + sliderSfx[3] + VH * 0.012f);

        // Section: Gameplay
        sectionFont.draw(spriteBatch, "GAMEPLAY & VISUALS", VW * 0.06f, VH * 0.51f);

        labelFont.draw(spriteBatch, "Screen Shake", lx, toggleScreenShake[1] + toggleScreenShake[3] * 0.85f);
        labelFont.draw(spriteBatch, "Move Hints & Glow", lx, toggleHints[1] + toggleHints[3] * 0.85f);
        labelFont.draw(spriteBatch, "Fast AI Bot Turns", lx, toggleFastAi[1] + toggleFastAi[3] * 0.85f);

        // Reset text
        btnFont.setColor(new Color(0.12f, 0.08f, 0.02f, 1f));
        glyphLayout.setText(btnFont, "RESET TO DEFAULTS");
        btnFont.draw(spriteBatch, "RESET TO DEFAULTS", resetX + (resetW - glyphLayout.width) / 2f, resetY + resetH / 2f + glyphLayout.height / 2f);

        spriteBatch.end();
    }

    private void drawSliderTrack(float[] rect, float value, Color thumbColor) {
        float x = rect[0], y = rect[1], w = rect[2], h = rect[3];

        // Track background
        shapeRenderer.setColor(new Color(0.12f, 0.10f, 0.22f, 0.95f));
        UiSkin.drawRR(shapeRenderer, x, y, w, h, h / 2f);

        // Filled track
        shapeRenderer.setColor(thumbColor);
        float fillW = Math.max(h, w * value);
        UiSkin.drawRR(shapeRenderer, x, y, fillW, h, h / 2f);

        // Thumb knob
        float knobX = x + (w - h) * value + h / 2f;
        float knobY = y + h / 2f;
        float knobR = h * 1.3f;
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.4f));
        shapeRenderer.circle(knobX, knobY, knobR + 2f);
        shapeRenderer.setColor(Color.WHITE);
        shapeRenderer.circle(knobX, knobY, knobR);
        shapeRenderer.setColor(thumbColor);
        shapeRenderer.circle(knobX, knobY, knobR * 0.65f);
    }

    private void drawCheckbox(float[] rect, boolean checked) {
        float x = rect[0], y = rect[1], w = rect[2], h = rect[3];

        // Box border & background
        shapeRenderer.setColor(new Color(0.14f, 0.11f, 0.25f, 0.95f));
        UiSkin.drawRR(shapeRenderer, x, y, w, h, VW * 0.015f);

        if (checked) {
            shapeRenderer.setColor(new Color(1f, 0.84f, 0.22f, 0.95f));
            UiSkin.drawRR(shapeRenderer, x + w * 0.18f, y + h * 0.18f, w * 0.64f, h * 0.64f, VW * 0.010f);
        }
    }

    private void updateSlider(float[] slider, float touchX, SliderConsumer consumer) {
        float val = MathUtils.clamp((touchX - slider[0]) / slider[2], 0f, 1f);
        consumer.accept(val);
    }

    private interface SliderConsumer { void accept(float val); }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector3 t = ScreenScale.unproject(viewport, screenX, screenY);
        GamePreferences prefs = GamePreferences.getInstance();

        // Back
        if (t.x >= backX && t.x <= backX + backW && t.y >= backY && t.y <= backY + backH) {
            AudioManager.getInstance().playButtonClick();
            goBack();
            return true;
        }

        // Reset defaults
        if (t.x >= resetX && t.x <= resetX + resetW && t.y >= resetY && t.y <= resetY + resetH) {
            AudioManager.getInstance().playButtonClick();
            prefs.resetToDefaults();
            return true;
        }

        // Sliders
        if (isInside(t.x, t.y, sliderMaster)) {
            draggingMaster = true;
            updateSlider(sliderMaster, t.x, prefs::setMasterVolume);
            prefs.save();
            return true;
        }
        if (isInside(t.x, t.y, sliderMusic)) {
            draggingMusic = true;
            updateSlider(sliderMusic, t.x, prefs::setMusicVolume);
            prefs.save();
            return true;
        }
        if (isInside(t.x, t.y, sliderSfx)) {
            draggingSfx = true;
            updateSlider(sliderSfx, t.x, prefs::setSfxVolume);
            prefs.save();
            return true;
        }

        // Toggles
        if (isInside(t.x, t.y, toggleScreenShake)) {
            AudioManager.getInstance().playButtonClick();
            prefs.setScreenShake(!prefs.isScreenShake());
            prefs.save();
            return true;
        }
        if (isInside(t.x, t.y, toggleHints)) {
            AudioManager.getInstance().playButtonClick();
            prefs.setMoveHints(!prefs.isMoveHints());
            prefs.save();
            return true;
        }
        if (isInside(t.x, t.y, toggleFastAi)) {
            AudioManager.getInstance().playButtonClick();
            prefs.setFastAi(!prefs.isFastAi());
            prefs.save();
            return true;
        }

        return false;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        Vector3 t = ScreenScale.unproject(viewport, screenX, screenY);
        GamePreferences prefs = GamePreferences.getInstance();

        if (draggingMaster) {
            updateSlider(sliderMaster, t.x, prefs::setMasterVolume);
            prefs.save();
            return true;
        }
        if (draggingMusic) {
            updateSlider(sliderMusic, t.x, prefs::setMusicVolume);
            prefs.save();
            return true;
        }
        if (draggingSfx) {
            updateSlider(sliderSfx, t.x, prefs::setSfxVolume);
            prefs.save();
            return true;
        }
        return false;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        draggingMaster = false;
        draggingMusic  = false;
        draggingSfx    = false;
        return false;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
            goBack();
            return true;
        }
        return false;
    }

    private void goBack() {
        if (returnScreen != null) {
            game.setScreen(returnScreen);
        } else {
            game.showMainMenu();
        }
    }

    private boolean isInside(float x, float y, float[] rect) {
        return x >= rect[0] - 15 && x <= rect[0] + rect[2] + 15 &&
               y >= rect[1] - 15 && y <= rect[1] + rect[3] + 15;
    }

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void pause()  { }
    @Override public void resume() { }
    @Override public void hide()   { dispose(); }

    @Override
    public void dispose() {
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (spriteBatch   != null) spriteBatch.dispose();
        if (titleFont     != null) titleFont.dispose();
        if (sectionFont   != null) sectionFont.dispose();
        if (labelFont     != null) labelFont.dispose();
        if (valueFont     != null) valueFont.dispose();
        if (btnFont       != null) btnFont.dispose();
        if (backFont      != null) backFont.dispose();
    }
}
