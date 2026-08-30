package com.hiddenpower.ludo.event;

import com.hiddenpower.ludo.model.PlayerColor;

/**
 * Published when a power is revealed to other players.
 */
public class RevealEvent extends GameEvent {

    private final PlayerColor playerColor;
    private final String powerName;
    private final String powerCategory;

    public RevealEvent(PlayerColor playerColor, String powerName, String powerCategory) {
        super();
        this.playerColor = playerColor;
        this.powerName = powerName;
        this.powerCategory = powerCategory;
    }

    public PlayerColor getPlayerColor() {
        return playerColor;
    }

    public String getPowerName() {
        return powerName;
    }

    public String getPowerCategory() {
        return powerCategory;
    }
}
