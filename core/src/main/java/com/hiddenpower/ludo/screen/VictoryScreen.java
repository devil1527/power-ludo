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
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.render.BoardRenderer;
import com.hiddenpower.ludo.render.Fonts;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;
import com.hiddenpower.ludo.audio.AudioManager;

import java.util.List;

/**
 * Victory screen - premium celebration design.
 * Shows gold trophy animation, podium ranking, and play-again/menu buttons.
 */
public class VictoryScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private final List<Player> rankings;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont winnerFont;
    private BitmapFont titleFont;
    private BitmapFont rankFont;
    private BitmapFont buttonFont;
    private BitmapFont labelFont;
    private GlyphLayout glyphLayout;

    private int screenWidth  = 800;
    private int screenHeight = 800;
    private float stateTime  = 0f;

    private float playBtnX, playBtnY, playBtnW, playBtnH;
    private float menuBtnX, menuBtnY, menuBtnW, menuBtnH;

    // Particle system (gold sparks)
    private static final int PARTICLE_COUNT = 60;
    private final float[] pX   = new float[PARTICLE_COUNT];
    private final float[] pY   = new float[PARTICLE_COUNT];
    private final float[] pVX  = new float[PARTICLE_COUNT];
    private final float[] pVY  = new float[PARTICLE_COUNT];
    private final float[] pLife = new float[PARTICLE_COUNT];
    private final float[] pMaxLife = new float[PARTICLE_COUNT];

    public VictoryScreen(HiddenPowersLudo game, List<Player> rankings) {
        this.game     = game;
        this.rankings = rankings;
    }

    @Override
    public void show() {
        shapeRenderer = new ShapeRenderer();
        spriteBatch   = new SpriteBatch();
        glyphLayout = new GlyphLayout();
        screenWidth  = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();
        ScreenScale.update(screenWidth, screenHeight);
        generateFonts();
        layoutButtons();
        spawnParticles();
        Gdx.input.setInputProcessor(this);
        // Play victory fanfare then switch to menu music for the victory screen
        AudioManager.getInstance().playVictory();
    }

    private void generateFonts() {
        if (titleFont  != null) titleFont.dispose();
        if (winnerFont != null) winnerFont.dispose();
        if (rankFont   != null) rankFont.dispose();
        if (buttonFont != null) buttonFont.dispose();
        if (labelFont  != null) labelFont.dispose();
        titleFont  = Fonts.generate(ScreenScale.sp(22), new Color(1f, 0.88f, 0.30f, 1f), true);
        winnerFont = Fonts.generate(ScreenScale.sp(56), new Color(1f, 0.92f, 0.30f, 1f), true);
        rankFont   = Fonts.generate(ScreenScale.sp(28), new Color(0.95f, 0.92f, 1f, 1f), true);
        buttonFont = Fonts.generate(ScreenScale.sp(24), new Color(0.10f, 0.06f, 0.02f, 1f), false);
        labelFont  = Fonts.generate(ScreenScale.sp(16), new Color(0.70f, 0.68f, 0.80f, 1f), false);
    }

    private void layoutButtons() {
        float bw = Math.min(ScreenScale.dp(260), screenWidth * 0.46f);
        float bh = ScreenScale.dp(60);
        float gap = ScreenScale.dp(20);
        float totalW = bw * 2 + gap;
        float bx = (screenWidth - totalW) / 2f;
        float by = screenHeight * 0.12f;
        playBtnX = bx;           playBtnY = by; playBtnW = bw; playBtnH = bh;
        menuBtnX = bx + bw + gap; menuBtnY = by; menuBtnW = bw; menuBtnH = bh;
    }

    private void spawnParticles() {
        float cx = screenWidth / 2f, cy = screenHeight * 0.7f;
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            resetParticle(i, cx, cy);
        }
    }

    private void resetParticle(int i, float cx, float cy) {
        float angle = MathUtils.random(0f, MathUtils.PI2);
        float speed = MathUtils.random(80f, 260f);
        pX[i] = cx; pY[i] = cy;
        pVX[i] = MathUtils.cos(angle) * speed;
        pVY[i] = MathUtils.sin(angle) * speed;
        pMaxLife[i] = MathUtils.random(1.2f, 2.8f);
        pLife[i] = pMaxLife[i];
    }

    @Override
    public void render(float delta) {
        stateTime += delta;

        // Update particles
        float cx = screenWidth / 2f, cy = screenHeight * 0.7f;
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pLife[i] -= delta;
            if (pLife[i] <= 0) { resetParticle(i, cx, cy); continue; }
            pX[i] += pVX[i] * delta;
            pY[i] += pVY[i] * delta;
            pVY[i] -= 120f * delta; // gravity
        }

        Gdx.gl.glClearColor(0.04f, 0.03f, 0.10f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Background radial glow
        float glowPulse = 0.06f + 0.04f * MathUtils.sin(stateTime * 2f);
        shapeRenderer.setColor(new Color(0.85f, 0.65f, 0.08f, glowPulse));
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.65f, screenWidth * 0.65f);
        shapeRenderer.setColor(new Color(0.85f, 0.65f, 0.08f, glowPulse * 1.5f));
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.65f, screenWidth * 0.38f);

        // Particles
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float t = pLife[i] / pMaxLife[i];
            float[] sparkColors = {
                0.95f + MathUtils.random(-0.05f, 0.05f),
                0.75f + MathUtils.random(-0.10f, 0.10f),
                0.15f
            };
            shapeRenderer.setColor(new Color(sparkColors[0], sparkColors[1], sparkColors[2], t));
            float r = 3f + 2f * t;
            shapeRenderer.circle(pX[i], pY[i], r);
        }

        // Trophy shape (simplified: circle + stem + base)
        float tx = screenWidth / 2f, ty = screenHeight * 0.70f;
        float pulse = 0.85f + 0.15f * MathUtils.sin(stateTime * 2.8f);
        // Cup
        shapeRenderer.setColor(new Color(1f, 0.82f, 0.18f, 0.95f));
        shapeRenderer.circle(tx, ty, 38f * pulse);
        shapeRenderer.setColor(new Color(0.92f, 0.68f, 0.10f, 1f));
        shapeRenderer.circle(tx, ty, 28f * pulse);
        // Stem
        shapeRenderer.setColor(new Color(1f, 0.82f, 0.18f, 0.9f));
        shapeRenderer.rect(tx - 5f, ty - 38f * pulse, 10f, 22f);
        // Base
        shapeRenderer.rect(tx - 24f, ty - 38f * pulse - 8f, 48f, 10f);
        // Shine
        shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.35f));
        shapeRenderer.circle(tx - 12f, ty + 12f, 10f * pulse);

        // Podium bars
        float podW = 90f, podGap = 10f;
        float[] podH = { 110f, 80f, 60f }; // 1st, 2nd, 3rd
        int[] rankOrder = { 0, 1, 2 }; // indices into rankings
        float podBaseY = screenHeight * 0.20f;
        // draw 2nd on left, 1st center, 3rd right
        int[] drawOrder = {1, 0, 2};
        float[] podXOffsets = { -(podW + podGap), 0, (podW + podGap) };
        for (int d = 0; d < 3; d++) {
            int ri = drawOrder[d];
            if (ri >= rankings.size()) continue;
            float px = screenWidth / 2f + podXOffsets[d] - podW / 2f;
            float py = podBaseY;
            float ph = podH[ri];
            Color podColor;
            if (ri == 0) podColor = new Color(1f, 0.82f, 0.15f, 0.9f);
            else if (ri == 1) podColor = new Color(0.72f, 0.78f, 0.82f, 0.9f);
            else podColor = new Color(0.80f, 0.52f, 0.22f, 0.9f);
            shapeRenderer.setColor(podColor);
            UiSkin.drawRR(shapeRenderer, px, py, podW, ph, 8f);
            // Rank number
            shapeRenderer.setColor(new Color(0.05f, 0.04f, 0.10f, 0.5f));
            shapeRenderer.circle(px + podW / 2f, py + ph - 14f, 12f);
        }

        shapeRenderer.end();

        // Buttons
        UiSkin.drawButtonSR(shapeRenderer, "green",  playBtnX, playBtnY, playBtnW, playBtnH);
        UiSkin.drawButtonSR(shapeRenderer, "yellow", menuBtnX, menuBtnY, menuBtnW, menuBtnH);

        spriteBatch.begin();

        // Title
        titleFont.setColor(new Color(1f, 0.88f, 0.28f, 1f));
        titleFont.draw(spriteBatch, "GAME OVER!", screenWidth / 2f - 80f, screenHeight * 0.92f);

        // Winner name
        String winnerName = rankings.isEmpty() ? "???" : colorName(rankings.get(0).getColor());
        winnerFont.setColor(BoardRenderer.getPlayerColor(
            rankings.isEmpty() ? PlayerColor.RED : rankings.get(0).getColor()));
        winnerFont.draw(spriteBatch, winnerName + " WINS!", screenWidth / 2f - 140f, screenHeight * 0.84f);

        // Podium names and ranks
        String[] rankLabels = { "1st", "2nd", "3rd", "4th" };
        float[] podXOffsets2 = { -(podW + podGap), 0, (podW + podGap) };
        int[] drawOrder2 = {1, 0, 2};
        float[] podH2 = { 110f, 80f, 60f };
        float podBaseY2 = screenHeight * 0.20f;
        for (int d = 0; d < 3; d++) {
            int ri = drawOrder2[d];
            if (ri >= rankings.size()) continue;
            Player pl = rankings.get(ri);
            float px = screenWidth / 2f + podXOffsets2[d] - podW / 2f;
            float py = podBaseY2;
            float ph = podH2[ri];
            // Rank number in circle
            rankFont.setColor(new Color(0.05f, 0.04f, 0.10f, 1f));
            rankFont.draw(spriteBatch, rankLabels[ri], px + podW / 2f - 14f, py + ph - 4f);
            // Player name below podium
            labelFont.setColor(BoardRenderer.getPlayerColor(pl.getColor()));
            labelFont.draw(spriteBatch, colorName(pl.getColor()), px + 8f, py - 4f);
        }
        // 4th place
        if (rankings.size() >= 4) {
            Player p4 = rankings.get(3);
            labelFont.setColor(new Color(0.55f, 0.52f, 0.65f, 0.9f));
            labelFont.draw(spriteBatch, "4th: " + colorName(p4.getColor()), screenWidth / 2f - 40f, podBaseY2 - 28f);
        }

        buttonFont.setColor(new Color(0.08f, 0.18f, 0.04f, 1f));
        glyphLayout.setText(buttonFont, "PLAY AGAIN");
        buttonFont.draw(spriteBatch, "PLAY AGAIN", playBtnX + (playBtnW - glyphLayout.width) / 2f, playBtnY + playBtnH / 2f + glyphLayout.height / 2f);
        buttonFont.setColor(new Color(0.10f, 0.06f, 0.02f, 1f));
        glyphLayout.setText(buttonFont, "MAIN MENU");
        buttonFont.draw(spriteBatch, "MAIN MENU", menuBtnX + (menuBtnW - glyphLayout.width) / 2f, menuBtnY + menuBtnH / 2f + glyphLayout.height / 2f);

        spriteBatch.end();
    }

    private String colorName(PlayerColor c) {
        switch (c) {
            case RED:    return "Red";
            case BLUE:   return "Blue";
            case GREEN:  return "Green";
            case YELLOW: return "Yellow";
            default:     return "???";
        }
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        float worldY = screenHeight - screenY;
        if (screenX >= playBtnX && screenX <= playBtnX + playBtnW &&
            worldY >= playBtnY && worldY <= playBtnY + playBtnH) {
            game.showGameSetup();
            return true;
        }
        if (screenX >= menuBtnX && screenX <= menuBtnX + menuBtnW &&
            worldY >= menuBtnY && worldY <= menuBtnY + menuBtnH) {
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
        layoutButtons();
    }

    @Override public void pause()  { }
    @Override public void resume() { }
    @Override public void hide()   { dispose(); }

    @Override
    public void dispose() {
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (spriteBatch   != null) spriteBatch.dispose();
        if (titleFont     != null) titleFont.dispose();
        if (winnerFont    != null) winnerFont.dispose();
        if (rankFont      != null) rankFont.dispose();
        if (buttonFont    != null) buttonFont.dispose();
        if (labelFont     != null) labelFont.dispose();
    }
}