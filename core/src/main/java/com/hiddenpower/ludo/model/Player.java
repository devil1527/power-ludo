package com.hiddenpower.ludo.model;

import com.hiddenpower.ludo.power.PowerInstance;

/**
 * A human participant controlling four pieces and holding two secretly chosen powers.
 */
public class Player {

    private final PlayerColor color;
    private final Piece[] pieces; // exactly 4
    private PowerInstance[] powers; // exactly 2 slots (null initially, filled after selection)
    private int consecutiveSixCount;
    private int rank; // 0 = not yet ranked
    private boolean eliminated; // all pieces in final home
    private boolean isAi;
    private String displayName;

    /**
     * Creates a new player with 4 pieces in the starting area.
     *
     * @param color the player's assigned color
     */
    public Player(PlayerColor color) {
        if (color == null) {
            throw new IllegalArgumentException("color must not be null");
        }
        this.color = color;
        this.pieces = new Piece[4];
        for (int i = 0; i < 4; i++) {
            this.pieces[i] = new Piece(color, i);
        }
        this.powers = new PowerInstance[2];
        this.consecutiveSixCount = 0;
        this.rank = 0;
        this.eliminated = false;
        this.isAi = false;
        this.displayName = null;
    }

    public PlayerColor getColor() {
        return color;
    }

    public Piece[] getPieces() {
        return pieces;
    }

    public PowerInstance[] getPowers() {
        return powers;
    }

    public void setPowers(PowerInstance[] powers) {
        this.powers = powers;
    }

    public int getConsecutiveSixCount() {
        return consecutiveSixCount;
    }

    public void setConsecutiveSixCount(int consecutiveSixCount) {
        this.consecutiveSixCount = consecutiveSixCount;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    public boolean isEliminated() {
        return eliminated;
    }

    public void setEliminated(boolean eliminated) {
        this.eliminated = eliminated;
    }

    public boolean isAi() {
        return isAi;
    }

    public void setAi(boolean isAi) {
        this.isAi = isAi;
    }

    public String getDisplayName() {
        return (displayName != null && !displayName.trim().isEmpty()) ? displayName : color.name();
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return "Player[" + color + ", name=" + getDisplayName() + ", isAi=" + isAi + ", rank=" + rank + ", eliminated=" + eliminated + "]";
    }
}
