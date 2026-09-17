package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.InputAdapter;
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
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.power.PowerDefinition;
import com.hiddenpower.ludo.power.PowerInstance;
import com.hiddenpower.ludo.render.BoardRenderer;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;

import static com.hiddenpower.ludo.render.ScreenScale.VH;
import static com.hiddenpower.ludo.render.ScreenScale.VW;

import com.hiddenpower.ludo.power.PowerSelectionLogic;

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

    public enum SelectionPhase { HANDOFF, SELECTING, COMPLETE }

    private final List<PowerDefinition> allPowers;
    private final List<Player> players;
    private SelectionCompleteListener listener;
    private PowerSelectionLogic selectionLogic;

    private OrthographicCamera camera;
    private FitViewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont, cardNameFont, cardDescFont, categoryFont, buttonFont, handoffFont, handoffSubFont;
    private GlyphLayout glyphLayout;

    private float stateTime = 0f;

    private SelectionPhase phase = SelectionPhase.HANDOFF;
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
        if (allPowers == null || allPowers.isEmpty()) {
            throw new IllegalArgumentException("allPowers must not be null or empty");
        }
        if (players == null || players.isEmpty()) {
            throw new IllegalArgumentException("players must not be null or empty");
        }
        this.allPowers = allPowers;
        this.players   = players;
        this.selectionLogic = new PowerSelectionLogic(allPowers);
    }

    public void setSelectionCompleteListener(SelectionCompleteListener l) {
        this.listener = l;
    }

    public SelectionPhase getPhase() { return phase; }
    public int getCurrentPlayerIndex() { return currentPlayerIndex; }
    public Player getCurrentPlayer() {
        return (currentPlayerIndex >= 0 && currentPlayerIndex < players.size()) ? players.get(currentPlayerIndex) : null;
    }
    public boolean isAllPlayersConfirmed() {
        return currentPlayerIndex >= players.size();
    }
    public PowerSelectionLogic getSelectionLogic() {
        return selectionLogic;
    }
    public void confirmReady() {
        phase = SelectionPhase.SELECTING;
        selected.clear();
    }
    public boolean confirmSelection() {
        if (phase != SelectionPhase.SELECTING) return false;
        if (selectionLogic != null && selectionLogic.isConfirmable()) {
            Player current = players.get(currentPlayerIndex);
            current.setPowers(selectionLogic.confirm());
            advancePlayer();
            return true;
        }
        if (selected.size() == 2) {
            applySelection();
            return true;
        }
        return false;
    }

    @Override
    public void show() {
        camera   = ScreenScale.newCamera();
        viewport = ScreenScale.newViewport(camera);
        shapeRenderer  = new ShapeRenderer();
        spriteBatch    = new SpriteBatch();
        glyphLayout    = new GlyphLayout();
        generateFonts();
        shuffledPowers = new ArrayList<>(allPowers);
        Collections.shuffle(shuffledPowers);
        layout();
        Gdx.input.setInputProcessor(this);
        checkAdvanceIfAi();
    }

    private void generateFonts() {
        if (titleFont      != null) titleFont.dispose();
        if (cardNameFont   != null) cardNameFont.dispose();
        if (cardDescFont   != null) cardDescFont.dispose();
        if (categoryFont   != null) categoryFont.dispose();
        if (buttonFont     != null) buttonFont.dispose();
        if (handoffFont    != null) handoffFont.dispose();
        if (handoffSubFont != null) handoffSubFont.dispose();
        titleFont      = ScreenScale.font(VW * 0.063f, new Color(1f, 0.88f, 0.28f, 1f), true);
        cardNameFont   = ScreenScale.font(VW * 0.042f, new Color(0.96f, 0.94f, 1.00f, 1f), true);
        cardDescFont   = ScreenScale.font(VW * 0.027f, new Color(0.72f, 0.70f, 0.82f, 1f), false);
        categoryFont   = ScreenScale.font(VW * 0.025f, new Color(1f, 1f, 1f, 1f), true);
        buttonFont     = ScreenScale.font(VW * 0.046f, new Color(0.10f, 0.06f, 0.02f, 1f), false);
        handoffFont    = ScreenScale.font(VW * 0.079f, new Color(1f, 0.88f, 0.28f, 1f), true);
        handoffSubFont = ScreenScale.font(VW * 0.042f, new Color(0.75f, 0.72f, 0.88f, 1f), false);
    }

    private void layout() {
        cardW    = VW * 0.450f;              // 45vw each
        cardH    = VH * 0.163f;             // 16.3vh
        cardGapX = VW * 0.042f;             // 4.2vw
        cardGapY = VH * 0.020f;             // 2vh

        int rows = (int) Math.ceil(shuffledPowers.size() / (float) COLS);
        float totalW = COLS * cardW + (COLS - 1) * cardGapX;
        gridStartX = (VW - totalW) / 2f;
        float totalH = rows * cardH + (rows - 1) * cardGapY;
        gridStartY = VH - VH * 0.113f - totalH;

        confirmW = VW * 0.542f; confirmH = VH * 0.073f;
        confirmX = (VW - confirmW) / 2f;
        confirmY = VH * 0.025f;

        readyW = VW * 0.542f; readyH = VH * 0.078f;
        readyX = (VW - readyW) / 2f;
        readyY = VH * 0.25f;
    }

    @Override
    public void render(float delta) {
        stateTime += delta;

        Gdx.gl.glClearColor(0.05f, 0.04f, 0.12f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        viewport.apply();
        shapeRenderer.setProjectionMatrix(camera.combined);
        spriteBatch.setProjectionMatrix(camera.combined);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        float stripeH  = VH * 0.023f;
        float stripeGap = VH * 0.050f;
        float scroll = (stateTime * VH * 0.030f) % stripeGap;
        for (int i = -2; i < VH / stripeGap + 2; i++) {
            shapeRenderer.setColor(new Color(0.11f, 0.09f, 0.20f, 0.40f));
            shapeRenderer.rect(0, i * stripeGap + scroll, VW, stripeH);
        }
        shapeRenderer.end();

        if (phase == SelectionPhase.HANDOFF) {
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
        shapeRenderer.circle(VW / 2f, VH * 0.62f, VW * 0.5f);
        // Avatar circle
        shapeRenderer.setColor(new Color(pc.r * 0.3f, pc.g * 0.3f, pc.b * 0.3f, 0.9f));
        shapeRenderer.circle(VW / 2f, VH * 0.62f, 70f);
        shapeRenderer.setColor(pc);
        shapeRenderer.circle(VW / 2f, VH * 0.62f, 55f);
        shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.25f));
        shapeRenderer.circle(VW / 2f - 18f, VH * 0.62f + 18f, 22f);
        // Initial letter circle bg
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.4f));
        shapeRenderer.circle(VW / 2f, VH * 0.62f, 26f);
        // Ready button glow
        float rPulse = 0.25f + 0.15f * MathUtils.sin(stateTime * 3f);
        shapeRenderer.setColor(new Color(1f, 0.82f, 0.12f, rPulse));
        UiSkin.drawRR(shapeRenderer, readyX - 8, readyY - 8, readyW + 16, readyH + 16, 16f);
        shapeRenderer.end();

        UiSkin.drawButtonSR(shapeRenderer, "yellow", readyX, readyY, readyW, readyH);

        spriteBatch.begin();
        handoffFont.setColor(new Color(1f, 0.88f, 0.28f, 1f));
        String pLabel = p.getDisplayName() + " (" + colorName(p.getColor()) + ")";
        glyphLayout.setText(handoffFont, pLabel);
        handoffFont.draw(spriteBatch, pLabel, (VW - glyphLayout.width) / 2f, VH * 0.82f);
        handoffSubFont.setColor(new Color(0.75f, 0.72f, 0.88f, 1f));
        String passMsg = "Pass the device to " + p.getDisplayName() + ".";
        glyphLayout.setText(handoffSubFont, passMsg);
        handoffSubFont.draw(spriteBatch, passMsg, (VW - glyphLayout.width) / 2f, VH * 0.74f);
        String secretMsg = "Don't show the screen to others!";
        glyphLayout.setText(handoffSubFont, secretMsg);
        handoffSubFont.draw(spriteBatch, secretMsg, (VW - glyphLayout.width) / 2f, VH * 0.70f);
        // Initial
        handoffFont.setColor(new Color(1f, 1f, 1f, 0.9f));
        String init = p.getDisplayName().substring(0, 1).toUpperCase();
        glyphLayout.setText(handoffFont, init);
        handoffFont.draw(spriteBatch, init, (VW - glyphLayout.width) / 2f, VH * 0.62f + glyphLayout.height / 2f);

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
        shapeRenderer.rect(0, VH - 76f, VW, 76f);
        shapeRenderer.end();

        // Power cards
        for (int i = 0; i < shuffledPowers.size(); i++) {
            renderCard(i, shuffledPowers.get(i));
        }

        // Bottom tray (selected count)
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(new Color(0.08f, 0.06f, 0.16f, 0.95f));
        shapeRenderer.rect(0, 0, VW, 88f);
        shapeRenderer.end();

        // Confirm button
        boolean canConfirm = selected.size() == 2;
        UiSkin.drawButtonSR(shapeRenderer, canConfirm ? "yellow" : "grey", confirmX, confirmY, confirmW, confirmH);

        spriteBatch.begin();
        // Title
        titleFont.setColor(pc);
        titleFont.draw(spriteBatch, p.getDisplayName() + " - Pick 2 Powers", 18f, VH - 26f);
        cardDescFont.setColor(new Color(0.65f, 0.62f, 0.78f, 1f));
        cardDescFont.draw(spriteBatch, "Tap a card to select/deselect. Selected: " + selected.size() + "/2",
                18f, VH - 50f);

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
        Vector3 t = ScreenScale.unproject(viewport, screenX, screenY);

        if (phase == SelectionPhase.HANDOFF) {
            if (t.x >= readyX && t.x <= readyX + readyW &&
                t.y >= readyY && t.y <= readyY + readyH) {
                com.hiddenpower.ludo.audio.AudioManager.getInstance().playButtonClick();
                selected.clear();
                phase = SelectionPhase.SELECTING;
                return true;
            }
            return false;
        }

        // Confirm
        if (selected.size() == 2 &&
            t.x >= confirmX && t.x <= confirmX + confirmW &&
            t.y >= confirmY && t.y <= confirmY + confirmH) {
            com.hiddenpower.ludo.audio.AudioManager.getInstance().playButtonClick();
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
            if (t.x >= x && t.x <= x + cardW && t.y >= y && t.y <= y + cardH) {
                com.hiddenpower.ludo.audio.AudioManager.getInstance().playButtonHover();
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

        advancePlayer();
    }

    private void advancePlayer() {
        currentPlayerIndex++;
        checkAdvanceIfAi();
    }

    private void checkAdvanceIfAi() {
        while (currentPlayerIndex < players.size() && players.get(currentPlayerIndex).isAi()) {
            Player bot = players.get(currentPlayerIndex);
            List<PowerDefinition> pool = new ArrayList<>(allPowers);
            Collections.shuffle(pool);
            bot.setPowers(new PowerInstance[]{
                new PowerInstance(pool.get(0)),
                new PowerInstance(pool.get(1))
            });
            currentPlayerIndex++;
        }
        if (currentPlayerIndex >= players.size()) {
            phase = SelectionPhase.COMPLETE;
            if (listener != null) listener.onAllPlayersSelected(players);
        } else {
            selected.clear();
            selectionLogic = new PowerSelectionLogic(allPowers);
            phase = SelectionPhase.HANDOFF;
        }
    }

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }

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