package com.hiddenpower.ludo.event;

import com.hiddenpower.ludo.model.PlayerColor;

/**
 * Published at the beginning of a player's turn.
 */
public class TurnStartEvent extends GameEvent {

    private final PlayerColor playerColor;
    private final int turnNumber;

    public TurnStartEvent(PlayerColor playerColor, int turnNumber) {
        super();
        this.playerColor = playerColor;
        this.turnNumber = turnNumber;
    }

    public PlayerColor getPlayerColor() {
        return playerColor;
    }

    public int getTurnNumber() {
        return turnNumber;
    }
}
