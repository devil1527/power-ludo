package com.hiddenpower.ludo.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;

import java.util.List;

/**
 * Renders player pieces as clean, polished circles on the board.
 * <p>
 * Each piece is a colored circle with:
 * - A dark outline ring
 * - A glossy highlight
 * - A white inner dot for visibility
 * Movable pieces pulse/glow with a bright halo.
 */
public class PieceRenderer {

    private static final float PIECE_RADIUS = 20f;
    private static final float HIGHLIGHT_RADIUS = 24f;
    private static final float STACKING_OFFSET = 14f;
    private static final float ANIMATION_SPEED_PER_CELL_MS = 150f;

    private final BoardRenderer boardRenderer;

    // Animation state
    private boolean animating;
    private PlayerColor animatingColor;
    private int animatingPieceId;
    private Vector2 animStart;
    private Vector2 animEnd;
    private float animProgress;
    private float animDuration;

    // Pulse animation timer
    private float pulseTimer = 0f;

    public PieceRenderer(BoardRenderer boardRenderer) {
        this.boardRenderer = boardRenderer;
        this.animating = false;
    }

    /**
     * Starts a movement animation for a piece.
     */
    public void startAnimation(PlayerColor color, int pieceId, Vector2 from, Vector2 to, int cellCount) {
        this.animating = true;
        this.animatingColor = color;
        this.animatingPieceId = pieceId;
        this.animStart = new Vector2(from);
        this.animEnd = new Vector2(to);
        this.animProgress = 0f;
        this.animDuration = Math.max(0.1f, cellCount * ANIMATION_SPEED_PER_CELL_MS / 1000f);
    }

    /**
     * Updates animation state.
     *
     * @param deltaTime time since last frame in seconds
     * @return true if animation is still in progress
     */
    public boolean update(float deltaTime) {
        pulseTimer += deltaTime;

        if (!animating) return false;

        animProgress += deltaTime / animDuration;
        if (animProgress >= 1f) {
            animProgress = 1f;
            animating = false;
        }
        return animating;
    }

    /**
     * Returns true if a movement animation is currently active.
     */
    public boolean isAnimating() {
        return animating;
    }

    /**
     * Renders all pieces on the board.
     */
    public void render(ShapeRenderer shapeRenderer, GameState state, List<Piece> movablePieces) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        for (Player player : state.getPlayers()) {
            PlayerColor color = player.getColor();

            for (Piece piece : player.getPieces()) {
                if (animating && color == animatingColor && piece.getId() == animatingPieceId) {
                    continue;
                }

                Vector2 pos = getPieceScreenPosition(piece, state);
                if (pos == null) continue;

                boolean isMovable = movablePieces != null && movablePieces.contains(piece);
                drawPiece(shapeRenderer, pos, color, isMovable);
            }
        }

        // Draw animating piece
        if (animating) {
            Vector2 currentPos = new Vector2();
            currentPos.x = animStart.x + (animEnd.x - animStart.x) * animProgress;
            currentPos.y = animStart.y + (animEnd.y - animStart.y) * animProgress;
            drawPiece(shapeRenderer, currentPos, animatingColor, false);
        }

        shapeRenderer.end();
    }

    /**
     * Gets the screen position of a piece based on its location.
     */
    public Vector2 getPieceScreenPosition(Piece piece, GameState state) {
        PieceLocation location = piece.getLocation();
        PlayerColor color = piece.getOwner();
        int cellSize = boardRenderer.getCellSize();
        Vector2 basePos;

        switch (location.getType()) {
            case STARTING_AREA:
                basePos = boardRenderer.getStartingAreaPosition(color, piece.getId());
                return new Vector2(basePos.x + cellSize / 2f, basePos.y + cellSize / 2f);

            case SHARED_PATH:
                basePos = boardRenderer.getSharedPathPosition(location.getCellIndex());
                Vector2 pos = new Vector2(basePos.x + cellSize / 2f, basePos.y + cellSize / 2f);
                pos = applyStackingOffset(pos, piece, state);
                return pos;

            case HOME_LANE:
                basePos = boardRenderer.getHomeLanePosition(color, location.getCellIndex());
                return new Vector2(basePos.x + cellSize / 2f, basePos.y + cellSize / 2f);

            case FINAL_HOME:
                basePos = boardRenderer.getHomeLanePosition(color, 5);
                float offsetX = (piece.getId() % 2) * 20 - 10;
                float offsetY = (piece.getId() / 2) * 20 - 10;
                return new Vector2(basePos.x + cellSize / 2f + offsetX, basePos.y + cellSize / 2f + offsetY);

            default:
                return null;
        }
    }

    private Vector2 applyStackingOffset(Vector2 pos, Piece piece, GameState state) {
        PieceLocation location = piece.getLocation();
        int stackIndex = 0;
        int totalAtCell = 0;

        for (Player player : state.getPlayers()) {
            for (Piece p : player.getPieces()) {
                if (p.getLocation().equals(location)) {
                    if (p == piece) {
                        stackIndex = totalAtCell;
                    }
                    totalAtCell++;
                }
            }
        }

        if (totalAtCell <= 1) return pos;

        float angle = (float) (stackIndex * 2 * Math.PI / totalAtCell);
        float offsetX = STACKING_OFFSET * (float) Math.cos(angle);
        float offsetY = STACKING_OFFSET * (float) Math.sin(angle);
        return new Vector2(pos.x + offsetX, pos.y + offsetY);
    }

    private void drawPiece(ShapeRenderer shapeRenderer, Vector2 pos, PlayerColor color, boolean highlighted) {
        float radius = highlighted ? HIGHLIGHT_RADIUS : PIECE_RADIUS;

        if (highlighted) {
            // Pulsing glow halo
            float pulse = 0.5f + 0.5f * MathUtils.sin(pulseTimer * 4f);
            float glowRadius = radius + 4f + pulse * 3f;

            Color glowColor = new Color(1f, 1f, 0.7f, 0.3f + pulse * 0.2f);
            shapeRenderer.setColor(glowColor);
            shapeRenderer.circle(pos.x, pos.y, glowRadius);

            // Bright ring
            shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.6f));
            shapeRenderer.circle(pos.x, pos.y, radius + 2f);
        }

        // Shadow underneath
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.3f));
        shapeRenderer.circle(pos.x + 2f, pos.y - 2f, radius);

        // Dark outline ring (slightly larger than piece body)
        Color mainColor = BoardRenderer.getPlayerColor(color);
        Color outlineColor = new Color(mainColor.r * 0.4f, mainColor.g * 0.4f, mainColor.b * 0.4f, 1f);
        shapeRenderer.setColor(outlineColor);
        shapeRenderer.circle(pos.x, pos.y, radius);

        // Piece body (main rich color — slightly inset from outline)
        shapeRenderer.setColor(mainColor);
        shapeRenderer.circle(pos.x, pos.y, radius - 2.5f);

        // Glossy highlight on upper-left area
        shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.30f));
        shapeRenderer.circle(pos.x - radius * 0.25f, pos.y + radius * 0.25f, radius * 0.45f);

        // Smaller bright spot for glossy look
        shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.50f));
        shapeRenderer.circle(pos.x - radius * 0.3f, pos.y + radius * 0.3f, radius * 0.18f);

        // White inner ring for visibility
        shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.7f));
        drawRing(shapeRenderer, pos.x, pos.y, radius * 0.48f, radius * 0.40f);

        // White center dot
        shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.85f));
        shapeRenderer.circle(pos.x, pos.y, radius * 0.15f);
    }

    /**
     * Draws a ring (filled annulus) by drawing outer circle in one color
     * and then an inner circle that "cuts" it. Since we can't truly cut,
     * we draw the ring as a thick approximate.
     */
    private void drawRing(ShapeRenderer shapeRenderer, float cx, float cy, float outerR, float innerR) {
        // Draw a ring by drawing multiple small circles along the circumference
        int segments = 24;
        float midR = (outerR + innerR) / 2f;
        float dotR = (outerR - innerR) / 2f;
        for (int i = 0; i < segments; i++) {
            float angle = (float) (i * 2 * Math.PI / segments);
            float x = cx + midR * (float) Math.cos(angle);
            float y = cy + midR * (float) Math.sin(angle);
            shapeRenderer.circle(x, y, dotR);
        }
    }
}
