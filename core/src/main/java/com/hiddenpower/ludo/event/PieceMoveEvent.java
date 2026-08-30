package com.hiddenpower.ludo.event;

import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.PlayerColor;

/**
 * Published when a piece moves from one location to another.
 */
public class PieceMoveEvent extends GameEvent {

    private final PlayerColor playerColor;
    private final int pieceId;
    private final PieceLocation from;
    private final PieceLocation to;

    public PieceMoveEvent(PlayerColor playerColor, int pieceId, PieceLocation from, PieceLocation to) {
        super();
        this.playerColor = playerColor;
        this.pieceId = pieceId;
        this.from = from;
        this.to = to;
    }

    public PlayerColor getPlayerColor() {
        return playerColor;
    }

    public int getPieceId() {
        return pieceId;
    }

    public PieceLocation getFrom() {
        return from;
    }

    public PieceLocation getTo() {
        return to;
    }
}
