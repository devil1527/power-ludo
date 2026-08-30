package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.PowerCategory;
import com.hiddenpower.ludo.model.TimingWindow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for DurationTracker: lifecycle management of duration-based effects.
 */
class DurationTrackerTest {

    private DurationTracker tracker;
    private Player playerRed;
    private Player playerBlue;
    private Piece redPiece0;
    private Piece bluePiece0;
    private PowerDefinition shieldDef;
    private PowerDefinition ghostDef;

    @BeforeEach
    void setUp() {
        tracker = new DurationTracker();
        playerRed = new Player(PlayerColor.RED);
        playerBlue = new Player(PlayerColor.BLUE);
        redPiece0 = playerRed.getPieces()[0];
        bluePiece0 = playerBlue.getPieces()[0];

        // Shield: PROTECT action, duration=2
        shieldDef = new PowerDefinition("Shield", PowerCategory.DEFENSE, TimingWindow.BEFORE_ROLL,
                null, null, null, 2, 1, null);

        // Ghost: PROTECT action with ghost=true, duration=3
        ghostDef = new PowerDefinition("Ghost", PowerCategory.DEFENSE, TimingWindow.BEFORE_ROLL,
                null, null, null, 3, 1, null);
    }

    private ActiveEffect createShieldEffect(Player owner, Piece piece, int turnsRemaining) {
        Map<String, Object> params = new HashMap<>();
        EffectAction action = new EffectAction("PROTECT", "SELF", params);
        return new ActiveEffect(shieldDef, action, owner, piece, turnsRemaining);
    }

    private ActiveEffect createGhostEffect(Player owner, Piece piece, int turnsRemaining) {
        Map<String, Object> params = new HashMap<>();
        params.put("ghost", true);
        EffectAction action = new EffectAction("PROTECT", "SELF", params);
        return new ActiveEffect(ghostDef, action, owner, piece, turnsRemaining);
    }

    @Test
    void addEffect_addsToTrackedEffects() {
        ActiveEffect effect = createShieldEffect(playerRed, redPiece0, 2);
        tracker.addEffect(effect);

        assertEquals(1, tracker.size());
        assertFalse(tracker.isEmpty());
        assertTrue(tracker.getActiveEffects().contains(effect));
    }

    @Test
    void addEffect_nullThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> tracker.addEffect(null));
    }

    @Test
    void tickDurations_decrementsForOwningPlayer() {
        ActiveEffect effect = createShieldEffect(playerRed, redPiece0, 2);
        tracker.addEffect(effect);

        List<ActiveEffect> expired = tracker.tickDurations(playerRed);

        assertEquals(1, effect.getTurnsRemaining());
        assertTrue(expired.isEmpty());
        assertEquals(1, tracker.size());
    }

    @Test
    void tickDurations_doesNotAffectOtherPlayersEffects() {
        ActiveEffect redEffect = createShieldEffect(playerRed, redPiece0, 2);
        ActiveEffect blueEffect = createShieldEffect(playerBlue, bluePiece0, 2);
        tracker.addEffect(redEffect);
        tracker.addEffect(blueEffect);

        tracker.tickDurations(playerRed);

        assertEquals(1, redEffect.getTurnsRemaining());
        assertEquals(2, blueEffect.getTurnsRemaining()); // unchanged
    }

    @Test
    void tickDurations_removesEffectAtZero() {
        ActiveEffect effect = createShieldEffect(playerRed, redPiece0, 1);
        redPiece0.setShielded(true);
        redPiece0.setShieldTurnsRemaining(1);
        tracker.addEffect(effect);

        List<ActiveEffect> expired = tracker.tickDurations(playerRed);

        assertEquals(1, expired.size());
        assertSame(effect, expired.get(0));
        assertTrue(tracker.isEmpty());
        assertFalse(redPiece0.isShielded());
        assertEquals(0, redPiece0.getShieldTurnsRemaining());
    }

    @Test
    void tickDurations_shieldDuration2_fullLifecycle() {
        // Activation: turnsRemaining = 2
        ActiveEffect effect = createShieldEffect(playerRed, redPiece0, 2);
        redPiece0.setShielded(true);
        redPiece0.setShieldTurnsRemaining(2);
        tracker.addEffect(effect);

        // End of activation turn (turn 1) → turnsRemaining = 1
        List<ActiveEffect> expired1 = tracker.tickDurations(playerRed);
        assertEquals(1, effect.getTurnsRemaining());
        assertTrue(expired1.isEmpty());
        assertEquals(1, tracker.size());
        assertTrue(redPiece0.isShielded()); // still protected

        // End of next owning turn (turn 2) → turnsRemaining = 0 → removed
        List<ActiveEffect> expired2 = tracker.tickDurations(playerRed);
        assertEquals(1, expired2.size());
        assertTrue(tracker.isEmpty());
        assertFalse(redPiece0.isShielded()); // no longer protected
    }

    @Test
    void tickDurations_ghostDuration3_fullLifecycle() {
        // Activation: turnsRemaining = 3
        ActiveEffect effect = createGhostEffect(playerRed, redPiece0, 3);
        redPiece0.setGhosted(true);
        redPiece0.setGhostTurnsRemaining(3);
        tracker.addEffect(effect);

        // Tick 1
        tracker.tickDurations(playerRed);
        assertEquals(2, effect.getTurnsRemaining());
        assertTrue(redPiece0.isGhosted());

        // Tick 2
        tracker.tickDurations(playerRed);
        assertEquals(1, effect.getTurnsRemaining());
        assertTrue(redPiece0.isGhosted());

        // Tick 3
        List<ActiveEffect> expired = tracker.tickDurations(playerRed);
        assertEquals(1, expired.size());
        assertTrue(tracker.isEmpty());
        assertFalse(redPiece0.isGhosted());
    }

    @Test
    void tickDurations_nullOwner_returnsEmptyList() {
        ActiveEffect effect = createShieldEffect(playerRed, redPiece0, 2);
        tracker.addEffect(effect);

        List<ActiveEffect> expired = tracker.tickDurations(null);
        assertTrue(expired.isEmpty());
        assertEquals(2, effect.getTurnsRemaining()); // unchanged
    }

    @Test
    void getEffectsForPiece_returnsOnlyMatchingPieceEffects() {
        ActiveEffect effect1 = createShieldEffect(playerRed, redPiece0, 2);
        Piece redPiece1 = playerRed.getPieces()[1];
        ActiveEffect effect2 = createGhostEffect(playerRed, redPiece1, 3);
        tracker.addEffect(effect1);
        tracker.addEffect(effect2);

        List<ActiveEffect> piece0Effects = tracker.getEffectsForPiece(redPiece0);
        assertEquals(1, piece0Effects.size());
        assertSame(effect1, piece0Effects.get(0));
    }

    @Test
    void getEffectsForPlayer_returnsOnlyMatchingPlayerEffects() {
        ActiveEffect redEffect = createShieldEffect(playerRed, redPiece0, 2);
        ActiveEffect blueEffect = createShieldEffect(playerBlue, bluePiece0, 2);
        tracker.addEffect(redEffect);
        tracker.addEffect(blueEffect);

        List<ActiveEffect> redEffects = tracker.getEffectsForPlayer(playerRed);
        assertEquals(1, redEffects.size());
        assertSame(redEffect, redEffects.get(0));
    }

    @Test
    void removeEffect_removesAndCleansUp() {
        ActiveEffect effect = createShieldEffect(playerRed, redPiece0, 2);
        redPiece0.setShielded(true);
        tracker.addEffect(effect);

        boolean removed = tracker.removeEffect(effect);

        assertTrue(removed);
        assertTrue(tracker.isEmpty());
        assertFalse(redPiece0.isShielded());
    }

    @Test
    void removeEffect_notTracked_returnsFalse() {
        ActiveEffect effect = createShieldEffect(playerRed, redPiece0, 2);
        // Never added

        boolean removed = tracker.removeEffect(effect);
        assertFalse(removed);
    }

    @Test
    void getActiveEffects_returnsUnmodifiableView() {
        ActiveEffect effect = createShieldEffect(playerRed, redPiece0, 2);
        tracker.addEffect(effect);

        List<ActiveEffect> effects = tracker.getActiveEffects();
        assertThrows(UnsupportedOperationException.class, () -> effects.add(effect));
    }

    @Test
    void multipleEffects_tickIndependently() {
        ActiveEffect effect1 = createShieldEffect(playerRed, redPiece0, 1);
        ActiveEffect effect2 = createGhostEffect(playerRed, playerRed.getPieces()[1], 3);
        tracker.addEffect(effect1);
        tracker.addEffect(effect2);

        // First tick removes effect1, decrements effect2
        List<ActiveEffect> expired = tracker.tickDurations(playerRed);
        assertEquals(1, expired.size());
        assertSame(effect1, expired.get(0));
        assertEquals(1, tracker.size());
        assertEquals(2, effect2.getTurnsRemaining());
    }
}
