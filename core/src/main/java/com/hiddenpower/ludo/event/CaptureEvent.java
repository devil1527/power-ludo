package com.hiddenpower.ludo.event;

import com.hiddenpower.ludo.model.PlayerColor;

/**
 * Published when a piece captures an opponent's piece.
 */
public class CaptureEvent extends GameEvent {

    private final PlayerColor captor;
    private final PlayerColor captured;
    private final int capturedPieceId;

    public CaptureEvent(PlayerColor captor, PlayerColor captured, int capturedPieceId) {
        super();
        this.captor = captor;
        this.captured = captured;
        this.capturedPieceId = capturedPieceId;
    }

    public PlayerColor getCaptor() {
        return captor;
    }

    public PlayerColor getCaptured() {
        return captured;
    }

    public int getCapturedPieceId() {
        return capturedPieceId;
    }
}
