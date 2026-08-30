package com.hiddenpower.ludo.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.hiddenpower.ludo.model.PlayerColor;

/**
 * Renders a polished dice with contextual positioning near the active player's corner.
 * <p>
 * Features:
 * - Large (80x80) for easy mobile tapping
 * - Rounded corners with shadow
 * - White face with dark dots
 * - During roll: shakes/rotates with random offset
 * - After roll: settled in place with clear result
 * - Position changes to the active player's corner area
 */
public class DiceRenderer {

    private static final float DICE_SIZE = 55f;
    private static final float DOT_RADIUS = 5f;
    private static final float ROLL_DURATION = 0.7f;
    private static final float CORNER_RADIUS = 8f;

    // Position for each player corner (set by setActivePlayer or defaults)
    private float diceX;
    private float diceY;

    // Board rect reference for calculating corner positions
    private float boardX;
    private float boardY;
    private float boardSize;

    private int displayedValue = 1;
    private int finalValue = 0;
    private boolean rolling = false;
    private float rollTimer = 0f;
    private float changeInterval = 0.05f;
    private float timeSinceChange = 0f;
    private boolean showResult = false;

    // Shake offsets during roll
    private float shakeOffsetX = 0f;
    private float shakeOffsetY = 0f;

    private PlayerColor activeColor = PlayerColor.RED;

    public DiceRenderer() {
        // Default position (will be updated when board rect is set)
        this.diceX = 50f;
        this.diceY = 50f;
    }

    /**
     * Sets the board rectangle for calculating corner positions.
     */
    public void setBoardRect(float boardX, float boardY, float boardSize) {
        this.boardX = boardX;
        this.boardY = boardY;
        this.boardSize = boardSize;
        updateDicePosition();
    }

    /**
     * Changes the dice position to the active player's corner.
     */
    public void setActivePlayer(PlayerColor activeColor) {
        this.activeColor = activeColor;
        updateDicePosition();
    }

    private void updateDicePosition() {
        switch (activeColor) {
            case RED:
                // Bottom-left: outside board, in the wood margin
                diceX = boardX - 65f;
                diceY = boardY - 10f;
                break;
            case YELLOW:
                // Bottom-right: outside board, in the wood margin
                diceX = boardX + boardSize + 10f;
                diceY = boardY - 10f;
                break;
            case GREEN:
                // Top-right: outside board, in the wood margin
                diceX = boardX + boardSize + 10f;
                diceY = boardY + boardSize - DICE_SIZE;
                break;
            case BLUE:
                // Top-left: outside board, in the wood margin
                diceX = boardX - 65f;
                diceY = boardY + boardSize - DICE_SIZE;
                break;
        }
    }

    /**
     * Starts the roll animation.
     */
    public void startRoll(int result) {
        this.finalValue = result;
        this.rolling = true;
        this.rollTimer = 0f;
        this.timeSinceChange = 0f;
        this.showResult = false;
        this.displayedValue = MathUtils.random(1, 6);
    }

    /**
     * Updates the dice animation state.
     *
     * @param deltaTime time since last frame in seconds
     * @return true if the roll animation just completed this frame
     */
    public boolean update(float deltaTime) {
        if (!rolling) return false;

        rollTimer += deltaTime;
        timeSinceChange += deltaTime;

        // Shake effect
        shakeOffsetX = MathUtils.random(-3f, 3f);
        shakeOffsetY = MathUtils.random(-3f, 3f);

        // Slow down changes as animation progresses
        float progress = rollTimer / ROLL_DURATION;
        changeInterval = 0.05f + progress * 0.15f;

        if (timeSinceChange >= changeInterval) {
            timeSinceChange = 0f;
            displayedValue = MathUtils.random(1, 6);
        }

        if (rollTimer >= ROLL_DURATION) {
            rolling = false;
            displayedValue = finalValue;
            showResult = true;
            shakeOffsetX = 0;
            shakeOffsetY = 0;
            return true;
        }

        return false;
    }

    /**
     * Returns true if the roll animation is currently playing.
     */
    public boolean isRolling() {
        return rolling;
    }

    /**
     * Returns true if a result is being displayed.
     */
    public boolean isShowingResult() {
        return showResult;
    }

    /**
     * Returns the final dice value after roll completes.
     */
    public int getFinalValue() {
        return finalValue;
    }

    /**
     * Resets the dice display state.
     */
    public void reset() {
        displayedValue = 1;
        finalValue = 0;
        rolling = false;
        showResult = false;
        shakeOffsetX = 0;
        shakeOffsetY = 0;
    }

    /**
     * Returns the bounding box for hit-testing [x, y, width, height].
     * Uses a generous hit area (larger than visual) for mobile friendliness.
     */
    public float[] getBounds() {
        float hitPadding = 10f;
        return new float[]{
            diceX - hitPadding,
            diceY - hitPadding,
            DICE_SIZE + 2 * hitPadding,
            DICE_SIZE + 2 * hitPadding
        };
    }

    /**
     * Renders the polished dice.
     */
    public void render(ShapeRenderer shapeRenderer) {
        float renderX = diceX + shakeOffsetX;
        float renderY = diceY + shakeOffsetY;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Shadow underneath
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.3f));
        drawRoundedRect(shapeRenderer, renderX + 4, renderY - 4, DICE_SIZE, DICE_SIZE, CORNER_RADIUS);

        // Glow border for rolling state
        if (rolling) {
            shapeRenderer.setColor(new Color(1f, 0.85f, 0.2f, 0.7f));
            drawRoundedRect(shapeRenderer, renderX - 4, renderY - 4, DICE_SIZE + 8, DICE_SIZE + 8, CORNER_RADIUS + 2);
        }

        // Dice body (white with slight gradient effect)
        shapeRenderer.setColor(new Color(0.98f, 0.98f, 0.96f, 1f));
        drawRoundedRect(shapeRenderer, renderX, renderY, DICE_SIZE, DICE_SIZE, CORNER_RADIUS);

        // Top highlight (lighter area on upper half for 3D look)
        shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.4f));
        shapeRenderer.rect(renderX + CORNER_RADIUS, renderY + DICE_SIZE * 0.5f,
                DICE_SIZE - 2 * CORNER_RADIUS, DICE_SIZE * 0.35f);

        // Draw dots
        shapeRenderer.setColor(new Color(0.15f, 0.15f, 0.15f, 1f));
        drawDots(shapeRenderer, displayedValue, renderX, renderY);

        shapeRenderer.end();

        // Border line
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(new Color(0.4f, 0.35f, 0.3f, 0.6f));
        shapeRenderer.rect(renderX + 2, renderY + 2, DICE_SIZE - 4, DICE_SIZE - 4);
        shapeRenderer.end();
    }

    private void drawDots(ShapeRenderer shapeRenderer, int value, float x, float y) {
        float cx = x + DICE_SIZE / 2f;
        float cy = y + DICE_SIZE / 2f;
        float offset = DICE_SIZE * 0.26f;

        switch (value) {
            case 1:
                shapeRenderer.circle(cx, cy, DOT_RADIUS);
                break;
            case 2:
                shapeRenderer.circle(cx - offset, cy + offset, DOT_RADIUS);
                shapeRenderer.circle(cx + offset, cy - offset, DOT_RADIUS);
                break;
            case 3:
                shapeRenderer.circle(cx - offset, cy + offset, DOT_RADIUS);
                shapeRenderer.circle(cx, cy, DOT_RADIUS);
                shapeRenderer.circle(cx + offset, cy - offset, DOT_RADIUS);
                break;
            case 4:
                shapeRenderer.circle(cx - offset, cy + offset, DOT_RADIUS);
                shapeRenderer.circle(cx + offset, cy + offset, DOT_RADIUS);
                shapeRenderer.circle(cx - offset, cy - offset, DOT_RADIUS);
                shapeRenderer.circle(cx + offset, cy - offset, DOT_RADIUS);
                break;
            case 5:
                shapeRenderer.circle(cx - offset, cy + offset, DOT_RADIUS);
                shapeRenderer.circle(cx + offset, cy + offset, DOT_RADIUS);
                shapeRenderer.circle(cx, cy, DOT_RADIUS);
                shapeRenderer.circle(cx - offset, cy - offset, DOT_RADIUS);
                shapeRenderer.circle(cx + offset, cy - offset, DOT_RADIUS);
                break;
            case 6:
                shapeRenderer.circle(cx - offset, cy + offset, DOT_RADIUS);
                shapeRenderer.circle(cx + offset, cy + offset, DOT_RADIUS);
                shapeRenderer.circle(cx - offset, cy, DOT_RADIUS);
                shapeRenderer.circle(cx + offset, cy, DOT_RADIUS);
                shapeRenderer.circle(cx - offset, cy - offset, DOT_RADIUS);
                shapeRenderer.circle(cx + offset, cy - offset, DOT_RADIUS);
                break;
            default:
                break;
        }
    }

    /**
     * Draws an approximated rounded rectangle.
     */
    private void drawRoundedRect(ShapeRenderer sr, float x, float y, float w, float h, float r) {
        sr.rect(x + r, y, w - 2 * r, h);
        sr.rect(x, y + r, w, h - 2 * r);
        sr.circle(x + r, y + r, r);
        sr.circle(x + w - r, y + r, r);
        sr.circle(x + r, y + h - r, r);
        sr.circle(x + w - r, y + h - r, r);
    }
}
