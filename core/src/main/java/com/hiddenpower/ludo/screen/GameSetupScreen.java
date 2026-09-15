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
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.render.BoardRenderer;
import com.hiddenpower.ludo.render.Fonts;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;

/**
 * Game setup screen — premium dark-fantasy design.
 * Choose number of players (2, 3, or 4) with large attractive cards,
 * animal avatars, animated glows, and floating particle effects.
 */
public class GameSetupScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont;
    private BitmapFont subtitleFont;
    private BitmapFont bigFont;
    private BitmapFont font;
    private BitmapFont smallFont;
    private BitmapFont backFont;
    private BitmapFont animalFont;
    private GlyphLayout glyphLayout;

    private int screenWidth  = 800;
    private int screenHeight = 800;
    private int selectedCount = 4;
    private float stateTime  = 0f;

    private final float[][] optionRects = new float[3][4];
    private float startX, startY, startW, startH;
    private float backX, backY, backW, backH;

    // Which colours are active per player count
    private static final PlayerColor[][] COUNT_COLORS = {
        { PlayerColor.RED, PlayerColor.GREEN },
        { PlayerColor.RED, PlayerColor.BLUE, PlayerColor.YELLOW },
        { PlayerColor.RED, PlayerColor.BLUE, PlayerColor.GREEN, PlayerColor.YELLOW }
    };

    // Animal names per colour
    private static final String[] ANIMAL_NAMES = { "Lion", "Elephant", "Eagle", "Horse" };

    // Floating particles
    private static final int PARTICLE_COUNT = 20;
    private final float[] pX = new float[PARTICLE_COUNT];
    private final float[] pY = new float[PARTICLE_COUNT];
    private final float[] pSpeed = new float[PARTICLE_COUNT];
    private final float[] pSize = new float[PARTICLE_COUNT];

    public GameSetupScreen(HiddenPowersLudo game) {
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
        layout();
        initParticles();
        Gdx.input.setInputProcessor(this);
        AudioManager.getInstance().playMenuMusic();
    }

    private void generateFonts() {
        if (titleFont   != null) titleFont.dispose();
        if (subtitleFont!= null) subtitleFont.dispose();
        if (bigFont     != null) bigFont.dispose();
        if (font        != null) font.dispose();
        if (smallFont   != null) smallFont.dispose();
        if (backFont    != null) backFont.dispose();
        if (animalFont  != null) animalFont.dispose();
        titleFont    = Fonts.generate(ScreenScale.sp(40), new Color(1f, 0.88f, 0.28f, 1f), true);
        subtitleFont = Fonts.generate(ScreenScale.sp(15), new Color(0.58f, 0.55f, 0.72f, 1f), false);
        bigFont      = Fonts.generate(ScreenScale.sp(64), new Color(1f, 0.95f, 0.75f, 1f), true);
        font         = Fonts.generate(ScreenScale.sp(22), new Color(0.92f, 0.90f, 0.95f, 1f), false);
        smallFont    = Fonts.generate(ScreenScale.sp(13), new Color(0.65f, 0.62f, 0.78f, 1f), false);
        backFont     = Fonts.generate(ScreenScale.sp(16), new Color(0.80f, 0.75f, 0.90f, 1f), false);
        animalFont   = Fonts.generate(ScreenScale.sp(11), new Color(0.72f, 0.68f, 0.85f, 1f), false);
    }

    private void layout() {
        float optW = ScreenScale.dp(140);
        float optH = ScreenScale.dp(180);
        float gap  = ScreenScale.dp(28);
        float totalW = optW * 3 + gap * 2;
        float ox = (screenWidth - totalW) / 2f;
        float oy = screenHeight * 0.36f;
        for (int i = 0; i < 3; i++) {
            optionRects[i][0] = ox + i * (optW + gap);
            optionRects[i][1] = oy;
            optionRects[i][2] = optW;
            optionRects[i][3] = optH;
        }
        startW = Math.min(ScreenScale.dp(320), screenWidth * 0.58f);
        startH = ScreenScale.dp(68);
        startX = (screenWidth - startW) / 2f;
        startY = screenHeight * 0.14f;
        backX = ScreenScale.dp(16);
        backY = screenHeight - ScreenScale.dp(56);
        backW = ScreenScale.dp(90);
        backH = ScreenScale.dp(40);
    }

    private void initParticles() {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pX[i] = MathUtils.random(0, screenWidth);
            pY[i] = MathUtils.random(0, screenHeight);
            pSpeed[i] = MathUtils.random(10f, 30f);
            pSize[i] = MathUtils.random(1.2f, 3f);
        }
    }

    @Override
    public void render(float delta) {
        stateTime += delta;

        // Update particles
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pY[i] += pSpeed[i] * delta;
            pX[i] += MathUtils.sin(stateTime * 0.6f + i * 0.4f) * 5f * delta;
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

        // ── Radial glow background ──
        float breathe = 0.04f + 0.02f * MathUtils.sin(stateTime * 0.9f);
        shapeRenderer.setColor(new Color(0.12f, 0.06f, 0.28f, breathe * 1.5f));
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.48f, screenWidth * 0.65f);
        shapeRenderer.setColor(new Color(0.18f, 0.10f, 0.38f, breathe * 2f));
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.48f, screenWidth * 0.35f);

        // ── Shimmer stripes ──
        float scroll = (stateTime * 18f) % 50f;
        for (int i = -2; i < screenHeight / 50 + 2; i++) {
            float y = i * 50f + scroll;
            shapeRenderer.setColor(new Color(0.12f, 0.10f, 0.24f, 0.20f));
            shapeRenderer.rect(0, y, screenWidth, 18f);
        }

        // ── Floating particles ──
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float twinkle = 0.12f + 0.10f * MathUtils.sin(stateTime * 2f + i);
            shapeRenderer.setColor(new Color(0.70f, 0.60f, 1f, twinkle));
            shapeRenderer.circle(pX[i], pY[i], pSize[i]);
        }

        // ── Option cards ──
        for (int i = 0; i < 3; i++) {
            int cnt = i + 2;
            boolean sel = (cnt == selectedCount);
            float x = optionRects[i][0], y = optionRects[i][1];
            float w = optionRects[i][2], h = optionRects[i][3];

            if (sel) {
                // Animated glow
                float p = 0.22f + 0.14f * MathUtils.sin(stateTime * 3f);
                shapeRenderer.setColor(new Color(1f, 0.82f, 0.15f, p));
                UiSkin.drawRR(shapeRenderer, x - 10, y - 10, w + 20, h + 20, 18f);
            }

            // Shadow
            shapeRenderer.setColor(new Color(0f, 0f, 0f, sel ? 0.3f : 0.15f));
            UiSkin.drawRR(shapeRenderer, x + 4, y - 4, w, h, 14f);

            // Card body
            shapeRenderer.setColor(sel
                ? new Color(0.18f, 0.13f, 0.35f, 0.97f)
                : new Color(0.11f, 0.09f, 0.20f, 0.88f));
            UiSkin.drawRR(shapeRenderer, x, y, w, h, 14f);

            // Inner panel
            shapeRenderer.setColor(sel
                ? new Color(0.22f, 0.16f, 0.42f, 0.5f)
                : new Color(0.14f, 0.12f, 0.24f, 0.4f));
            UiSkin.drawRR(shapeRenderer, x + 4, y + 4, w - 8, h - 8, 10f);

            // Gold borders if selected
            if (sel) {
                float gp = 0.55f + 0.35f * MathUtils.sin(stateTime * 2.2f);
                shapeRenderer.setColor(new Color(1f, 0.84f, 0.22f, gp));
                shapeRenderer.rect(x + 14, y + h - 3, w - 28, 2f);
                shapeRenderer.rect(x + 14, y + 1, w - 28, 2f);
                shapeRenderer.rect(x + 1, y + 16, 2f, h - 32);
                shapeRenderer.rect(x + w - 3, y + 16, 2f, h - 32);
                // Corner diamonds
                drawDiamond(shapeRenderer, x + 8, y + 8, 5f);
                drawDiamond(shapeRenderer, x + w - 8, y + 8, 5f);
                drawDiamond(shapeRenderer, x + 8, y + h - 8, 5f);
                drawDiamond(shapeRenderer, x + w - 8, y + h - 8, 5f);
            }

            // ── Colour dots with mini halos ──
            PlayerColor[] cols = COUNT_COLORS[i];
            float dotY = y + 30f;
            float dotSpacing = 24f;
            float dotStartX = x + w / 2f - (cols.length - 1) * dotSpacing / 2f;
            for (int d = 0; d < cols.length; d++) {
                Color dc = BoardRenderer.getPlayerColor(cols[d]);
                float dx = dotStartX + d * dotSpacing;
                // Outer halo
                shapeRenderer.setColor(new Color(dc.r, dc.g, dc.b, 0.18f));
                shapeRenderer.circle(dx, dotY, 13f);
                // Core dot
                shapeRenderer.setColor(new Color(dc.r, dc.g, dc.b, sel ? 1f : 0.5f));
                shapeRenderer.circle(dx, dotY, 8f);
                // Highlight
                shapeRenderer.setColor(new Color(1f, 1f, 1f, sel ? 0.35f : 0.15f));
                shapeRenderer.circle(dx - 2f, dotY + 2f, 3f);
            }
        }

        // ── START button glow ──
        float startPulse = 0.22f + 0.16f * MathUtils.sin(stateTime * 3.5f);
        shapeRenderer.setColor(new Color(1f, 0.82f, 0.12f, startPulse));
        UiSkin.drawRR(shapeRenderer, startX - 10, startY - 10, startW + 20, startH + 20, 18f);

        // ── Back button ──
        shapeRenderer.setColor(new Color(0.12f, 0.10f, 0.26f, 0.85f));
        UiSkin.drawRR(shapeRenderer, backX, backY, backW, backH, 10f);
        shapeRenderer.setColor(new Color(0.50f, 0.45f, 0.70f, 0.5f));
        shapeRenderer.rect(backX + 10, backY + backH - 3, backW - 20, 2f);
        // Back arrow
        shapeRenderer.setColor(new Color(0.70f, 0.65f, 0.85f, 0.7f));
        shapeRenderer.triangle(backX + 14, backY + backH / 2f,
                               backX + 24, backY + backH / 2f + 6,
                               backX + 24, backY + backH / 2f - 6);

        shapeRenderer.end();

        // ── Button shape ──
        UiSkin.drawButtonSR(shapeRenderer, "yellow", startX, startY, startW, startH);

        // ── Text ──
        spriteBatch.begin();

        // Title — centered
        titleFont.setColor(new Color(1f, 0.88f, 0.28f, 1f));
        glyphLayout.setText(titleFont, "How many players?");
        titleFont.draw(spriteBatch, "How many players?", (screenWidth - glyphLayout.width) / 2f, screenHeight * 0.80f);

        // Subtitle — centered
        subtitleFont.setColor(new Color(0.58f, 0.55f, 0.72f, 0.8f));
        String sub = "Each player gets a unique animal token";
        glyphLayout.setText(subtitleFont, sub);
        subtitleFont.draw(spriteBatch, sub, (screenWidth - glyphLayout.width) / 2f, screenHeight * 0.80f - 36f);

        // Card content
        for (int i = 0; i < 3; i++) {
            int count = i + 2;
            boolean sel = (count == selectedCount);
            float x = optionRects[i][0], y = optionRects[i][1], w = optionRects[i][2], h = optionRects[i][3];

            // Big number — centered
            bigFont.setColor(sel ? new Color(1f, 0.95f, 0.60f, 1f) : new Color(0.50f, 0.48f, 0.58f, 0.7f));
            glyphLayout.setText(bigFont, String.valueOf(count));
            bigFont.draw(spriteBatch, String.valueOf(count), x + (w - glyphLayout.width) / 2f, y + h - 22f);

            // "N players" label — centered
            smallFont.setColor(sel ? new Color(0.88f, 0.84f, 1f, 0.9f) : new Color(0.45f, 0.43f, 0.55f, 0.7f));
            String label = count + " players";
            glyphLayout.setText(smallFont, label);
            smallFont.draw(spriteBatch, label, x + (w - glyphLayout.width) / 2f, y + h - 68f);

            // Animal names — centered at bottom
            PlayerColor[] cols = COUNT_COLORS[i];
            StringBuilder animals = new StringBuilder();
            for (int d = 0; d < cols.length; d++) {
                if (d > 0) animals.append("  ");
                animals.append(getAnimalEmoji(cols[d]));
            }
            animalFont.setColor(sel ? new Color(0.75f, 0.72f, 0.88f, 0.85f) : new Color(0.40f, 0.38f, 0.50f, 0.6f));
            String animalStr = animals.toString();
            glyphLayout.setText(animalFont, animalStr);
            animalFont.draw(spriteBatch, animalStr, x + (w - glyphLayout.width) / 2f, y + 56f);
        }

        // START GAME button text — centered
        font.setColor(new Color(0.12f, 0.08f, 0.02f, 1f));
        glyphLayout.setText(font, "START GAME");
        font.draw(spriteBatch, "START GAME", startX + (startW - glyphLayout.width) / 2f, startY + startH / 2f + glyphLayout.height / 2f);

        // Back button text
        backFont.setColor(new Color(0.80f, 0.78f, 0.92f, 1f));
        backFont.draw(spriteBatch, "BACK", backX + 30, backY + backH / 2f + 7f);

        spriteBatch.end();
    }

    private String getAnimalEmoji(PlayerColor c) {
        switch (c) {
            case RED:    return "Lion";
            case BLUE:   return "Elephant";
            case GREEN:  return "Eagle";
            case YELLOW: return "Horse";
            default: return "";
        }
    }

    private void drawDiamond(ShapeRenderer sr, float cx, float cy, float size) {
        sr.triangle(cx, cy + size, cx - size, cy, cx + size, cy);
        sr.triangle(cx, cy - size, cx - size, cy, cx + size, cy);
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        float worldY = screenHeight - screenY;
        for (int i = 0; i < 3; i++) {
            float x = optionRects[i][0], y = optionRects[i][1], w = optionRects[i][2], h = optionRects[i][3];
            if (screenX >= x && screenX <= x + w && worldY >= y && worldY <= y + h) {
                selectedCount = i + 2;
                return true;
            }
        }
        if (screenX >= startX && screenX <= startX + startW && worldY >= startY && worldY <= startY + startH) {
            game.startPowerSelection(selectedCount);
            return true;
        }
        if (screenX >= backX && screenX <= backX + backW && worldY >= backY && worldY <= backY + backH) {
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
        if (subtitleFont  != null) subtitleFont.dispose();
        if (bigFont       != null) bigFont.dispose();
        if (font          != null) font.dispose();
        if (smallFont     != null) smallFont.dispose();
        if (backFont      != null) backFont.dispose();
        if (animalFont    != null) animalFont.dispose();
    }
}