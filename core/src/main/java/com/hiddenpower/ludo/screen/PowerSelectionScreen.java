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
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.power.PowerDefinition;
import com.hiddenpower.ludo.power.PowerInstance;
import com.hiddenpower.ludo.render.BoardRenderer;
import com.hiddenpower.ludo.render.Fonts;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Power selection screen — premium UI.
 * Each player (in pass-and-play secrecy) picks 2 powers from a card grid.
 * Cards show name, category badge, and description text.
 */
public class PowerSelectionScreen extends InputAdapter implements Screen {

    public interface SelectionCompleteListener {
        void onAllPlayersSelected(List<Player> players);
    }

    private enum Phase { HANDOFF, SELECTING }

    private final List<PowerDefinition> allPowers;
    private final List<Player> players;
    private SelectionCompleteListener listener;

    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont;
    private BitmapFont cardNameFont;
    private BitmapFont cardDescFont;
    private BitmapFont categoryFont;
    private BitmapFont buttonFont;
    private BitmapFont handoffFont;
    private BitmapFont handoffSubFont;
    private GlyphLayout glyphLayout;

    private int screenWidth  = 800;
    private int screenHeight = 800;
    private float stateTime  = 0f;

    private Phase phase      = Phase.HANDOFF;
    private int currentPlayerIndex = 0;

    // Card layout (derived via ScreenScale at runtime)
    private static final int COLS = 2;
    private float cardW, cardH, cardGapX, cardGapY;

    private float gridStartX, gridStartY;
    private List<PowerDefinition> shuffledPowers;
    private final List<Integer> selected = new ArrayList<>();

    // Confirm button
    private float confirmX, confirmY, confirmW, confirmH;
    // Handoff ready button
    private float readyX, readyY, readyW, readyH;

    public PowerSelectionScreen(List<PowerDefinition> allPowers, List<Player> players) {
        this.allPowers = allPowers;
        this.players   = players;
    }

    public void setSelectionCompleteListener(SelectionCompleteListener l) {
        this.listener = l;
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

        shuffledPowers = new ArrayList<>(allPowers);
        Collections.shuffle(shuffledPowers);

        layout();
        Gdx.input.setInputProcessor(this);
    }

    private void generateFonts() {
        if (titleFont      != null) titleFont.dispose();
        if (cardNameFont   != null) cardNameFont.dispose();
        if (cardDescFont   != null) cardDescFont.dispose();
        if (categoryFont   != null) categoryFont.dispose();
        if (buttonFont     != null) buttonFont.dispose();
        if (handoffFont    != null) handoffFont.dispose();
        if (handoffSubFont != null) handoffSubFont.dispose();
        titleFont      = Fonts.generate(ScreenScale.sp(30), new Color(1f, 0.88f, 0.28f, 1f), true);
        cardNameFont   = Fonts.generate(ScreenScale.sp(20), new Color(0.96f, 0.94f, 1.00f, 1f), true);
        cardDescFont   = Fonts.generate(ScreenScale.sp(13), new Color(0.72f, 0.70f, 0.82f, 1f), false);
        categoryFont   = Fonts.generate(ScreenScale.sp(12), new Color(1f, 1f, 1f, 1f), true);
        buttonFont     = Fonts.generate(ScreenScale.sp(22), new Color(0.10f, 0.06f, 0.02f, 1f), false);
        handoffFont    = Fonts.generate(ScreenScale.sp(38), new Color(1f, 0.88f, 0.28f, 1f), true);
        handoffSubFont = Fonts.generate(ScreenScale.sp(20), new Color(0.75f, 0.72f, 0.88f, 1f), false);
    }

    private void layout() {
        cardW    = Math.min(ScreenScale.dp(320), (screenWidth - ScreenScale.dp(40)) / COLS);
        cardH    = ScreenScale.dp(130);
        cardGapX = ScreenScale.dp(20);
        cardGapY = ScreenScale.dp(16);

        int rows = (int) Math.ceil(shuffledPowers.size() / (float) COLS);
        float totalW = COLS * cardW + (COLS - 1) * cardGapX;
        gridStartX = (screenWidth - totalW) / 2f;
        float totalH = rows * cardH + (rows - 1) * cardGapY;
        gridStartY = screenHeight - ScreenScale.dp(90) - totalH;

        confirmW = ScreenScale.dp(260); confirmH = ScreenScale.dp(58);
        confirmX = (screenWidth - confirmW) / 2f;
        confirmY = ScreenScale.dp(20);

        readyW = ScreenScale.dp(260); readyH = ScreenScale.dp(62);
        readyX = (screenWidth - readyW) / 2f;
        readyY = screenHeight * 0.25f;
    }

    @Override
    public void render(float delta) {
        stateTime += delta;

        Gdx.gl.glClearColor(0.05f, 0.04f, 0.12f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        // Shimmer background
        float scroll = (stateTime * 24f) % 60f;
        for (int i = -2; i < screenHeight / 40 + 2; i++) {
            shapeRenderer.setColor(new Color(0.11f, 0.09f, 0.20f, 0.40f));
            shapeRenderer.rect(0, i * 40f + scroll, screenWidth, 18f);
        }
        shapeRenderer.end();

        if (phase == Phase.HANDOFF) {
            renderHandoff();
        } else {
            renderSelection();
        }
    }

    private void renderHandoff() {
        Player p = players.get(currentPlayerIndex);
        Color pc = BoardRenderer.getPlayerColor(p.getColor());

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        // Player colour glow
        float glow = 0.10f + 0.06f * MathUtils.sin(stateTime * 2.2f);
        shapeRenderer.setColor(new Color(pc.r, pc.g, pc.b, glow));
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.62f, screenWidth * 0.5f);
        // Avatar circle
        shapeRenderer.setColor(new Color(pc.r * 0.3f, pc.g * 0.3f, pc.b * 0.3f, 0.9f));
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.62f, 70f);
        shapeRenderer.setColor(pc);
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.62f, 55f);
        shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.25f));
        shapeRenderer.circle(screenWidth / 2f - 18f, screenHeight * 0.62f + 18f, 22f);
        // Initial letter circle bg
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.4f));
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.62f, 26f);
        // Ready button glow
        float rPulse = 0.25f + 0.15f * MathUtils.sin(stateTime * 3f);
        shapeRenderer.setColor(new Color(1f, 0.82f, 0.12f, rPulse));
        UiSkin.drawRR(shapeRenderer, readyX - 8, readyY - 8, readyW + 16, readyH + 16, 16f);
        shapeRenderer.end();

        UiSkin.drawButtonSR(shapeRenderer, "yellow", readyX, readyY, readyW, readyH);

        spriteBatch.begin();
        handoffFont.setColor(new Color(1f, 0.88f, 0.28f, 1f));
        handoffFont.draw(spriteBatch, colorName(p.getColor()) + " Player", screenWidth / 2f - 130f, screenHeight * 0.82f);
        handoffSubFont.setColor(new Color(0.75f, 0.72f, 0.88f, 1f));
        handoffSubFont.draw(spriteBatch, "Pass the device to this player.", screenWidth / 2f - 155f, screenHeight * 0.74f);
        handoffSubFont.draw(spriteBatch, "Don't show the screen to others!", screenWidth / 2f - 162f, screenHeight * 0.70f);
        // Initial
        handoffFont.setColor(new Color(1f, 1f, 1f, 0.9f));
        String init = colorName(p.getColor()).substring(0, 1);
        handoffFont.draw(spriteBatch, init, screenWidth / 2f - 13f, screenHeight * 0.62f + 16f);

        buttonFont.setColor(new Color(0.10f, 0.06f, 0.02f, 1f));
        glyphLayout.setText(buttonFont, "I'M READY");
        buttonFont.draw(spriteBatch, "I'M READY", readyX + (readyW - glyphLayout.width) / 2f, readyY + readyH / 2f + glyphLayout.height / 2f);
        spriteBatch.end();
    }

    private void renderSelection() {
        Player p = players.get(currentPlayerIndex);
        Color pc = BoardRenderer.getPlayerColor(p.getColor());

        // Title bar
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(new Color(pc.r * 0.2f, pc.g * 0.2f, pc.b * 0.2f, 0.9f));
        shapeRenderer.rect(0, screenHeight - 76f, screenWidth, 76f);
        shapeRenderer.end();

        // Power cards
        for (int i = 0; i < shuffledPowers.size(); i++) {
            renderCard(i, shuffledPowers.get(i));
        }

        // Bottom tray (selected count)
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(new Color(0.08f, 0.06f, 0.16f, 0.95f));
        shapeRenderer.rect(0, 0, screenWidth, 88f);
        shapeRenderer.end();

        // Confirm button
        boolean canConfirm = selected.size() == 2;
        UiSkin.drawButtonSR(shapeRenderer, canConfirm ? "yellow" : "grey", confirmX, confirmY, confirmW, confirmH);

        spriteBatch.begin();
        // Title
        titleFont.setColor(pc);
        titleFont.draw(spriteBatch, colorName(p.getColor()) + " - Pick 2 Powers", 18f, screenHeight - 26f);
        cardDescFont.setColor(new Color(0.65f, 0.62f, 0.78f, 1f));
        cardDescFont.draw(spriteBatch, "Tap a card to select/deselect. Selected: " + selected.size() + "/2",
                18f, screenHeight - 50f);

        buttonFont.setColor(canConfirm ? new Color(0.10f, 0.06f, 0.02f, 1f) : new Color(0.45f, 0.43f, 0.50f, 1f));
        glyphLayout.setText(buttonFont, "CONFIRM");
        buttonFont.draw(spriteBatch, "CONFIRM", confirmX + (confirmW - glyphLayout.width) / 2f, confirmY + confirmH / 2f + glyphLayout.height / 2f);

        // Tray: show selected power names above the confirm button
        for (int s = 0; s < selected.size(); s++) {
            PowerDefinition def = shuffledPowers.get(selected.get(s));
            cardNameFont.setColor(new Color(1f, 0.90f, 0.55f, 1f));
            cardNameFont.draw(spriteBatch, def.getName().replace("_", " "), 20f + s * 200f, confirmY + confirmH + 22f);
        }
        spriteBatch.end();
    }

    private void renderCard(int idx, PowerDefinition def) {
        int col = idx % COLS;
        int row = idx / COLS;
        int totalRows = (int) Math.ceil(shuffledPowers.size() / (float) COLS);
        float x = gridStartX + col * (cardW + cardGapX);
        float y = gridStartY + (totalRows - 1 - row) * (cardH + cardGapY);

        boolean isSel = selected.contains(idx);
        Color catColor = categoryColor(def.getCategory().name());

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        if (isSel) {
            float p = 0.18f + 0.10f * MathUtils.sin(stateTime * 3f);
            shapeRenderer.setColor(new Color(catColor.r, catColor.g, catColor.b, p));
            UiSkin.drawRR(shapeRenderer, x - 6, y - 6, cardW + 12, cardH + 12, 14f);
        }
        // Card body
        shapeRenderer.setColor(isSel
            ? new Color(0.16f, 0.12f, 0.28f, 0.97f)
            : new Color(0.10f, 0.08f, 0.20f, 0.92f));
        UiSkin.drawRR(shapeRenderer, x, y, cardW, cardH, 10f);

        // Category badge
        shapeRenderer.setColor(new Color(catColor.r, catColor.g, catColor.b, 0.85f));
        UiSkin.drawRR(shapeRenderer, x + cardW - 82f, y + cardH - 26f, 78f, 22f, 6f);

        // Selected checkmark circle
        if (isSel) {
            shapeRenderer.setColor(new Color(catColor.r, catColor.g, catColor.b, 1f));
            shapeRenderer.circle(x + 18f, y + cardH - 18f, 10f);
            shapeRenderer.setColor(new Color(1f, 1f, 1f, 1f));
            shapeRenderer.circle(x + 18f, y + cardH - 18f, 6f);
        }

        shapeRenderer.end();

        spriteBatch.begin();
        cardNameFont.setColor(isSel ? new Color(1f, 0.92f, 0.60f, 1f) : new Color(0.92f, 0.90f, 1f, 1f));
        cardNameFont.draw(spriteBatch, def.getName().replace("_", " "), x + 14f, y + cardH - 12f);

        categoryFont.setColor(Color.WHITE);
        categoryFont.draw(spriteBatch, def.getCategory().name(), x + cardW - 78f, y + cardH - 10f);

        String desc = def.getDescription();
        if (desc != null && !desc.isEmpty()) {
            // Word wrap manually - show up to 2 lines of ~55 chars
            int maxLine = 54;
            String line1 = desc.length() > maxLine ? desc.substring(0, maxLine) : desc;
            String line2 = desc.length() > maxLine ? desc.substring(maxLine) : "";
            if (line2.length() > maxLine) line2 = line2.substring(0, maxLine) + "...";
            cardDescFont.setColor(new Color(0.72f, 0.70f, 0.84f, 0.92f));
            cardDescFont.draw(spriteBatch, line1, x + 14f, y + cardH - 42f);
            if (!line2.isEmpty()) cardDescFont.draw(spriteBatch, line2, x + 14f, y + cardH - 58f);
        }

        // Timing badge
        String timing = def.getTimingWindow() != null ? def.getTimingWindow().name().replace("_", " ") : "";
        cardDescFont.setColor(new Color(0.60f, 0.58f, 0.72f, 0.85f));
        cardDescFont.draw(spriteBatch, "Use: " + timing, x + 14f, y + 18f);

        spriteBatch.end();
    }

    private Color categoryColor(String cat) {
        switch (cat) {
            case "MOVEMENT": return new Color(0.30f, 0.65f, 1.00f, 1f);
            case "DEFENSE":  return new Color(0.20f, 0.82f, 0.35f, 1f);
            case "ATTACK":   return new Color(0.90f, 0.22f, 0.22f, 1f);
            case "UTILITY":  return new Color(0.75f, 0.55f, 0.95f, 1f);
            case "CONTROL":  return new Color(1.00f, 0.65f, 0.15f, 1f);
            default:         return new Color(0.60f, 0.58f, 0.72f, 1f);
        }
    }

    private String colorName(PlayerColor c) {
        switch (c) {
            case RED: return "Red"; case BLUE: return "Blue";
            case GREEN: return "Green"; case YELLOW: return "Yellow";
            default: return "???";
        }
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        float worldY = screenHeight - screenY;

        if (phase == Phase.HANDOFF) {
            if (screenX >= readyX && screenX <= readyX + readyW &&
                worldY >= readyY && worldY <= readyY + readyH) {
                selected.clear();
                phase = Phase.SELECTING;
                return true;
            }
            return false;
        }

        // Confirm
        if (selected.size() == 2 &&
            screenX >= confirmX && screenX <= confirmX + confirmW &&
            worldY >= confirmY && worldY <= confirmY + confirmH) {
            applySelection();
            return true;
        }

        // Card tap
        int totalRows = (int) Math.ceil(shuffledPowers.size() / (float) COLS);
        for (int i = 0; i < shuffledPowers.size(); i++) {
            int col = i % COLS;
            int row = i / COLS;
            float x = gridStartX + col * (cardW + cardGapX);
            float y = gridStartY + (totalRows - 1 - row) * (cardH + cardGapY);
            if (screenX >= x && screenX <= x + cardW && worldY >= y && worldY <= y + cardH) {
                if (selected.contains(i)) {
                    selected.remove(Integer.valueOf(i));
                } else if (selected.size() < 2) {
                    selected.add(i);
                }
                return true;
            }
        }
        return false;
    }

    private void applySelection() {
        Player current = players.get(currentPlayerIndex);
        List<PowerDefinition> defs = new ArrayList<>();
        for (int idx : selected) { defs.add(shuffledPowers.get(idx)); }
        current.setPowers(new PowerInstance[]{ new PowerInstance(defs.get(0)), new PowerInstance(defs.get(1)) });

        currentPlayerIndex++;
        if (currentPlayerIndex >= players.size()) {
            if (listener != null) listener.onAllPlayersSelected(players);
        } else {
            phase = Phase.HANDOFF;
        }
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
        if (shapeRenderer  != null) shapeRenderer.dispose();
        if (spriteBatch    != null) spriteBatch.dispose();
        if (titleFont      != null) titleFont.dispose();
        if (cardNameFont   != null) cardNameFont.dispose();
        if (cardDescFont   != null) cardDescFont.dispose();
        if (categoryFont   != null) categoryFont.dispose();
        if (buttonFont     != null) buttonFont.dispose();
        if (handoffFont    != null) handoffFont.dispose();
        if (handoffSubFont != null) handoffSubFont.dispose();
    }
}