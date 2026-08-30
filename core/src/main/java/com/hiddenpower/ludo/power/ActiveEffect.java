package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;

/**
 * Represents an active, duration-based power effect currently in play.
 * Tracks the source power, the specific action being applied, the owning player,
 * the affected piece (if any), and the remaining turn count.
 */
public class ActiveEffect {

    private final PowerDefinition source;
    private final EffectAction action;
    private final Player owner;
    private Piece affectedPiece; // null for non-piece effects (e.g., dice reroll)
    private int turnsRemaining;

    /**
     * Creates a new ActiveEffect.
     *
     * @param source         the power definition that produced this effect
     * @param action         the specific effect action that is active
     * @param owner          the player who activated the power
     * @param affectedPiece  the piece affected by this effect, or null for non-piece effects
     * @param turnsRemaining the number of turns this effect will remain active
     */
    public ActiveEffect(PowerDefinition source, EffectAction action, Player owner,
                        Piece affectedPiece, int turnsRemaining) {
        if (source == null) {
            throw new IllegalArgumentException("source must not be null");
        }
        if (action == null) {
            throw new IllegalArgumentException("action must not be null");
        }
        if (owner == null) {
            throw new IllegalArgumentException("owner must not be null");
        }
        if (turnsRemaining < 0) {
            throw new IllegalArgumentException("turnsRemaining must be >= 0, got: " + turnsRemaining);
        }
        this.source = source;
        this.action = action;
        this.owner = owner;
        this.affectedPiece = affectedPiece;
        this.turnsRemaining = turnsRemaining;
    }

    public PowerDefinition getSource() {
        return source;
    }

    public EffectAction getAction() {
        return action;
    }

    public Player getOwner() {
        return owner;
    }

    public Piece getAffectedPiece() {
        return affectedPiece;
    }

    public void setAffectedPiece(Piece affectedPiece) {
        this.affectedPiece = affectedPiece;
    }

    public int getTurnsRemaining() {
        return turnsRemaining;
    }

    public void setTurnsRemaining(int turnsRemaining) {
        this.turnsRemaining = turnsRemaining;
    }

    @Override
    public String toString() {
        return "ActiveEffect{" +
                "source=" + (source != null ? source.getName() : "null") +
                ", action=" + action +
                ", owner=" + owner +
                ", affectedPiece=" + affectedPiece +
                ", turnsRemaining=" + turnsRemaining +
                '}';
    }
}
