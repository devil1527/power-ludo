package com.hiddenpower.ludo.model;

/**
 * Current turn phase and context within a single player's turn.
 * <p>
 * Tracks the active player, turn phase, dice result, power usage, and bonus turn status.
 * <p>
 * NOTE: This is a minimal stub to allow GameState to compile.
 * The full implementation is provided by task 2.5.
 */
public class TurnState {

    private Player activePlayer;
    private TurnPhase phase;
    private int diceResult;
    private boolean powerUsedThisTurn;
    private boolean bonusTurnGranted;
    private int consecutiveSixCount;

    public TurnState() {
        this.phase = TurnPhase.BEFORE_ROLL;
        this.diceResult = 0;
        this.powerUsedThisTurn = false;
        this.bonusTurnGranted = false;
        this.consecutiveSixCount = 0;
    }

    public TurnState(Player activePlayer) {
        this();
        this.activePlayer = activePlayer;
    }

    public Player getActivePlayer() {
        return activePlayer;
    }

    public void setActivePlayer(Player activePlayer) {
        this.activePlayer = activePlayer;
    }

    public TurnPhase getPhase() {
        return phase;
    }

    public void setPhase(TurnPhase phase) {
        this.phase = phase;
    }

    public int getDiceResult() {
        return diceResult;
    }

    public void setDiceResult(int diceResult) {
        this.diceResult = diceResult;
    }

    public boolean isPowerUsedThisTurn() {
        return powerUsedThisTurn;
    }

    public void setPowerUsedThisTurn(boolean powerUsedThisTurn) {
        this.powerUsedThisTurn = powerUsedThisTurn;
    }

    public boolean isBonusTurnGranted() {
        return bonusTurnGranted;
    }

    public void setBonusTurnGranted(boolean bonusTurnGranted) {
        this.bonusTurnGranted = bonusTurnGranted;
    }

    public int getConsecutiveSixCount() {
        return consecutiveSixCount;
    }

    public void setConsecutiveSixCount(int consecutiveSixCount) {
        this.consecutiveSixCount = consecutiveSixCount;
    }

    @Override
    public String toString() {
        return "TurnState[phase=" + phase
                + ", diceResult=" + diceResult
                + ", powerUsed=" + powerUsedThisTurn
                + ", bonusTurn=" + bonusTurnGranted
                + "]";
    }
}
