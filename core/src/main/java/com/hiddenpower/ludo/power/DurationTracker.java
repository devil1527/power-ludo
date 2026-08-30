package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Tracks active duration-based power effects and manages their countdown lifecycle.
 * <p>
 * Duration lifecycle:
 * <ol>
 *   <li>Power activated → {@code turnsRemaining = duration} (e.g., Shield duration=2 → turnsRemaining=2)</li>
 *   <li>End of owning player's turn (activation turn counts as turn 1) → decrement turnsRemaining</li>
 *   <li>End of next owning player's turn → decrement again</li>
 *   <li>When turnsRemaining reaches 0 → remove effect and clean up piece state</li>
 * </ol>
 * <p>
 * This class does NOT reference any power by name — it operates entirely on the
 * generic ActiveEffect model.
 */
public class DurationTracker {

    private final List<ActiveEffect> activeEffects;

    public DurationTracker() {
        this.activeEffects = new ArrayList<>();
    }

    /**
     * Adds a new active effect to be tracked.
     *
     * @param effect the active effect to track
     * @throws IllegalArgumentException if effect is null
     */
    public void addEffect(ActiveEffect effect) {
        if (effect == null) {
            throw new IllegalArgumentException("effect must not be null");
        }
        activeEffects.add(effect);
    }

    /**
     * Ticks (decrements) durations for all effects owned by the given player.
     * <p>
     * Called at the end of the owning player's turn. The activation turn counts as turn 1,
     * so a Shield(duration=2) activated on turn T will:
     * <ul>
     *   <li>End of turn T → turnsRemaining = 1</li>
     *   <li>End of next owning turn → turnsRemaining = 0 → removed</li>
     * </ul>
     * <p>
     * When an effect's turnsRemaining reaches 0, the effect is removed and any
     * piece state it was maintaining (shield, ghost) is cleaned up.
     *
     * @param owner the player whose turn just ended
     * @return list of effects that expired and were removed this tick
     */
    public List<ActiveEffect> tickDurations(Player owner) {
        if (owner == null) {
            return Collections.emptyList();
        }

        List<ActiveEffect> expired = new ArrayList<>();
        Iterator<ActiveEffect> it = activeEffects.iterator();

        while (it.hasNext()) {
            ActiveEffect effect = it.next();
            if (effect.getOwner() == owner) {
                int remaining = effect.getTurnsRemaining() - 1;
                effect.setTurnsRemaining(remaining);

                if (remaining <= 0) {
                    removeEffectFromPiece(effect);
                    it.remove();
                    expired.add(effect);
                }
            }
        }

        return expired;
    }

    /**
     * Returns an unmodifiable view of all currently active effects.
     *
     * @return all active effects
     */
    public List<ActiveEffect> getActiveEffects() {
        return Collections.unmodifiableList(activeEffects);
    }

    /**
     * Returns all active effects affecting the given piece.
     *
     * @param piece the piece to query effects for
     * @return list of effects affecting this piece (may be empty)
     */
    public List<ActiveEffect> getEffectsForPiece(Piece piece) {
        if (piece == null) {
            return Collections.emptyList();
        }
        return activeEffects.stream()
                .filter(e -> e.getAffectedPiece() == piece)
                .collect(Collectors.toList());
    }

    /**
     * Returns all active effects owned by the given player.
     *
     * @param owner the player to query effects for
     * @return list of effects owned by this player (may be empty)
     */
    public List<ActiveEffect> getEffectsForPlayer(Player owner) {
        if (owner == null) {
            return Collections.emptyList();
        }
        return activeEffects.stream()
                .filter(e -> e.getOwner() == owner)
                .collect(Collectors.toList());
    }

    /**
     * Removes a specific effect immediately (e.g., when a piece reaches Final_Home).
     *
     * @param effect the effect to remove
     * @return true if the effect was found and removed
     */
    public boolean removeEffect(ActiveEffect effect) {
        if (effect == null) {
            return false;
        }
        boolean removed = activeEffects.remove(effect);
        if (removed) {
            removeEffectFromPiece(effect);
        }
        return removed;
    }

    /**
     * Cleans up piece state when an effect expires or is removed.
     * <p>
     * For PROTECT-type actions: clears shield/ghost status on the affected piece.
     * This is generic — it checks the action type string, not power name.
     */
    private void removeEffectFromPiece(ActiveEffect effect) {
        Piece piece = effect.getAffectedPiece();
        if (piece == null) {
            return;
        }

        EffectAction action = effect.getAction();
        if (action == null) {
            return;
        }

        String actionType = action.getType();
        if ("PROTECT".equals(actionType)) {
            // Determine if this was a shield or ghost based on params
            Object ghostParam = action.getParams().get("ghost");
            if (Boolean.TRUE.equals(ghostParam)) {
                piece.setGhosted(false);
                piece.setGhostTurnsRemaining(0);
            } else {
                piece.setShielded(false);
                piece.setShieldTurnsRemaining(0);
            }
        }
    }

    /**
     * Returns the number of currently tracked active effects.
     *
     * @return the count of active effects
     */
    public int size() {
        return activeEffects.size();
    }

    /**
     * Returns true if there are no active effects.
     *
     * @return true if the tracker is empty
     */
    public boolean isEmpty() {
        return activeEffects.isEmpty();
    }
}
