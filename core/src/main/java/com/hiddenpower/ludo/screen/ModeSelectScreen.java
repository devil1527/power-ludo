package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.hiddenpower.ludo.HiddenPowersLudo;
import com.hiddenpower.ludo.audio.AudioManager;
import com.hiddenpower.ludo.render.Fonts;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;

/**
 * Mode selection screen — premium dark-fantasy design with rich animations.
 * Two large attractive cards: Pass & Play (active) and Online (coming soon).
 * Features: floating particles, radial glow, animated card borders, proper centering.
 */
public class ModeSelectScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont;
    private BitmapFont cardTitleFont;
    private BitmapFont cardDescFont;
    private BitmapFont backFont;
    private BitmapFont badgeFont;
    private BitmapFont iconFont;
    private GlyphLayout glyphLayout;

    private int screenWidth  = 800;
    private int screenHeight = 800;
    private float stateTime  = 0f;

    // Card rects
    private float offX, offY, offW, offH;
    private float onX,  onY,  onW,  onH;
    // Back button
    private float backX, backY, backW, backH;

    // Floating particles
    private static final int PARTICLE_COUNT = 25;
    private final float[] pX = new float[PARTICLE_COUNT];
    private final float[] pY = new float[PARTICLE_COUNT];
    private final float[] pSpeed = new float[PARTICLE_COUNT];
    private final float[] pSize = new float[PARTICLE_COUNT];

    public ModeSelectScreen(HiddenPowersLudo game) {
        this.game = game;
    }

    @Override
    public void show() {
        shapeRenderer  = new ShapeRenderer();
        spriteBatch    = new SpriteBatch();
        glyphLayout    = new GlyphLayout();
        screenWidth  = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();
        ScreenScale.update(screenWidth, screenHeight);
        generateFonts();
        layout();
        initParticles();
        Gdx.input.setInputProcessor(this);
        AudioManager.getInstance().playMenuMusic();
    }

    private void generateFonts() {
        if (titleFont     != null) titleFont.dispose();
        if (cardTitleFont != null) cardTitleFont.dispose();
        if (cardDescFont  != null) cardDescFont.dispose();
        if (backFont      != null) backFont.dispose();
        if (badgeFont     != null) badgeFont.dispose();
        if (iconFont      != null) iconFont.dispose();
        titleFont     = Fonts.generate(ScreenScale.sp(44), new Color(1f, 0.88f, 0.30f, 1f), true);
        cardTitleFont = Fonts.generate(ScreenScale.sp(28), new Color(0.96f, 0.94f, 1.00f, 1f), true);
        cardDescFont  = Fonts.generate(ScreenScale.sp(14), new Color(0.70f, 0.68f, 0.80f, 1f), false);
        backFont      = Fonts.generate(ScreenScale.sp(16), new Color(0.80f, 0.75f, 0.90f, 1f), false);
        badgeFont     = Fonts.generate(ScreenScale.sp(12), new Color(0.82f, 0.80f, 0.90f, 1f), false);
        iconFont      = Fonts.generate(ScreenScale.sp(36), new Color(1f, 0.88f, 0.30f, 1f), true);
    }

    private void layout() {
        float cw = Math.min(ScreenScale.dp(420), screenWidth * 0.80f);
        float ch = ScreenScale.dp(130);
        float cx = (screenWidth - cw) / 2f;
        float cardGap = ScreenScale.dp(24);
        float topAreaY = screenHeight * 0.42f;
        offX = cx; offY = topAreaY + ch / 2f + cardGap / 2f; offW = cw; offH = ch;
        onX  = cx; onY  = topAreaY - ch / 2f - cardGap / 2f; onW  = cw; onH  = ch;
        backX = ScreenScale.dp(16);
        backY = screenHeight - ScreenScale.dp(56);
        backW = ScreenScale.dp(90);
        backH = ScreenScale.dp(40);
    }

    private void initParticles() {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pX[i] = MathUtils.random(0, screenWidth);
            pY[i] = MathUtils.random(0, screenHeight);
            pSpeed[i] = MathUtils.random(12f, 35f);
            pSize[i] = MathUtils.random(1.5f, 3.5f);
        }
    }

    @Override
    public void render(float delta) {
        stateTime += delta;

        // Update particles
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pY[i] += pSpeed[i] * delta;
            pX[i] += MathUtils.sin(stateTime * 0.8f + i) * 6f * delta;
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

        // ── Rich background: radial glow ──
        float breathe = 0.04f + 0.02f * MathUtils.sin(stateTime * 1.0f);
        shapeRenderer.setColor(new Color(0.12f, 0.06f, 0.28f, breathe * 1.5f));
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.50f, screenWidth * 0.7f);
        shapeRenderer.setColor(new Color(0.18f, 0.08f, 0.38f, breathe * 2f));
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.50f, screenWidth * 0.4f);

        // ── Diagonal shimmer stripes ──
        float scroll = (stateTime * 20f) % 50f;
        for (int i = -2; i < screenHeight / 50 + 2; i++) {
            float y = i * 50f + scroll;
            shapeRenderer.setColor(new Color(0.12f, 0.10f, 0.24f, 0.22f));
            shapeRenderer.rect(0, y, screenWidth, 18f);
        }

        // ── Floating particles ──
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float twinkle = 0.15f + 0.12f * MathUtils.sin(stateTime * 2.5f + i * 0.7f);
            shapeRenderer.setColor(new Color(0.75f, 0.65f, 1f, twinkle));
            shapeRenderer.circle(pX[i], pY[i], pSize[i]);
        }

        // ── PASS & PLAY card (premium gold) ──
        float offPulse = 0.18f + 0.10f * MathUtils.sin(stateTime * 2.5f);
        // Glow
        shapeRenderer.setColor(new Color(1f, 0.82f, 0.15f, offPulse));
        UiSkin.drawRR(shapeRenderer, offX - 10, offY - 10, offW + 20, offH + 20, 20f);
        // Shadow
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.25f));
        UiSkin.drawRR(shapeRenderer, offX + 4, offY - 4, offW, offH, 16f);
        // Card body
        shapeRenderer.setColor(new Color(0.14f, 0.10f, 0.28f, 0.95f));
        UiSkin.drawRR(shapeRenderer, offX, offY, offW, offH, 16f);
        // Inner glow panel
        shapeRenderer.setColor(new Color(0.20f, 0.14f, 0.38f, 0.6f));
        UiSkin.drawRR(shapeRenderer, offX + 4, offY + 4, offW - 8, offH - 8, 12f);
        // Gold border lines
        float goldPulse = 0.5f + 0.35f * MathUtils.sin(stateTime * 2f);
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.22f, goldPulse));
        shapeRenderer.rect(offX + 16, offY + offH - 3, offW - 32, 2f);
        shapeRenderer.rect(offX + 16, offY + 1, offW - 32, 2f);
        // Left icon area (device icon)
        shapeRenderer.setColor(new Color(1f, 0.88f, 0.30f, 0.12f));
        UiSkin.drawRR(shapeRenderer, offX + 16, offY + offH / 2f - 28, 56f, 56f, 12f);
        // Device icon
        shapeRenderer.setColor(new Color(1f, 0.88f, 0.30f, 0.85f));
        UiSkin.drawRR(shapeRenderer, offX + 28, offY + offH / 2f - 18, 32f, 36f, 4f);
        shapeRenderer.setColor(new Color(0.08f, 0.06f, 0.18f, 1f));
        shapeRenderer.rect(offX + 32, offY + offH / 2f - 10, 24f, 22f);
        // Play arrow on device screen
        shapeRenderer.setColor(new Color(1f, 0.88f, 0.30f, 0.9f));
        shapeRenderer.triangle(
            offX + 38, offY + offH / 2f - 6,
            offX + 38, offY + offH / 2f + 8,
            offX + 50, offY + offH / 2f + 1
        );

        // ── ONLINE card (disabled grey) ──
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.18f));
        UiSkin.drawRR(shapeRenderer, onX + 3, onY - 3, onW, onH, 16f);
        shapeRenderer.setColor(new Color(0.10f, 0.08f, 0.18f, 0.85f));
        UiSkin.drawRR(shapeRenderer, onX, onY, onW, onH, 16f);
        shapeRenderer.setColor(new Color(0.14f, 0.12f, 0.24f, 0.5f));
        UiSkin.drawRR(shapeRenderer, onX + 4, onY + 4, onW - 8, onH - 8, 12f);
        // Subtle border
        shapeRenderer.setColor(new Color(0.35f, 0.32f, 0.45f, 0.3f));
        shapeRenderer.rect(onX + 16, onY + onH - 3, onW - 32, 1f);
        shapeRenderer.rect(onX + 16, onY + 1, onW - 32, 1f);
        // Globe icon area
        shapeRenderer.setColor(new Color(0.35f, 0.32f, 0.45f, 0.12f));
        UiSkin.drawRR(shapeRenderer, onX + 16, onY + onH / 2f - 28, 56f, 56f, 12f);
        // Globe icon (circle with crosshair)
        shapeRenderer.setColor(new Color(0.45f, 0.42f, 0.55f, 0.5f));
        shapeRenderer.circle(onX + 44, onY + onH / 2f, 16f);
        shapeRenderer.setColor(new Color(0.10f, 0.08f, 0.18f, 0.8f));
        shapeRenderer.circle(onX + 44, onY + onH / 2f, 12f);
        shapeRenderer.setColor(new Color(0.45f, 0.42f, 0.55f, 0.4f));
        shapeRenderer.rect(onX + 43, onY + onH / 2f - 14, 2f, 28f);
        shapeRenderer.rect(onX + 30, onY + onH / 2f - 1, 28f, 2f);

        // COMING SOON badge
        shapeRenderer.setColor(new Color(0.45f, 0.38f, 0.60f, 0.7f));
        UiSkin.drawRR(shapeRenderer, onX + onW - 120, onY + onH - 32, 108f, 24f, 6f);

        // ── Back button ──
        shapeRenderer.setColor(new Color(0.12f, 0.10f, 0.26f, 0.85f));
        UiSkin.drawRR(shapeRenderer, backX, backY, backW, backH, 10f);
        shapeRenderer.setColor(new Color(0.50f, 0.45f, 0.70f, 0.5f));
        shapeRenderer.rect(backX + 10, backY + backH - 3, backW - 20, 2f);
        // Back arrow shape
        shapeRenderer.setColor(new Color(0.70f, 0.65f, 0.85f, 0.7f));
        shapeRenderer.triangle(backX + 14, backY + backH / 2f,
                               backX + 24, backY + backH / 2f + 6,
                               backX + 24, backY + backH / 2f - 6);

        shapeRenderer.end();

        // ── Text ──
        spriteBatch.begin();

        // Title — properly centered
        titleFont.setColor(new Color(1f, 0.88f, 0.28f, 1f));
        glyphLayout.setText(titleFont, "SELECT MODE");
        titleFont.draw(spriteBatch, "SELECT MODE", (screenWidth - glyphLayout.width) / 2f, screenHeight * 0.82f);

        // Subtitle
        cardDescFont.setColor(new Color(0.60f, 0.56f, 0.75f, 0.8f));
        String sub = "Choose how you want to play";
        glyphLayout.setText(cardDescFont, sub);
        cardDescFont.draw(spriteBatch, sub, (screenWidth - glyphLayout.width) / 2f, screenHeight * 0.82f - 36f);

        // Pass & Play card text
        float textX = offX + 84f;
        cardTitleFont.setColor(new Color(1f, 0.92f, 0.58f, 1f));
        cardTitleFont.draw(spriteBatch, "PASS & PLAY", textX, offY + offH - 26);
        cardDescFont.setColor(new Color(0.82f, 0.80f, 0.92f, 0.95f));
        cardDescFont.draw(spriteBatch, "Local multiplayer on one device.", textX, offY + 52);
        cardDescFont.draw(spriteBatch, "Up to 4 players with secret powers!", textX, offY + 34);

        // Online card text
        textX = onX + 84f;
        cardTitleFont.setColor(new Color(0.50f, 0.48f, 0.58f, 0.85f));
        cardTitleFont.draw(spriteBatch, "ONLINE", textX, onY + onH - 26);
        cardDescFont.setColor(new Color(0.42f, 0.40f, 0.52f, 0.7f));
        cardDescFont.draw(spriteBatch, "Play against friends over the internet.", textX, onY + 52);
        cardDescFont.draw(spriteBatch, "Challenge players worldwide.", textX, onY + 34);
        // Badge text
        badgeFont.setColor(new Color(0.88f, 0.85f, 0.98f, 0.9f));
        glyphLayout.setText(badgeFont, "COMING SOON");
        badgeFont.draw(spriteBatch, "COMING SOON", onX + onW - 120 + (108f - glyphLayout.width) / 2f, onY + onH - 16);

        // Back button text
        backFont.setColor(new Color(0.80f, 0.78f, 0.92f, 1f));
        backFont.draw(spriteBatch, "BACK", backX + 30, backY + backH / 2f + 7f);

        spriteBatch.end();
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        float worldY = screenHeight - screenY;
        if (screenX >= offX && screenX <= offX + offW && worldY >= offY && worldY <= offY + offH) {
            game.showGameSetup();
            return true;
        }
        if (screenX >= backX && screenX <= backX + backW && worldY >= backY && worldY <= backY + backH) {
            game.showMainMenu();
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
        layout();
    }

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
        if (iconFont      != null) iconFont.dispose();
    }
}
