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
 * Mode selection screen offering:
 * 1. Solo Battle (1 Player vs 1-3 AI Bots)
 * 2. Pass & Play (Local Multiplayer on one device)
 * 3. Online Battle (Coming Soon)
 */
public class ModeSelectScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont, cardTitleFont, cardDescFont, backFont, badgeFont;
    private GlyphLayout glyphLayout;

    private float stateTime = 0f;

    // Card rects: [x, y, w, h]
    private float soloX, soloY, soloW, soloH;
    private float passX, passY, passW, passH;
    private float onX,   onY,   onW,   onH;
    private float backX, backY, backW, backH;

    private static final int PARTICLE_COUNT = 30;
    private final float[] pX = new float[PARTICLE_COUNT];
    private final float[] pY = new float[PARTICLE_COUNT];
    private final float[] pSpeed = new float[PARTICLE_COUNT];
    private final float[] pSize  = new float[PARTICLE_COUNT];

    public ModeSelectScreen(HiddenPowersLudo game) {
        this.game = game;
    }

    @Override
    public void show() {
        camera = ScreenScale.newCamera();
        viewport = ScreenScale.newViewport(camera);
        shapeRenderer = new ShapeRenderer();
        spriteBatch   = new SpriteBatch();
        glyphLayout   = new GlyphLayout();

        titleFont     = ScreenScale.font(VW * 0.088f, new Color(1f, 0.88f, 0.28f, 1f), true);
        cardTitleFont = ScreenScale.font(VW * 0.052f, new Color(0.96f, 0.94f, 1f, 1f), true);
        cardDescFont  = ScreenScale.font(VW * 0.028f, new Color(0.72f, 0.70f, 0.84f, 1f), false);
        backFont      = ScreenScale.font(VW * 0.033f, new Color(0.85f, 0.80f, 0.95f, 1f), false);
        badgeFont     = ScreenScale.font(VW * 0.024f, new Color(0.88f, 0.85f, 0.98f, 1f), true);

        layout();
        initParticles();
        Gdx.input.setInputProcessor(this);
        AudioManager.getInstance().playMenuMusic();
    }

    private void layout() {
        float cw = VW * 0.86f;
        float ch = VH * 0.160f;
        float cx = (VW - cw) / 2f;
        float gap = VH * 0.022f;

        float startY = VH * 0.65f;
        soloX = cx; soloY = startY;                     soloW = cw; soloH = ch;
        passX = cx; passY = startY - ch - gap;           passW = cw; passH = ch;
        onX   = cx; onY   = startY - (ch + gap) * 2;     onW   = cw; onH   = ch;

        backX = VW * 0.04f;
        backY = VH - VH * 0.070f;
        backW = VW * 0.22f;
        backH = VH * 0.050f;
    }

    private void initParticles() {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pX[i]    = MathUtils.random(0, VW);
            pY[i]    = MathUtils.random(0, VH);
            pSpeed[i] = MathUtils.random(VH * 0.015f, VH * 0.044f);
            pSize[i]  = MathUtils.random(VW * 0.003f, VW * 0.007f);
        }
    }

    @Override
    public void render(float delta) {
        stateTime += delta;

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pY[i] += pSpeed[i] * delta;
            pX[i] += MathUtils.sin(stateTime * 0.8f + i) * VW * 0.013f * delta;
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

        // Radial glow
        float breathe = 0.04f + 0.02f * MathUtils.sin(stateTime);
        shapeRenderer.setColor(new Color(0.14f, 0.08f, 0.32f, breathe * 2f));
        shapeRenderer.circle(VW / 2f, VH * 0.50f, VW * 0.75f);

        // Floating particles
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float twinkle = 0.15f + 0.12f * MathUtils.sin(stateTime * 2.5f + i * 0.7f);
            shapeRenderer.setColor(new Color(0.75f, 0.65f, 1f, twinkle));
            shapeRenderer.circle(pX[i], pY[i], pSize[i]);
        }

        // Back button
        shapeRenderer.setColor(new Color(0.14f, 0.11f, 0.28f, 0.85f));
        UiSkin.drawRR(shapeRenderer, backX, backY, backW, backH, VW * 0.020f);
        shapeRenderer.setColor(new Color(0.70f, 0.65f, 0.85f, 0.7f));
        float arrowCX = backX + backW * 0.22f, arrowCY = backY + backH / 2f, arrowH = backH * 0.35f;
        shapeRenderer.triangle(arrowCX, arrowCY, arrowCX + VW * 0.025f, arrowCY + arrowH, arrowCX + VW * 0.025f, arrowCY - arrowH);

        // 1. SOLO BATTLE Card (Gold border pulse)
        float pulse = 0.18f + 0.10f * MathUtils.sin(stateTime * 2.5f);
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.20f, pulse));
        UiSkin.drawRR(shapeRenderer, soloX - VW*0.015f, soloY - VH*0.010f, soloW + VW*0.030f, soloH + VH*0.020f, VW*0.035f);

        drawCardBg(shapeRenderer, soloX, soloY, soloW, soloH, true);
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.22f, 0.85f));
        shapeRenderer.rect(soloX + VW*0.03f, soloY + soloH - VH*0.003f, soloW - VW*0.06f, VH*0.003f);

        // 2. PASS & PLAY Card
        drawCardBg(shapeRenderer, passX, passY, passW, passH, false);
        shapeRenderer.setColor(new Color(0.35f, 0.65f, 1f, 0.70f));
        shapeRenderer.rect(passX + VW*0.03f, passY + passH - VH*0.003f, passW - VW*0.06f, VH*0.003f);

        // 3. ONLINE Card (Dimmed)
        shapeRenderer.setColor(new Color(0.08f, 0.06f, 0.16f, 0.80f));
        UiSkin.drawRR(shapeRenderer, onX, onY, onW, onH, VW * 0.028f);

        // Coming Soon Badge
        float badgeW = VW * 0.26f, badgeH = VH * 0.030f;
        shapeRenderer.setColor(new Color(0.40f, 0.32f, 0.55f, 0.75f));
        UiSkin.drawRR(shapeRenderer, onX + onW - badgeW - VW*0.025f, onY + onH - badgeH - VH*0.010f, badgeW, badgeH, VW*0.012f);

        shapeRenderer.end();

        // Typography
        spriteBatch.begin();

        // Screen Title
        glyphLayout.setText(titleFont, "SELECT MODE");
        titleFont.draw(spriteBatch, "SELECT MODE", (VW - glyphLayout.width) / 2f, VH * 0.94f);

        // Back text
        backFont.draw(spriteBatch, "BACK", backX + VW * 0.070f, backY + backH / 2f + VH * 0.010f);

        // Card 1: SOLO BATTLE
        float textX = soloX + VW * 0.045f;
        cardTitleFont.setColor(new Color(1f, 0.92f, 0.55f, 1f));
        cardTitleFont.draw(spriteBatch, "SOLO VS AI BOTS", textX, soloY + soloH - VH * 0.028f);
        cardDescFont.setColor(new Color(0.88f, 0.86f, 0.96f, 0.95f));
        cardDescFont.draw(spriteBatch, "Sharpen your tactical skills against clever AI bots.", textX, soloY + soloH * 0.52f);
        cardDescFont.draw(spriteBatch, "Instant single-player match with powers.", textX, soloY + soloH * 0.28f);

        // Card 2: PASS & PLAY
        textX = passX + VW * 0.045f;
        cardTitleFont.setColor(new Color(0.70f, 0.88f, 1f, 1f));
        cardTitleFont.draw(spriteBatch, "PASS & PLAY (LOCAL)", textX, passY + passH - VH * 0.028f);
        cardDescFont.setColor(new Color(0.85f, 0.82f, 0.94f, 0.95f));
        cardDescFont.draw(spriteBatch, "Play together on one device with friends.", textX, passY + passH * 0.52f);
        cardDescFont.draw(spriteBatch, "2 to 4 players with secret power drafts!", textX, passY + passH * 0.28f);

        // Card 3: ONLINE
        textX = onX + VW * 0.045f;
        cardTitleFont.setColor(new Color(0.50f, 0.48f, 0.60f, 0.85f));
        cardTitleFont.draw(spriteBatch, "ONLINE MULTIPLAYER", textX, onY + onH - VH * 0.028f);
        cardDescFont.setColor(new Color(0.45f, 0.42f, 0.55f, 0.70f));
        cardDescFont.draw(spriteBatch, "Compete against players worldwide in ranked battles.", textX, onY + onH * 0.52f);
        cardDescFont.draw(spriteBatch, "Cross-platform matchmaking & leaderboards.", textX, onY + onH * 0.28f);

        // Coming soon text
        badgeFont.setColor(new Color(0.95f, 0.90f, 1f, 0.95f));
        glyphLayout.setText(badgeFont, "COMING SOON");
        badgeFont.draw(spriteBatch, "COMING SOON",
                onX + onW - badgeW - VW*0.025f + (badgeW - glyphLayout.width) / 2f,
                onY + onH - VH*0.018f);

        spriteBatch.end();
    }

    private void drawCardBg(ShapeRenderer sr, float x, float y, float w, float h, boolean highlighted) {
        sr.setColor(new Color(0f, 0f, 0f, 0.30f));
        UiSkin.drawRR(sr, x + VW*0.008f, y - VH*0.006f, w, h, VW*0.028f);
        sr.setColor(highlighted ? new Color(0.15f, 0.11f, 0.30f, 0.96f) : new Color(0.10f, 0.08f, 0.22f, 0.94f));
        UiSkin.drawRR(sr, x, y, w, h, VW*0.028f);
        sr.setColor(new Color(0.20f, 0.15f, 0.38f, 0.40f));
        UiSkin.drawRR(sr, x + VW*0.006f, y + VH*0.004f, w - VW*0.012f, h - VH*0.008f, VW*0.024f);
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector3 t = ScreenScale.unproject(viewport, screenX, screenY);

        if (t.x >= backX && t.x <= backX + backW && t.y >= backY && t.y <= backY + backH) {
            AudioManager.getInstance().playButtonClick();
            game.showMainMenu();
            return true;
        }

        if (t.x >= soloX && t.x <= soloX + soloW && t.y >= soloY && t.y <= soloY + soloH) {
            AudioManager.getInstance().playButtonClick();
            game.showGameSetup(true); // Solo mode
            return true;
        }

        if (t.x >= passX && t.x <= passX + passW && t.y >= passY && t.y <= passY + passH) {
            AudioManager.getInstance().playButtonClick();
            game.showGameSetup(false); // Pass & Play
            return true;
        }

        if (t.x >= onX && t.x <= onX + onW && t.y >= onY && t.y <= onY + onH) {
            AudioManager.getInstance().playInvalidMove();
            return true;
        }

        return false;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
            AudioManager.getInstance().playButtonClick();
            game.showMainMenu();
            return true;
        }
        return false;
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
        if (cardTitleFont != null) cardTitleFont.dispose();
        if (cardDescFont  != null) cardDescFont.dispose();
        if (backFont      != null) backFont.dispose();
        if (badgeFont     != null) badgeFont.dispose();
    }
}
