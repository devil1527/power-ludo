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
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.render.BoardRenderer;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;

import static com.hiddenpower.ludo.render.ScreenScale.VH;
import static com.hiddenpower.ludo.render.ScreenScale.VW;

import java.util.List;

/**
 * Victory screen - celebration presentation.
 * Features:
 * - Animated trophy & sparkling particle confetti
 * - 3D-styled ranking podium for top 3 players
 * - Detailed match stats (pieces in home, turn summary)
 * - Rematch (Play Again), Main Menu, and Exit Game actions with confirmations
 */
public class VictoryScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private final List<Player> rankings;
    private final GameState gameState;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont winnerFont, titleFont, rankFont, buttonFont, labelFont, statsFont;
    private GlyphLayout glyphLayout;

    private float stateTime = 0f;
    private float playBtnX, playBtnY, playBtnW, playBtnH;
    private float menuBtnX, menuBtnY, menuBtnW, menuBtnH;
    private float exitBtnX, exitBtnY, exitBtnW, exitBtnH;

    private final ConfirmDialog confirmDialog = new ConfirmDialog();

    // Particle system (gold sparks)
    private static final int PARTICLE_COUNT = 70;
    private final float[] pX   = new float[PARTICLE_COUNT];
    private final float[] pY   = new float[PARTICLE_COUNT];
    private final float[] pVX  = new float[PARTICLE_COUNT];
    private final float[] pVY  = new float[PARTICLE_COUNT];
    private final float[] pLife = new float[PARTICLE_COUNT];
    private final float[] pMaxLife = new float[PARTICLE_COUNT];

    public VictoryScreen(HiddenPowersLudo game, List<Player> rankings) {
        this(game, rankings, null);
    }

    public VictoryScreen(HiddenPowersLudo game, List<Player> rankings, GameState gameState) {
        this.game      = game;
        this.rankings  = rankings;
        this.gameState = gameState;
    }

    @Override
    public void show() {
        camera   = ScreenScale.newCamera();
        viewport = ScreenScale.newViewport(camera);
        shapeRenderer = new ShapeRenderer();
        spriteBatch   = new SpriteBatch();
        glyphLayout   = new GlyphLayout();
        generateFonts();
        layoutButtons();
        spawnParticles();
        Gdx.input.setInputProcessor(this);
        AudioManager.getInstance().playVictory();
    }

    private void generateFonts() {
        if (titleFont  != null) titleFont.dispose();
        if (winnerFont != null) winnerFont.dispose();
        if (rankFont   != null) rankFont.dispose();
        if (buttonFont != null) buttonFont.dispose();
        if (labelFont  != null) labelFont.dispose();
        if (statsFont  != null) statsFont.dispose();

        titleFont  = ScreenScale.font(VW * 0.044f, new Color(1f, 0.88f, 0.30f, 1f), true);
        winnerFont = ScreenScale.font(VW * 0.100f, new Color(1f, 0.92f, 0.30f, 1f), true);
        rankFont   = ScreenScale.font(VW * 0.052f, new Color(0.95f, 0.92f, 1f, 1f), true);
        buttonFont = ScreenScale.font(VW * 0.038f, new Color(0.10f, 0.06f, 0.02f, 1f), true);
        labelFont  = ScreenScale.font(VW * 0.032f, new Color(0.85f, 0.82f, 0.95f, 1f), false);
        statsFont  = ScreenScale.font(VW * 0.026f, new Color(0.70f, 0.68f, 0.82f, 1f), false);
    }

    private void layoutButtons() {
        float bw  = VW * 0.28f;
        float bh  = VH * 0.065f;
        float gap = VW * 0.025f;
        float totalW = bw * 3 + gap * 2;
        float bx = (VW - totalW) / 2f;
        float by = VH * 0.050f;

        playBtnX = bx;
        playBtnY = by;
        playBtnW = bw;
        playBtnH = bh;

        menuBtnX = bx + bw + gap;
        menuBtnY = by;
        menuBtnW = bw;
        menuBtnH = bh;

        exitBtnX = bx + (bw + gap) * 2;
        exitBtnY = by;
        exitBtnW = bw;
        exitBtnH = bh;
    }

    private void spawnParticles() {
        float cx = VW / 2f, cy = VH * 0.72f;
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            resetParticle(i, cx, cy);
        }
    }

    private void resetParticle(int i, float cx, float cy) {
        float angle = MathUtils.random(0f, MathUtils.PI2);
        float speed = MathUtils.random(VW * 0.18f, VW * 0.60f);
        pX[i] = cx;
        pY[i] = cy;
        pVX[i] = MathUtils.cos(angle) * speed;
        pVY[i] = MathUtils.sin(angle) * speed;
        pMaxLife[i] = MathUtils.random(1.2f, 2.8f);
        pLife[i]    = pMaxLife[i];
    }

    @Override
    public void render(float delta) {
        stateTime += delta;
        confirmDialog.update(delta);

        float cx = VW / 2f, cy = VH * 0.72f;
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pLife[i] -= delta;
            if (pLife[i] <= 0) {
                resetParticle(i, cx, cy);
                continue;
            }
            pX[i] += pVX[i] * delta;
            pY[i] += pVY[i] * delta;
            pVY[i] -= VH * 0.140f * delta; // gravity
        }

        Gdx.gl.glClearColor(0.04f, 0.03f, 0.10f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        viewport.apply();
        shapeRenderer.setProjectionMatrix(camera.combined);
        spriteBatch.setProjectionMatrix(camera.combined);

        // 1. Background glow
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        float glowPulse = 0.08f + 0.05f * MathUtils.sin(stateTime * 2.2f);
        shapeRenderer.setColor(new Color(0.95f, 0.75f, 0.10f, glowPulse));
        shapeRenderer.circle(VW / 2f, VH * 0.72f, VW * 0.70f);
        shapeRenderer.setColor(new Color(1.0f, 0.82f, 0.20f, glowPulse * 1.5f));
        shapeRenderer.circle(VW / 2f, VH * 0.72f, VW * 0.40f);

        // Particles
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float t = pLife[i] / pMaxLife[i];
            shapeRenderer.setColor(new Color(1f, 0.85f, 0.25f, t));
            shapeRenderer.circle(pX[i], pY[i], VW * 0.005f + VW * 0.005f * t);
        }

        // 2. Animated Gold Trophy
        float tx = VW / 2f, ty = VH * 0.74f;
        float pulse = 0.90f + 0.10f * MathUtils.sin(stateTime * 3f);
        float trophyR = VW * 0.075f;

        // Cup
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.18f, 0.95f));
        shapeRenderer.circle(tx, ty, trophyR * pulse);
        shapeRenderer.setColor(new Color(0.92f, 0.65f, 0.08f, 1f));
        shapeRenderer.circle(tx, ty, trophyR * 0.75f * pulse);
        // Stem and base
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.18f, 0.95f));
        shapeRenderer.rect(tx - VW * 0.012f, ty - trophyR * pulse, VW * 0.024f, trophyR * 0.60f);
        shapeRenderer.rect(tx - VW * 0.055f, ty - trophyR * pulse - VH * 0.012f, VW * 0.110f, VH * 0.015f);
        // Highlight glint
        shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.45f));
        shapeRenderer.circle(tx - trophyR * 0.30f, ty + trophyR * 0.30f, trophyR * 0.25f * pulse);

        // 3. Podium Blocks
        float podW = VW * 0.24f;
        float podGap = VW * 0.025f;
        float[] podHPct = { VH * 0.130f, VH * 0.095f, VH * 0.070f };
        float podBaseY = VH * 0.32f;
        int[] drawOrder = { 1, 0, 2 }; // Draw 2nd, 1st (center), 3rd
        float[] podXOffsets = { -(podW + podGap), 0, (podW + podGap) };

        for (int d = 0; d < 3; d++) {
            int ri = drawOrder[d];
            if (ri >= rankings.size()) continue;
            float px = VW / 2f + podXOffsets[d] - podW / 2f;
            float py = podBaseY;
            float ph = podHPct[ri];
            Color podColor;
            if (ri == 0) podColor = new Color(1f, 0.84f, 0.15f, 0.95f);
            else if (ri == 1) podColor = new Color(0.75f, 0.80f, 0.85f, 0.90f);
            else podColor = new Color(0.82f, 0.54f, 0.24f, 0.90f);

            // Shadow
            shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.35f));
            UiSkin.drawRR(shapeRenderer, px + VW * 0.008f, py - VH * 0.006f, podW, ph, VW * 0.018f);

            // Block
            shapeRenderer.setColor(podColor);
            UiSkin.drawRR(shapeRenderer, px, py, podW, ph, VW * 0.018f);

            // Rank circular medallion
            shapeRenderer.setColor(new Color(0.06f, 0.05f, 0.14f, 0.65f));
            shapeRenderer.circle(px + podW / 2f, py + ph - VH * 0.020f, VW * 0.028f);
        }

        // 4. Stats Summary Card Background
        float statsY = VH * 0.135f;
        float statsH = VH * 0.160f;
        float statsW = VW * 0.88f;
        float statsX = (VW - statsW) / 2f;
        shapeRenderer.setColor(new Color(0.08f, 0.06f, 0.18f, 0.85f));
        UiSkin.drawRR(shapeRenderer, statsX, statsY, statsW, statsH, VW * 0.025f);
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.20f, 0.40f));
        shapeRenderer.rect(statsX + VW * 0.03f, statsY + statsH - VH * 0.003f, statsW - VW * 0.06f, VH * 0.002f);

        shapeRenderer.end();

        // 5. Buttons
        UiSkin.drawButtonSR(shapeRenderer, "green",  playBtnX, playBtnY, playBtnW, playBtnH);
        UiSkin.drawButtonSR(shapeRenderer, "yellow", menuBtnX, menuBtnY, menuBtnW, menuBtnH);
        UiSkin.drawButtonSR(shapeRenderer, "red",    exitBtnX, exitBtnY, exitBtnW, exitBtnH);

        // 6. Text Rendering
        spriteBatch.begin();

        titleFont.setColor(new Color(1f, 0.88f, 0.28f, 1f));
        glyphLayout.setText(titleFont, "VICTORY!");
        titleFont.draw(spriteBatch, "VICTORY!", (VW - glyphLayout.width) / 2f, VH * 0.94f);

        String winnerAnimal = rankings.isEmpty() ? "CHAMPION" : getAnimalName(rankings.get(0).getColor());
        String winnerColor = rankings.isEmpty() ? "" : colorName(rankings.get(0).getColor());
        String winnerBanner = winnerAnimal + " (" + winnerColor + ") WINS!";
        winnerFont.setColor(rankings.isEmpty() ? Color.WHITE : BoardRenderer.getPlayerColor(rankings.get(0).getColor()));
        glyphLayout.setText(winnerFont, winnerBanner);
        winnerFont.draw(spriteBatch, winnerBanner, (VW - glyphLayout.width) / 2f, VH * 0.86f);

        // Podium text
        String[] rankLabels = { "1st", "2nd", "3rd" };
        for (int d = 0; d < 3; d++) {
            int ri = drawOrder[d];
            if (ri >= rankings.size()) continue;
            Player pl = rankings.get(ri);
            float px = VW / 2f + podXOffsets[d] - podW / 2f;
            float ph = podHPct[ri];

            rankFont.setColor(Color.WHITE);
            glyphLayout.setText(rankFont, rankLabels[ri]);
            rankFont.draw(spriteBatch, rankLabels[ri],
                    px + (podW - glyphLayout.width) / 2f,
                    podBaseY + ph - VH * 0.010f);

            labelFont.setColor(BoardRenderer.getPlayerColor(pl.getColor()));
            String nameStr = pl.getDisplayName() != null && !pl.getDisplayName().isEmpty()
                    ? pl.getDisplayName()
                    : colorName(pl.getColor());
            glyphLayout.setText(labelFont, nameStr);
            labelFont.draw(spriteBatch, nameStr,
                    px + (podW - glyphLayout.width) / 2f,
                    podBaseY - VH * 0.012f);
        }

        // 4th player if 4 players
        if (rankings.size() >= 4) {
            Player p4 = rankings.get(3);
            labelFont.setColor(new Color(0.58f, 0.55f, 0.68f, 0.90f));
            String p4Name = p4.getDisplayName() != null ? p4.getDisplayName() : colorName(p4.getColor());
            glyphLayout.setText(labelFont, "4th: " + p4Name);
            labelFont.draw(spriteBatch, "4th: " + p4Name, (VW - glyphLayout.width) / 2f, podBaseY - VH * 0.040f);
        }

        // Match Stats Details
        statsFont.setColor(new Color(1f, 0.88f, 0.35f, 1f));
        glyphLayout.setText(statsFont, "MATCH PERFORMANCE");
        statsFont.draw(spriteBatch, "MATCH PERFORMANCE", (VW - glyphLayout.width) / 2f, statsY + statsH - VH * 0.018f);

        float statRowY = statsY + statsH - VH * 0.055f;
        if (rankings != null) {
            int count = Math.min(rankings.size(), 4);
            float colW = statsW / count;
            for (int i = 0; i < count; i++) {
                Player p = rankings.get(i);
                float colX = statsX + i * colW;
                int homePieces = countPiecesInHome(p);

                statsFont.setColor(BoardRenderer.getPlayerColor(p.getColor()));
                String header = colorName(p.getColor());
                glyphLayout.setText(statsFont, header);
                statsFont.draw(spriteBatch, header, colX + (colW - glyphLayout.width) / 2f, statRowY);

                statsFont.setColor(new Color(0.85f, 0.82f, 0.94f, 0.9f));
                String homeStr = homePieces + " / 4 Home";
                glyphLayout.setText(statsFont, homeStr);
                statsFont.draw(spriteBatch, homeStr, colX + (colW - glyphLayout.width) / 2f, statRowY - VH * 0.035f);

                String roleStr = p.isAi() ? "[AI BOT]" : "[HUMAN]";
                glyphLayout.setText(statsFont, roleStr);
                statsFont.draw(spriteBatch, roleStr, colX + (colW - glyphLayout.width) / 2f, statRowY - VH * 0.065f);
            }
        }

        // Button labels
        buttonFont.setColor(new Color(0.06f, 0.18f, 0.04f, 1f));
        glyphLayout.setText(buttonFont, "REMATCH");
        buttonFont.draw(spriteBatch, "REMATCH",
                playBtnX + (playBtnW - glyphLayout.width) / 2f,
                playBtnY + playBtnH / 2f + glyphLayout.height / 2f);

        buttonFont.setColor(new Color(0.12f, 0.08f, 0.02f, 1f));
        glyphLayout.setText(buttonFont, "MAIN MENU");
        buttonFont.draw(spriteBatch, "MAIN MENU",
                menuBtnX + (menuBtnW - glyphLayout.width) / 2f,
                menuBtnY + menuBtnH / 2f + glyphLayout.height / 2f);

        buttonFont.setColor(Color.WHITE);
        glyphLayout.setText(buttonFont, "EXIT");
        buttonFont.draw(spriteBatch, "EXIT",
                exitBtnX + (exitBtnW - glyphLayout.width) / 2f,
                exitBtnY + exitBtnH / 2f + glyphLayout.height / 2f);

        spriteBatch.end();

        // 7. Render ConfirmDialog if active
        if (confirmDialog.isVisible()) {
            confirmDialog.render(shapeRenderer, spriteBatch, titleFont, labelFont, buttonFont);
        }
    }

    private int countPiecesInHome(Player player) {
        if (player == null || player.getPieces() == null) return 0;
        int count = 0;
        for (Piece p : player.getPieces()) {
            if (p.getLocation() != null && p.getLocation().getType() == LocationType.FINAL_HOME) {
                count++;
            }
        }
        return count;
    }

    private String getAnimalName(PlayerColor color) {
        switch (color) {
            case RED: return "Lion";
            case BLUE: return "Elephant";
            case GREEN: return "Eagle";
            case YELLOW: return "Horse";
            default: return "";
        }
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
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
            if (confirmDialog.isVisible()) {
                confirmDialog.hide();
                return true;
            }
            confirmDialog.show("MAIN MENU", "Return to Main Menu?", "MENU", "CANCEL", false,
                    () -> game.showMainMenu());
            return true;
        }
        return false;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector3 t = ScreenScale.unproject(viewport, screenX, screenY);

        if (confirmDialog.isVisible()) {
            return confirmDialog.touchDown(t.x, t.y);
        }

        if (t.x >= playBtnX && t.x <= playBtnX + playBtnW &&
            t.y >= playBtnY && t.y <= playBtnY + playBtnH) {
            AudioManager.getInstance().playButtonClick();
            if (rankings != null && !rankings.isEmpty()) {
                // Rematch with the exact same players / AI configuration!
                game.startPowerSelection(rankings);
            } else {
                game.showGameSetup();
            }
            return true;
        }

        if (t.x >= menuBtnX && t.x <= menuBtnX + menuBtnW &&
            t.y >= menuBtnY && t.y <= menuBtnY + menuBtnH) {
            AudioManager.getInstance().playButtonClick();
            game.showMainMenu();
            return true;
        }

        if (t.x >= exitBtnX && t.x <= exitBtnX + exitBtnW &&
            t.y >= exitBtnY && t.y <= exitBtnY + exitBtnH) {
            AudioManager.getInstance().playButtonClick();
            confirmDialog.show("EXIT GAME", "Exit Power Ludo to desktop?", "EXIT", "CANCEL", true,
                    () -> game.exitGame());
            return true;
        }

        return false;
    }

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void pause()  { }
    @Override public void resume() { }
    @Override public void hide()   { }

    @Override
    public void dispose() {
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (spriteBatch   != null) spriteBatch.dispose();
        if (titleFont     != null) titleFont.dispose();
        if (winnerFont    != null) winnerFont.dispose();
        if (rankFont      != null) rankFont.dispose();
        if (buttonFont    != null) buttonFont.dispose();
        if (labelFont     != null) labelFont.dispose();
        if (statsFont     != null) statsFont.dispose();
    }
}