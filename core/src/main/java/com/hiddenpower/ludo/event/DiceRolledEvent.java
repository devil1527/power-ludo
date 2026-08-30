package com.hiddenpower.ludo.event;

import com.hiddenpower.ludo.model.PlayerColor;

/**
 * Published when a player rolls the dice.
 */
public class DiceRolledEvent extends GameEvent {

    private final PlayerColor playerColor;
    private final int result;

    public DiceRolledEvent(PlayerColor playerColor, int result) {
        super();
        this.playerColor = playerColor;
        this.result = result;
    }

    public PlayerColor getPlayerColor() {
        return playerColor;
    }

    public int getResult() {
        return result;
    }
}
