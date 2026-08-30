package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.power.PowerDefinition;
import com.hiddenpower.ludo.power.PowerInstance;
import com.hiddenpower.ludo.power.PowerSelectionLogic;
import com.hiddenpower.ludo.render.BoardRenderer;
import com.hiddenpower.ludo.render.Fonts;

import java.util.List;

/**
 * Power selection screen with pass-and-play flow and full rendering.
 * <p>
 * Flow per player: HANDOFF (private, tap to reveal) then SELECTING (pick 2 powers
 * from different categories) then confirm. After all players confirm, notifies
 * the listener to begin gameplay.
 * <p>Requirements: 2.1-2.9, 14.1-14.4</p>
 */
public class PowerSelectionScreen extends InputAdapter implements Screen {

    public enum SelectionPhase { HANDOFF, SELECTING, COMPLETE }

    private final List<PowerDefinition> availablePowers;
    private final List<Player> players;
    private int currentPlayerIndex;
    private SelectionPhase phase;
    private PowerSelectionLogic selectionLogic;
    private boolean allPlayersConfirmed;

    public interface SelectionCompleteListener {
        void onAllPlayersSelected(List<Player> players);
    }

    private SelectionCompleteListener listener;

    // Rendering
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont;
    private BitmapFont font;
    private BitmapFont smallFont;
    private int screenWidth = 800;
    private int screenHeight = 800;

    // Layout: power card rects, aligned with availablePowers order
    private float[][] cardRects;
    private float confirmX, confirmY, confirmW, confirmH;
    private float readyX, readyY, readyW, readyH;

    public PowerSelectionScreen(List<PowerDefinition> availablePowers, List<Player> players) {
        if (availablePowers == null || availablePowers.isEmpty()) {
            throw new IllegalArgumentException("availablePowers must not be null or empty");
        }
        if (players == null || players.isEmpty()) {
            throw new IllegalArgumentException("players must not be null or empty");
        }
        this.availablePowers = availablePowers;
        this.players = players;
        this.currentPlayerIndex = 0;
        this.phase = SelectionPhase.HANDOFF;
        this.selectionLogic = new PowerSelectionLogic(availablePowers);
        this.allPlayersConfirmed = false;
    }

    public void setSelectionCompleteListener(SelectionCompleteListener listener) {
        this.listener = listener;
    }

    public void confirmReady() {
        if (phase == SelectionPhase.HANDOFF) {
            phase = SelectionPhase.SELECTING;
            selectionLogic = new PowerSelectionLogic(availablePowers);
        }
    }

    public boolean confirmSelection() {
        if (phase != SelectionPhase.SELECTING) {
            return false;
        }
        if (!selectionLogic.isConfirmable()) {
            return false;
        }
        PowerInstance[] powers = selectionLogic.confirm();
        players.get(currentPlayerIndex).setPowers(powers);
        currentPlayerIndex++;
        if (currentPlayerIndex >= players.size()) {
            allPlayersConfirmed = true;
            phase = SelectionPhase.COMPLETE;
            if (listener != null) {
                listener.onAllPlayersSelected(players);
            }
        } else {
            phase = SelectionPhase.HANDOFF;
            selectionLogic = new PowerSelectionLogic(availablePowers);
        }
        return true;
    }

    public SelectionPhase getPhase() { return phase; }
    public int getCurrentPlayerIndex() { return currentPlayerIndex; }
    public Player getCurrentPlayer() {
        if (currentPlayerIndex < players.size()) return players.get(currentPlayerIndex);
        return null;
    }
    public boolean isAllPlayersConfirmed() { return allPlayersConfirmed; }
    public PowerSelectionLogic getSelectionLogic() { return selectionLogic; }
    public List<Player> getPlayers() { return players; }

    private String animalName(PlayerColor color) {
        switch (color) {
            case RED: return "Lion";
            case BLUE: return "Elephant";
            case GREEN: return "Eagle";
            case YELLOW: return "Horse";
            default: return "";
        }
    }

    private boolean isSelected(PowerDefinition p) {
        return p == selectionLogic.getFirstSelection() || p == selectionLogic.getSecondSelection();
    }

    private boolean isDisabled(PowerDefinition p) {
        return selectionLogic.getDisabledPowers().contains(p);
    }

    // ====== Screen ======

    @Override
    public void show() {
        shapeRenderer = new ShapeRenderer();
        spriteBatch = new SpriteBatch();
        titleFont = Fonts.generate(38, new Color(0.95f, 0.92f, 0.85f, 1f), true);
        font = Fonts.generate(22, new Color(0.95f, 0.92f, 0.85f, 1f), false);
        smallFont = Fonts.generate(16, new Color(0.80f, 0.75f, 0.66f, 1f), false);
        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();
        layout();
        Gdx.input.setInputProcessor(this);
    }

    private void layout() {
        int n = availablePowers.size();
        int cols = 2;
        int rows = (n + cols - 1) / cols;
        float marginX = screenWidth * 0.08f;
        float gridW = screenWidth - 2 * marginX;
        float cardW = (gridW - (cols - 1) * 16f) / cols;
        float cardH = 66f;
        float topY = screenHeight * 0.78f;
        cardRects = new float[n][4];
        for (int i = 0; i < n; i++) {
            int r = i / cols;
            int c = i % cols;
            float x = marginX + c * (cardW + 16f);
            float y = topY - r * (cardH + 12f);
            cardRects[i][0] = x;
            cardRects[i][1] = y;
            cardRects[i][2] = cardW;
            cardRects[i][3] = cardH;
        }
        confirmW = Math.min(280f, screenWidth * 0.5f);
        confirmH = 60f;
        confirmX = (screenWidth - confirmW) / 2f;
        confirmY = screenHeight * 0.05f;

        readyW = Math.min(300f, screenWidth * 0.55f);
        readyH = 66f;
        readyX = (screenWidth - readyW) / 2f;
        readyY = screenHeight * 0.32f;
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.18f, 0.11f, 0.05f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        if (phase == SelectionPhase.HANDOFF) {
            renderHandoff();
        } else if (phase == SelectionPhase.SELECTING) {
            renderSelecting();
        }
    }

    private void renderHandoff() {
        Player p = getCurrentPlayer();
        if (p == null) return;
        Color pc = BoardRenderer.getPlayerColor(p.getColor());

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(new Color(pc.r, pc.g, pc.b, 0.20f));
        shapeRenderer.rect(0, 0, screenWidth, screenHeight);
        shapeRenderer.setColor(pc);
        shapeRenderer.circle(screenWidth / 2f, screenHeight * 0.60f, 46);
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.35f));
        shapeRenderer.rect(readyX + 4, readyY - 4, readyW, readyH);
        shapeRenderer.setColor(new Color(0.85f, 0.70f, 0.25f, 1f));
        shapeRenderer.rect(readyX, readyY, readyW, readyH);
        shapeRenderer.end();

        spriteBatch.begin();
        titleFont.setColor(new Color(0.95f, 0.92f, 0.85f, 1f));
        titleFont.draw(spriteBatch, animalName(p.getColor()) + " (" + p.getColor().name() + ")",
                screenWidth / 2f - 130, screenHeight * 0.74f);
        font.setColor(new Color(0.85f, 0.80f, 0.72f, 1f));
        font.draw(spriteBatch, "Pass the device to this player.", screenWidth / 2f - 145, screenHeight * 0.48f);
        font.draw(spriteBatch, "Others: look away - powers are secret!", screenWidth / 2f - 185, screenHeight * 0.44f);
        font.setColor(new Color(0.15f, 0.10f, 0.03f, 1f));
        font.draw(spriteBatch, "I'M READY", readyX + readyW / 2f - 62, readyY + readyH / 2f + 8);
        spriteBatch.end();
    }

    private void renderSelecting() {
        Player p = getCurrentPlayer();
        boolean confirmable = selectionLogic.isConfirmable();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < availablePowers.size(); i++) {
            PowerDefinition power = availablePowers.get(i);
            float x = cardRects[i][0], y = cardRects[i][1], w = cardRects[i][2], h = cardRects[i][3];
            boolean sel = isSelected(power);
            boolean dis = isDisabled(power);
            shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.25f));
            shapeRenderer.rect(x + 3, y - 3, w, h);
            if (sel) {
                shapeRenderer.setColor(new Color(0.85f, 0.70f, 0.25f, 1f));
                shapeRenderer.rect(x - 3, y - 3, w + 6, h + 6);
            }
            if (dis) {
                shapeRenderer.setColor(new Color(0.20f, 0.16f, 0.12f, 0.9f));
            } else if (sel) {
                shapeRenderer.setColor(new Color(0.45f, 0.32f, 0.14f, 1f));
            } else {
                shapeRenderer.setColor(new Color(0.34f, 0.24f, 0.11f, 1f));
            }
            shapeRenderer.rect(x, y, w, h);
            shapeRenderer.setColor(categoryColor(power));
            shapeRenderer.rect(x, y, 6, h);
        }
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.3f));
        shapeRenderer.rect(confirmX + 4, confirmY - 4, confirmW, confirmH);
        shapeRenderer.setColor(confirmable ? new Color(0.85f, 0.70f, 0.25f, 1f) : new Color(0.40f, 0.35f, 0.28f, 1f));
        shapeRenderer.rect(confirmX, confirmY, confirmW, confirmH);
        shapeRenderer.end();

        spriteBatch.begin();
        titleFont.setColor(p != null ? BoardRenderer.getPlayerColor(p.getColor()) : Color.WHITE);
        String who = p != null ? animalName(p.getColor()) : "";
        titleFont.draw(spriteBatch, who + " - pick 2 powers", screenWidth / 2f - 155, screenHeight * 0.90f);
        smallFont.setColor(new Color(0.80f, 0.75f, 0.66f, 1f));
        smallFont.draw(spriteBatch, "Must be from two different categories", screenWidth / 2f - 130, screenHeight * 0.845f);

        for (int i = 0; i < availablePowers.size(); i++) {
            PowerDefinition power = availablePowers.get(i);
            float x = cardRects[i][0], y = cardRects[i][1], w = cardRects[i][2], h = cardRects[i][3];
            boolean dis = isDisabled(power);
            font.setColor(dis ? new Color(0.5f, 0.46f, 0.4f, 1f) : new Color(0.95f, 0.92f, 0.85f, 1f));
            font.draw(spriteBatch, power.getName(), x + 16, y + h - 16);
            smallFont.setColor(dis ? new Color(0.45f, 0.42f, 0.38f, 1f) : categoryColor(power));
            smallFont.draw(spriteBatch, power.getCategory().name(), x + 16, y + 20);
        }
        font.setColor(new Color(0.15f, 0.10f, 0.03f, 1f));
        font.draw(spriteBatch, confirmable ? "CONFIRM" : "PICK 2", confirmX + confirmW / 2f - 44, confirmY + confirmH / 2f + 8);
        spriteBatch.end();
    }

    private Color categoryColor(PowerDefinition p) {
        switch (p.getCategory()) {
            case ATTACK: return new Color(0.85f, 0.30f, 0.25f, 1f);
            case DEFENSE: return new Color(0.30f, 0.55f, 0.85f, 1f);
            case MOVEMENT: return new Color(0.35f, 0.75f, 0.40f, 1f);
            case CONTROL: return new Color(0.70f, 0.45f, 0.80f, 1f);
            case UTILITY: return new Color(0.85f, 0.70f, 0.30f, 1f);
            default: return Color.WHITE;
        }
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        float worldY = screenHeight - screenY;
        if (phase == SelectionPhase.HANDOFF) {
            if (screenX >= readyX && screenX <= readyX + readyW && worldY >= readyY && worldY <= readyY + readyH) {
                confirmReady();
            }
            return true;
        }
        if (phase == SelectionPhase.SELECTING) {
            for (int i = 0; i < availablePowers.size(); i++) {
                float x = cardRects[i][0], y = cardRects[i][1], w = cardRects[i][2], h = cardRects[i][3];
                if (screenX >= x && screenX <= x + w && worldY >= y && worldY <= y + h) {
                    handleCardTap(availablePowers.get(i));
                    return true;
                }
            }
            if (screenX >= confirmX && screenX <= confirmX + confirmW && worldY >= confirmY && worldY <= confirmY + confirmH) {
                confirmSelection();
                return true;
            }
        }
        return false;
    }

    private void handleCardTap(PowerDefinition power) {
        if (isDisabled(power)) return;
        // Toggle off if already selected
        if (power == selectionLogic.getFirstSelection()) {
            selectionLogic.deselectFirst();
            return;
        }
        if (power == selectionLogic.getSecondSelection()) {
            selectionLogic.deselectSecond();
            return;
        }
        // Select: first slot then second slot
        if (selectionLogic.getFirstSelection() == null) {
            selectionLogic.selectFirst(power);
        } else if (selectionLogic.getSecondSelection() == null) {
            selectionLogic.selectSecond(power);
        }
    }

    @Override
    public void resize(int width, int height) {
        this.screenWidth = width;
        this.screenHeight = height;
        layout();
    }

    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { }

    @Override
    public void dispose() {
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (spriteBatch != null) spriteBatch.dispose();
        if (titleFont != null) titleFont.dispose();
        if (font != null) font.dispose();
        if (smallFont != null) smallFont.dispose();
    }
}
