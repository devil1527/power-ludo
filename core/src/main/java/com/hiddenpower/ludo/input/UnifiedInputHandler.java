package com.hiddenpower.ludo.input;

import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.math.Vector2;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.render.BoardRenderer;
import com.hiddenpower.ludo.render.DiceRenderer;

import java.util.List;

/**
 * Unified input handler that maps mouse clicks (desktop) and touch taps (android)
 * to game actions.
 * <p>
 * Game actions:
 * - Click on dice area -> roll dice
 * - Click on a movable piece -> select that piece for movement
 * <p>
 * Mobile-friendly: 28px hit radius for pieces, generous dice hit area.
 */
public class UnifiedInputHandler extends InputAdapter {

    /**
     * Callback interface for game actions triggered by input.
     */
    public interface InputCallback {
        void onDiceClicked();
        void onPieceClicked(Piece piece);
    }

    private final BoardRenderer boardRenderer;
    private final DiceRenderer diceRenderer;
    private InputCallback callback;
    private GameState gameState;
    private List<Piece> selectablePieces;
    private boolean inputEnabled;
    private int screenHeight = 800;

    private static final float PIECE_HIT_RADIUS = 28f; // Large hit area for mobile

    public interface TouchPreProcessor { boolean onTouch(float worldX, float worldY); }
    private TouchPreProcessor preProcessor;
    public void setTouchPreProcessor(TouchPreProcessor p) { this.preProcessor = p; }

    public UnifiedInputHandler(BoardRenderer boardRenderer, DiceRenderer diceRenderer) {
        this.boardRenderer = boardRenderer;
        this.diceRenderer = diceRenderer;
        this.inputEnabled = true;
    }

    public void setCallback(InputCallback callback) {
        this.callback = callback;
    }

    public void setGameState(GameState gameState) {
        this.gameState = gameState;
    }

    public void setSelectablePieces(List<Piece> selectablePieces) {
        this.selectablePieces = selectablePieces;
    }

    public void setInputEnabled(boolean enabled) {
        this.inputEnabled = enabled;
    }

    public void setScreenHeight(int height) {
        this.screenHeight = height;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        if (!inputEnabled || callback == null) return false;

        float worldX = screenX;
        float worldY = screenY;

        if (preProcessor != null && preProcessor.onTouch(worldX, worldY)) {
            return true;
        }

        // Check dice click first (large target)
        if (isDiceClicked(worldX, worldY)) {
            callback.onDiceClicked();
            return true;
        }

        // Check piece click
        if (selectablePieces != null && gameState != null) {
            Piece clickedPiece = findClickedPiece(worldX, worldY);
            if (clickedPiece != null) {
                callback.onPieceClicked(clickedPiece);
                return true;
            }
        }

        return false;
    }

    private boolean isDiceClicked(float worldX, float worldY) {
        float[] bounds = diceRenderer.getBounds();
        return worldX >= bounds[0] && worldX <= bounds[0] + bounds[2]
                && worldY >= bounds[1] && worldY <= bounds[1] + bounds[3];
    }

    private com.hiddenpower.ludo.render.PieceRenderer pieceRenderer;

    public void setPieceRenderer(com.hiddenpower.ludo.render.PieceRenderer pieceRenderer) {
        this.pieceRenderer = pieceRenderer;
    }

    private Piece findClickedPiece(float worldX, float worldY) {
        if (selectablePieces == null || selectablePieces.isEmpty()) return null;

        float hitRadius = Math.max(30f, boardRenderer.getCellSize() * 0.50f);
        Piece closestPiece = null;
        float minDst = Float.MAX_VALUE;

        for (Piece piece : selectablePieces) {
            Vector2 pos = getPiecePosition(piece);
            if (pos == null) continue;

            float dist = Vector2.dst(worldX, worldY, pos.x, pos.y);
            if (dist <= hitRadius && dist < minDst) {
                minDst = dist;
                closestPiece = piece;
            }
        }
        return closestPiece;
    }

    private Vector2 getPiecePosition(Piece piece) {
        if (pieceRenderer != null) {
            Vector2 screenPos = pieceRenderer.getPieceScreenPosition(piece, gameState);
            if (screenPos != null) return screenPos;
        }

        int cellSize = boardRenderer.getCellSize();
        PlayerColor color = piece.getOwner();

        switch (piece.getLocation().getType()) {
            case STARTING_AREA:
                Vector2 startPos = boardRenderer.getStartingAreaPosition(color, piece.getId());
                return new Vector2(startPos.x + cellSize / 2f, startPos.y + cellSize / 2f);

            case SHARED_PATH:
                Vector2 pathPos = boardRenderer.getSharedPathPosition(piece.getLocation().getCellIndex());
                return new Vector2(pathPos.x + cellSize / 2f, pathPos.y + cellSize / 2f);

            case HOME_LANE:
                Vector2 lanePos = boardRenderer.getHomeLanePosition(color, piece.getLocation().getCellIndex());
                return new Vector2(lanePos.x + cellSize / 2f, lanePos.y + cellSize / 2f);

            case FINAL_HOME:
                Vector2 homePos = boardRenderer.getFinalHomeCenter(color);
                return homePos != null ? new Vector2(homePos.x, homePos.y) : null;

            default:
                return null;
        }
    }
}
