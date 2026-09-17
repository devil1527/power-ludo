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
import com.hiddenpower.ludo.config.BoardCornerConfig;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.render.BoardRenderer;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;

import java.util.ArrayList;
import java.util.List;

import static com.hiddenpower.ludo.render.ScreenScale.VH;
import static com.hiddenpower.ludo.render.ScreenScale.VW;

/**
 * Player count, roster, and dynamic color selection screen.
 * Allows configuring 2, 3, or 4 players.
 * In 2-player mode, each player can freely pick any color while the game
 * ensures they are placed at strictly opposite board corners.
 * Includes visual feedback and conflict prevention for taken colors.
 */
public class GameSetupScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private final boolean soloMode;

    private OrthographicCamera camera;
    private FitViewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont, subtitleFont, countFont, labelFont, smallFont, backFont, badgeFont, chipFont;
    private GlyphLayout glyphLayout;

    private int selectedCount = 2;
    private float stateTime = 0f;

    // Slot AI toggles: index 0 to 3
    private final boolean[] slotIsAi = new boolean[4];

    // Slot Color selections: index 0 to 3
    private final PlayerColor[] slotColor = new PlayerColor[] {
        PlayerColor.RED, PlayerColor.GREEN, PlayerColor.BLUE, PlayerColor.YELLOW
    };

    private static final PlayerColor[] ALL_COLORS = {
        PlayerColor.RED, PlayerColor.BLUE, PlayerColor.GREEN, PlayerColor.YELLOW
    };

    // Layout
    private final float[][] countRects = new float[3][4];     // 2, 3, 4 players
    private final float[][] slotRects  = new float[4][4];     // Player slots
    private final float[][] toggleRects= new float[4][4];     // [HUMAN]/[BOT] buttons
    private final float[][][] chipRects = new float[4][4][4]; // [slot][color][x,y,w,h]
    private float startX, startY, startW, startH;
    private float backX, backY, backW, backH;

    private static final int PARTICLE_COUNT = 25;
    private final float[] pX = new float[PARTICLE_COUNT];
    private final float[] pY = new float[PARTICLE_COUNT];
    private final float[] pSpeed = new float[PARTICLE_COUNT];
    private final float[] pSize  = new float[PARTICLE_COUNT];

    public GameSetupScreen(HiddenPowersLudo game) {
        this(game, false);
    }

    public GameSetupScreen(HiddenPowersLudo game, boolean soloMode) {
        this.game = game;
        this.soloMode = soloMode;

        // Default roster: in solo mode, slot 0 is human, slots 1-3 are AI bots
        slotIsAi[0] = false;
        slotIsAi[1] = soloMode;
        slotIsAi[2] = soloMode;
        slotIsAi[3] = soloMode;

        ensureNoColorConflicts();
    }

    @Override
    public void show() {
        camera   = ScreenScale.newCamera();
        viewport = ScreenScale.newViewport(camera);
        shapeRenderer = new ShapeRenderer();
        spriteBatch   = new SpriteBatch();
        glyphLayout   = new GlyphLayout();

        titleFont    = ScreenScale.font(VW * 0.075f, new Color(1f, 0.88f, 0.28f, 1f), true);
        subtitleFont = ScreenScale.font(VW * 0.028f, new Color(0.68f, 0.65f, 0.80f, 1f), false);
        countFont    = ScreenScale.font(VW * 0.090f, new Color(1f, 0.95f, 0.70f, 1f), true);
        labelFont    = ScreenScale.font(VW * 0.035f, new Color(0.94f, 0.92f, 0.98f, 1f), true);
        smallFont    = ScreenScale.font(VW * 0.024f, new Color(0.70f, 0.68f, 0.82f, 1f), false);
        backFont     = ScreenScale.font(VW * 0.033f, new Color(0.85f, 0.80f, 0.95f, 1f), false);
        badgeFont    = ScreenScale.font(VW * 0.026f, Color.WHITE, true);
        chipFont     = ScreenScale.font(VW * 0.022f, Color.WHITE, true);

        layout();
        initParticles();
        Gdx.input.setInputProcessor(this);
        AudioManager.getInstance().playMenuMusic();
    }

    private void layout() {
        backX = VW * 0.04f;
        backY = VH - VH * 0.070f;
        backW = VW * 0.22f;
        backH = VH * 0.050f;

        // 3 count cards (2, 3, 4 players)
        float optW = VW * 0.275f;
        float optH = VH * 0.115f;
        float gap  = VW * 0.035f;
        float totalW = optW * 3 + gap * 2;
        float ox = (VW - totalW) / 2f;
        float oy = VH * 0.710f;

        for (int i = 0; i < 3; i++) {
            countRects[i][0] = ox + i * (optW + gap);
            countRects[i][1] = oy;
            countRects[i][2] = optW;
            countRects[i][3] = optH;
        }

        // 4 player roster cards
        float slotW = VW * 0.90f;
        float slotH = VH * 0.104f;
        float slotX = (VW - slotW) / 2f;
        float slotBaseY = oy - VH * 0.022f;
        float slotGap = VH * 0.016f;

        for (int i = 0; i < 4; i++) {
            float sy = slotBaseY - (i + 1) * (slotH + slotGap);
            slotRects[i][0] = slotX;
            slotRects[i][1] = sy;
            slotRects[i][2] = slotW;
            slotRects[i][3] = slotH;

            // [HUMAN]/[BOT] toggle button on top-right of slot
            float btnW = VW * 0.21f;
            float btnH = slotH * 0.38f;
            float bx = slotX + slotW - btnW - VW * 0.025f;
            float by = sy + slotH * 0.54f;
            toggleRects[i][0] = bx;
            toggleRects[i][1] = by;
            toggleRects[i][2] = btnW;
            toggleRects[i][3] = btnH;

            // 4 Color chips on bottom-right of slot
            float chipD = VW * 0.058f;
            float chipGap = VW * 0.012f;
            float totalChipsW = chipD * 4 + chipGap * 3;
            float chipsStartX = slotX + slotW - totalChipsW - VW * 0.025f;
            float chipY = sy + slotH * 0.10f;

            for (int c = 0; c < 4; c++) {
                float cx = chipsStartX + c * (chipD + chipGap);
                chipRects[i][c][0] = cx;
                chipRects[i][c][1] = chipY;
                chipRects[i][c][2] = chipD;
                chipRects[i][c][3] = chipD;
            }
        }

        // START BATTLE button
        startW = VW * 0.72f;
        startH = VH * 0.078f;
        startX = (VW - startW) / 2f;
        startY = VH * 0.035f;
    }

    private void initParticles() {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pX[i]    = MathUtils.random(0, VW);
            pY[i]    = MathUtils.random(0, VH);
            pSpeed[i] = MathUtils.random(VH * 0.013f, VH * 0.038f);
            pSize[i]  = MathUtils.random(VW * 0.003f, VW * 0.006f);
        }
    }

    private void ensureNoColorConflicts() {
        List<PlayerColor> used = new ArrayList<>();
        for (int i = 0; i < selectedCount; i++) {
            PlayerColor cur = slotColor[i];
            if (used.contains(cur)) {
                // Find first unused color
                for (PlayerColor c : ALL_COLORS) {
                    if (!used.contains(c)) {
                        slotColor[i] = c;
                        break;
                    }
                }
            }
            used.add(slotColor[i]);
        }
    }

    @Override
    public void render(float delta) {
        stateTime += delta;

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pY[i] += pSpeed[i] * delta;
            pX[i] += MathUtils.sin(stateTime * 0.6f + i * 0.4f) * VW * 0.010f * delta;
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

        // Background glow
        float breathe = 0.03f + 0.015f * MathUtils.sin(stateTime * 0.9f);
        shapeRenderer.setColor(new Color(0.14f, 0.08f, 0.32f, breathe * 2f));
        shapeRenderer.circle(VW / 2f, VH * 0.48f, VW * 0.70f);

        // Back button
        shapeRenderer.setColor(new Color(0.14f, 0.11f, 0.28f, 0.85f));
        UiSkin.drawRR(shapeRenderer, backX, backY, backW, backH, VW * 0.020f);
        shapeRenderer.setColor(new Color(0.70f, 0.65f, 0.85f, 0.7f));
        float arrowCX = backX + backW * 0.22f, arrowCY = backY + backH / 2f, arrowH = backH * 0.35f;
        shapeRenderer.triangle(arrowCX, arrowCY, arrowCX + VW * 0.025f, arrowCY + arrowH, arrowCX + VW * 0.025f, arrowCY - arrowH);

        // 1. Draw Player Count Cards
        for (int i = 0; i < 3; i++) {
            int cnt = i + 2;
            boolean sel = (cnt == selectedCount);
            float x = countRects[i][0], y = countRects[i][1];
            float w = countRects[i][2], h = countRects[i][3];

            if (sel) {
                float p = 0.22f + 0.14f * MathUtils.sin(stateTime * 3f);
                shapeRenderer.setColor(new Color(1f, 0.82f, 0.15f, p));
                UiSkin.drawRR(shapeRenderer, x - VW*0.012f, y - VH*0.008f, w + VW*0.024f, h + VH*0.016f, VW*0.028f);
            }

            shapeRenderer.setColor(sel ? new Color(0.18f, 0.13f, 0.36f, 0.97f) : new Color(0.10f, 0.08f, 0.20f, 0.88f));
            UiSkin.drawRR(shapeRenderer, x, y, w, h, VW * 0.025f);

            if (sel) {
                shapeRenderer.setColor(new Color(1f, 0.84f, 0.22f, 0.85f));
                shapeRenderer.rect(x + VW*0.02f, y + h - VH*0.003f, w - VW*0.04f, VH*0.003f);
            }
        }

        // 2. Draw Active Player Roster Slots
        for (int i = 0; i < selectedCount; i++) {
            float x = slotRects[i][0], y = slotRects[i][1];
            float w = slotRects[i][2], h = slotRects[i][3];
            PlayerColor curColor = slotColor[i];
            Color pc = BoardRenderer.getPlayerColor(curColor);

            shapeRenderer.setColor(new Color(0.10f, 0.08f, 0.22f, 0.95f));
            UiSkin.drawRR(shapeRenderer, x, y, w, h, VW * 0.024f);

            // Left vertical accent stripe
            shapeRenderer.setColor(pc);
            UiSkin.drawRR(shapeRenderer, x + VW*0.012f, y + VH*0.010f, VW*0.018f, h - VH*0.020f, VW*0.008f);

            // Left circular color medallion
            float dotX = x + VW * 0.075f;
            float dotY = y + h * 0.70f;
            float dotR = VW * 0.025f;
            shapeRenderer.setColor(new Color(pc.r, pc.g, pc.b, 0.30f));
            shapeRenderer.circle(dotX, dotY, dotR + 3f);
            shapeRenderer.setColor(pc);
            shapeRenderer.circle(dotX, dotY, dotR);

            // Draw Color Selection Chips
            for (int c = 0; c < 4; c++) {
                PlayerColor chipColor = ALL_COLORS[c];
                Color chipC = BoardRenderer.getPlayerColor(chipColor);
                float cx = chipRects[i][c][0];
                float cy = chipRects[i][c][1];
                float cd = chipRects[i][c][2];
                float radius = cd / 2f;
                float centerChipX = cx + radius;
                float centerChipY = cy + radius;

                boolean isSelected = (curColor == chipColor);

                if (isSelected) {
                    // Selected: glowing golden ring
                    float ringPulse = 0.5f + 0.3f * MathUtils.sin(stateTime * 4f);
                    shapeRenderer.setColor(new Color(1f, 0.88f, 0.25f, ringPulse));
                    shapeRenderer.circle(centerChipX, centerChipY, radius + VW * 0.006f);

                    shapeRenderer.setColor(chipC);
                    shapeRenderer.circle(centerChipX, centerChipY, radius);

                    // Inner white dot
                    shapeRenderer.setColor(Color.WHITE);
                    shapeRenderer.circle(centerChipX, centerChipY, radius * 0.35f);
                } else {
                    // Available color chip: vibrant and clickable (swaps on tap)
                    shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.35f));
                    shapeRenderer.circle(centerChipX + 1, centerChipY - 1, radius);
                    shapeRenderer.setColor(new Color(chipC.r, chipC.g, chipC.b, 0.85f));
                    shapeRenderer.circle(centerChipX, centerChipY, radius);
                }
            }
        }

        // START BATTLE button glow
        float sp = 0.25f + 0.18f * MathUtils.sin(stateTime * 3.5f);
        shapeRenderer.setColor(new Color(1f, 0.82f, 0.12f, sp));
        UiSkin.drawRR(shapeRenderer, startX - VW*0.020f, startY - VH*0.012f, startW + VW*0.040f, startH + VH*0.024f, VW*0.038f);

        shapeRenderer.end();

        // Draw Buttons
        for (int i = 0; i < selectedCount; i++) {
            float tx = toggleRects[i][0], ty = toggleRects[i][1], tw = toggleRects[i][2], th = toggleRects[i][3];
            boolean isAi = slotIsAi[i];
            UiSkin.drawButtonSR(shapeRenderer, isAi ? "blue" : "green", tx, ty, tw, th);
        }
        UiSkin.drawButtonSR(shapeRenderer, "yellow", startX, startY, startW, startH);

        // Typography
        spriteBatch.begin();

        // Screen title
        glyphLayout.setText(titleFont, soloMode ? "SOLO BATTLE SETUP" : "PASS & PLAY SETUP");
        titleFont.draw(spriteBatch, soloMode ? "SOLO BATTLE SETUP" : "PASS & PLAY SETUP", (VW - glyphLayout.width) / 2f, VH * 0.94f);

        String subtitleText = selectedCount == 2
                ? "Choose player colors (Opposite positions guaranteed!)"
                : "Choose player count, colors, and toggle AI bots";
        glyphLayout.setText(subtitleFont, subtitleText);
        subtitleFont.draw(spriteBatch, subtitleText, (VW - glyphLayout.width) / 2f, VH * 0.88f);

        // Back button text
        backFont.draw(spriteBatch, "BACK", backX + VW * 0.070f, backY + backH / 2f + VH * 0.010f);

        // Count cards
        for (int i = 0; i < 3; i++) {
            int cnt = i + 2;
            boolean sel = (cnt == selectedCount);
            float x = countRects[i][0], y = countRects[i][1], w = countRects[i][2], h = countRects[i][3];

            countFont.setColor(sel ? new Color(1f, 0.92f, 0.55f, 1f) : new Color(0.50f, 0.48f, 0.60f, 0.70f));
            glyphLayout.setText(countFont, String.valueOf(cnt));
            countFont.draw(spriteBatch, String.valueOf(cnt), x + (w - glyphLayout.width) / 2f, y + h - VH * 0.016f);

            smallFont.setColor(sel ? new Color(0.90f, 0.88f, 1f, 0.95f) : new Color(0.45f, 0.42f, 0.55f, 0.70f));
            String lbl = cnt + " Players";
            glyphLayout.setText(smallFont, lbl);
            smallFont.draw(spriteBatch, lbl, x + (w - glyphLayout.width) / 2f, y + VH * 0.032f);
        }

        // Find primary human player index
        int primaryHumanIdx = -1;
        for (int p = 0; p < selectedCount; p++) {
            if (!slotIsAi[p]) {
                primaryHumanIdx = p;
                break;
            }
        }

        // Roster slots
        for (int i = 0; i < selectedCount; i++) {
            float x = slotRects[i][0], y = slotRects[i][1], h = slotRects[i][3];
            PlayerColor curColor = slotColor[i];
            boolean isAi = slotIsAi[i];

            labelFont.setColor(new Color(0.96f, 0.94f, 1f, 1f));
            String nameText = "P" + (i + 1) + ": " + getAnimalName(curColor) + " (" + curColor.name() + ")";
            labelFont.draw(spriteBatch, nameText, x + VW * 0.12f, y + h * 0.78f);

            smallFont.setColor(isAi ? new Color(0.45f, 0.75f, 1f, 0.95f) : new Color(0.45f, 0.95f, 0.55f, 0.95f));
            String roleText;
            if (isAi) {
                roleText = "Automated AI Bot";
            } else if (i == primaryHumanIdx) {
                roleText = "Human Player (You)";
            } else {
                roleText = "Local Human Player";
            }
            smallFont.draw(spriteBatch, roleText, x + VW * 0.12f, y + h * 0.35f);

            // Toggle button text
            float tx = toggleRects[i][0], ty = toggleRects[i][1], tw = toggleRects[i][2], th = toggleRects[i][3];
            String toggleText = isAi ? "BOT" : "HUMAN";
            badgeFont.setColor(Color.WHITE);
            glyphLayout.setText(badgeFont, toggleText);
            badgeFont.draw(spriteBatch, toggleText, tx + (tw - glyphLayout.width) / 2f, ty + th / 2f + glyphLayout.height / 2f);

            // Draw letter on chips (R, B, G, Y)
            for (int c = 0; c < 4; c++) {
                PlayerColor chipColor = ALL_COLORS[c];
                float cx = chipRects[i][c][0];
                float cy = chipRects[i][c][1];
                float cd = chipRects[i][c][2];

                String letter = String.valueOf(chipColor.name().charAt(0));
                chipFont.setColor(Color.WHITE);
                glyphLayout.setText(chipFont, letter);
                chipFont.draw(spriteBatch, letter,
                        cx + (cd - glyphLayout.width) / 2f,
                        cy + cd / 2f + glyphLayout.height / 2f);
            }
        }

        // START BATTLE text
        labelFont.setColor(new Color(0.12f, 0.08f, 0.02f, 1f));
        glyphLayout.setText(labelFont, "START BATTLE");
        labelFont.draw(spriteBatch, "START BATTLE", startX + (startW - glyphLayout.width) / 2f, startY + startH / 2f + glyphLayout.height / 2f);

        spriteBatch.end();
    }

    private String getAnimalName(PlayerColor c) {
        switch (c) {
            case RED: return "Lion";
            case BLUE: return "Elephant";
            case GREEN: return "Eagle";
            case YELLOW: return "Horse";
            default: return "";
        }
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector3 t = ScreenScale.unproject(viewport, screenX, screenY);

        // Back
        if (t.x >= backX && t.x <= backX + backW && t.y >= backY && t.y <= backY + backH) {
            AudioManager.getInstance().playButtonClick();
            game.showModeSelect();
            return true;
        }

        // Player count selection
        for (int i = 0; i < 3; i++) {
            float x = countRects[i][0], y = countRects[i][1], w = countRects[i][2], h = countRects[i][3];
            if (t.x >= x && t.x <= x + w && t.y >= y && t.y <= y + h) {
                AudioManager.getInstance().playButtonClick();
                selectedCount = i + 2;
                ensureNoColorConflicts();
                return true;
            }
        }

        // Human / Bot toggles
        for (int i = 0; i < selectedCount; i++) {
            float tx = toggleRects[i][0], ty = toggleRects[i][1], tw = toggleRects[i][2], th = toggleRects[i][3];
            if (t.x >= tx && t.x <= tx + tw && t.y >= ty && t.y <= ty + th) {
                AudioManager.getInstance().playButtonClick();
                slotIsAi[i] = !slotIsAi[i];
                return true;
            }
        }

        // Color chips selection
        for (int i = 0; i < selectedCount; i++) {
            for (int c = 0; c < 4; c++) {
                float cx = chipRects[i][c][0];
                float cy = chipRects[i][c][1];
                float cd = chipRects[i][c][2];
                // Slightly expanded tap area for comfortable touch
                float pad = VW * 0.015f;
                if (t.x >= cx - pad && t.x <= cx + cd + pad && t.y >= cy - pad && t.y <= cy + cd + pad) {
                    PlayerColor clickedColor = ALL_COLORS[c];
                    if (slotColor[i] == clickedColor) {
                        return true; // Already selected
                    }

                    // Check if taken by another active player — if so, SWAP colors!
                    int otherSlot = -1;
                    for (int other = 0; other < selectedCount; other++) {
                        if (other != i && slotColor[other] == clickedColor) {
                            otherSlot = other;
                            break;
                        }
                    }

                    if (otherSlot != -1) {
                        PlayerColor prevColor = slotColor[i];
                        slotColor[i] = clickedColor;
                        slotColor[otherSlot] = prevColor;
                    } else {
                        slotColor[i] = clickedColor;
                    }

                    AudioManager.getInstance().playButtonClick();
                    return true;
                }
            }
        }

        // Start battle
        if (t.x >= startX && t.x <= startX + startW && t.y >= startY && t.y <= startY + startH) {
            AudioManager.getInstance().playButtonClick();
            startGameWithConfig();
            return true;
        }

        return false;
    }

    private void startGameWithConfig() {
        // Find primary human player index
        int primaryIndex = 0;
        for (int i = 0; i < selectedCount; i++) {
            if (!slotIsAi[i]) {
                primaryIndex = i;
                break;
            }
        }

        List<Player> players = new ArrayList<>();
        for (int i = 0; i < selectedCount; i++) {
            PlayerColor color = slotColor[i];
            Player player = new Player(color);
            boolean isAi = slotIsAi[i];
            player.setAi(isAi);

            String animal = getAnimalName(color);
            String name;
            if (isAi) {
                name = "Bot " + animal;
            } else if (i == primaryIndex) {
                name = animal + " (You)";
            } else {
                name = animal + " (P" + (i + 1) + ")";
            }
            player.setDisplayName(name);
            players.add(player);
        }

        // Reorder players so that the primary human player ("You") is at index 0,
        // ensuring they take the first roll and own Corner 0 (Bottom-Left)
        if (primaryIndex > 0) {
            List<Player> reordered = new ArrayList<>();
            reordered.add(players.get(primaryIndex));
            for (int i = 0; i < players.size(); i++) {
                if (i != primaryIndex) {
                    reordered.add(players.get(i));
                }
            }
            players = reordered;
        }

        // Create corner configuration (guarantees Player 0 sits at Bottom Corner 0, and 2-player mode is strictly opposite)
        BoardCornerConfig cornerConfig = BoardCornerConfig.createForPlayers(players);
        game.startPowerSelection(players, cornerConfig);
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
            AudioManager.getInstance().playButtonClick();
            game.showModeSelect();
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
        if (subtitleFont  != null) subtitleFont.dispose();
        if (countFont     != null) countFont.dispose();
        if (labelFont     != null) labelFont.dispose();
        if (smallFont     != null) smallFont.dispose();
        if (backFont      != null) backFont.dispose();
        if (badgeFont     != null) badgeFont.dispose();
        if (chipFont      != null) chipFont.dispose();
    }
}