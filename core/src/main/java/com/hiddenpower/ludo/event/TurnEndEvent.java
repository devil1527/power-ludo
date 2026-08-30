package com.hiddenpower.ludo.event;

import com.hiddenpower.ludo.model.PlayerColor;

/**
 * Published at the end of a player's turn.
 */
public class TurnEndEvent extends GameEvent {

    private final PlayerColor playerColor;
    private final int turnNumber;

    public TurnEndEvent(PlayerColor playerColor, int turnNumber) {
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
