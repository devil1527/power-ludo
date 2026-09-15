package com.hiddenpower.ludo.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.hiddenpower.ludo.model.PlayerColor;

/**
 * Renders a polished dice at bottom-center, positioned just below the board's
 * bottom edge so it never overlaps board path cells.
 * <p>
 * Features:
 * - 70×70 sized for easy mobile tapping
 * - Rounded corners with shadow
 * - Dark premium body with white dots
 * - During roll: shakes with random offset
 * - After roll: settled in place with clear result
 */
public class DiceRenderer {

    private static final float DICE_SIZE = 70f;
    private static final float DOT_RADIUS = 5.5f;
    private static final float ROLL_DURATION = 0.7f;
    private static final float CORNER_RADIUS = 9f;

    // Current rendered position
    private float diceX;
    private float diceY;

    // Board bottom edge Y — dice sits just below this
    private float boardBottomY = 0f;

    // Screen size
    private int screenWidth  = 800;
    private int screenHeight = 800;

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
        this.diceX = 400f - DICE_SIZE / 2f;
        this.diceY = 16f;
    }

    /**
     * Sets the board rectangle. Dice is horizontally centered and positioned
     * just below the board's bottom edge so it never overlaps path cells.
     */
    public void setBoardRect(float boardX, float boardY, float boardSize) {
        this.boardBottomY = boardY; // bottom edge of board in screen coords
        updateDicePosition();
    }

    /** Updates screen size and repositions dice to bottom center below board. */
    public void setScreenSize(int w, int h) {
        this.screenWidth  = w;
        this.screenHeight = h;
        updateDicePosition();
    }

    /**
     * Changes the dice active player colour for glow ring.
     */
    public void setActivePlayer(PlayerColor activeColor) {
        this.activeColor = activeColor;
        // Position does not change per player — always bottom-center below board
    }

    /**
     * Positions the dice at the fixed bottom HUD row (y=34) where the PowerHud
     * buttons also sit, horizontally centered. This row is always fully visible
     * and never overlaps board path cells.
     */
    private void updateDicePosition() {
        diceX = screenWidth / 2f - DICE_SIZE / 2f;
        diceY = 34f; // matches PowerHud layout y-baseline so dice + buttons sit flush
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
        float hitPadding = 12f;
        return new float[]{
            diceX - hitPadding,
            diceY - hitPadding,
            DICE_SIZE + 2 * hitPadding,
            DICE_SIZE + 2 * hitPadding
        };
    }

    /**
     * Renders the premium dark dice with player colour glow.
     */
    public void render(ShapeRenderer shapeRenderer) {
        float renderX = diceX + shakeOffsetX;
        float renderY = diceY + shakeOffsetY;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Player colour glow ring
        Color ac = BoardRenderer.getPlayerColor(activeColor);
        float glowAlpha = rolling ? 0.60f : 0.30f;
        shapeRenderer.setColor(new Color(ac.r, ac.g, ac.b, glowAlpha));
        drawRoundedRect(shapeRenderer, renderX - 7, renderY - 7, DICE_SIZE + 14, DICE_SIZE + 14, CORNER_RADIUS + 4);

        // Shadow
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.5f));
        drawRoundedRect(shapeRenderer, renderX + 3, renderY - 3, DICE_SIZE, DICE_SIZE, CORNER_RADIUS);

        // Dice body (dark premium casino style)
        shapeRenderer.setColor(new Color(0.10f, 0.08f, 0.18f, 1f));
        drawRoundedRect(shapeRenderer, renderX, renderY, DICE_SIZE, DICE_SIZE, CORNER_RADIUS);

        // Subtle top sheen
        shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.06f));
        drawRoundedRect(shapeRenderer, renderX + CORNER_RADIUS, renderY + DICE_SIZE * 0.55f,
                DICE_SIZE - 2 * CORNER_RADIUS, DICE_SIZE * 0.32f, 4f);

        // Draw dots (white on dark)
        shapeRenderer.setColor(new Color(0.96f, 0.96f, 0.96f, 1f));
        drawDots(shapeRenderer, displayedValue, renderX, renderY);

        shapeRenderer.end();

        // Border line in player colour
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(new Color(ac.r, ac.g, ac.b, 0.7f));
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
