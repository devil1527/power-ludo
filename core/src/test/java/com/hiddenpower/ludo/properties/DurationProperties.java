package com.hiddenpower.ludo.properties;

import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.PowerCategory;
import com.hiddenpower.ludo.model.TimingWindow;
import com.hiddenpower.ludo.power.ActiveEffect;
import com.hiddenpower.ludo.power.DurationTracker;
import com.hiddenpower.ludo.power.EffectAction;
import com.hiddenpower.ludo.power.PowerDefinition;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Property-based tests for the Duration System.
 * <p>
 * <b>Validates: Requirements 10.4</b>
 */
class DurationProperties {

    /**
     * Property 23: Duration lifecycle with activation-turn counting.
     * <p>
     * For any duration N >= 1, an effect activated with turnsRemaining=N will:
     * - Start at turnsRemaining = N (activation)
     * - After 1 tick (end of activation turn, which counts as turn 1) → turnsRemaining = N-1
     * - After N ticks total → turnsRemaining = 0 → effect is removed
     * <p>
     * Explicit scenario: Shield(duration=2) → activate (turnsRemaining=2) → end activation turn
     * (turnsRemaining=1) → end next owning turn (turnsRemaining=0) → effect removed.
     * <p>
     * NOT: activate → 1 → 0. The activation turn counts as the first protected turn.
     * <p>
     * <b>Validates: Requirements 10.4</b>
     */
    @Property(tries = 100)
    void durationLifecycleCountsActivationTurnAsFirst(@ForAll @IntRange(min = 1, max = 10) int duration) {
        // Setup
        DurationTracker tracker = new DurationTracker();
        Player owner = new Player(PlayerColor.RED);
        Piece piece = owner.getPieces()[0];

        PowerDefinition def = new PowerDefinition("TestPower", PowerCategory.DEFENSE,
                TimingWindow.BEFORE_ROLL, null, null, null, duration, 1, null);
        Map<String, Object> params = new HashMap<>();
        EffectAction action = new EffectAction("PROTECT", "SELF", params);

        // Activate: turnsRemaining = duration
        ActiveEffect effect = new ActiveEffect(def, action, owner, piece, duration);
        piece.setShielded(true);
        piece.setShieldTurnsRemaining(duration);
        tracker.addEffect(effect);

        // Verify initial state
        assert effect.getTurnsRemaining() == duration :
                "Initial turnsRemaining should be " + duration;
        assert tracker.size() == 1 : "Tracker should have 1 effect";

        // Tick through duration-1 times: effect should still be active
        for (int tick = 1; tick < duration; tick++) {
            List<ActiveEffect> expired = tracker.tickDurations(owner);
            assert expired.isEmpty() :
                    "Effect should NOT expire at tick " + tick + " (of " + duration + ")";
            assert effect.getTurnsRemaining() == duration - tick :
                    "After tick " + tick + ", turnsRemaining should be " + (duration - tick)
                            + " but was " + effect.getTurnsRemaining();
            assert tracker.size() == 1 :
                    "Tracker should still have 1 effect at tick " + tick;
            assert piece.isShielded() :
                    "Piece should still be shielded at tick " + tick;
        }

        // Final tick: effect should expire (turnsRemaining reaches 0)
        List<ActiveEffect> expired = tracker.tickDurations(owner);
        assert expired.size() == 1 : "Effect should expire on final tick";
        assert expired.get(0) == effect : "Expired effect should be the one we added";
        assert tracker.isEmpty() : "Tracker should be empty after expiration";
        assert !piece.isShielded() : "Piece should no longer be shielded";
        assert piece.getShieldTurnsRemaining() == 0 : "Shield turns should be 0";
    }

    /**
     * Property 23 (continued): Effects only tick for the owning player.
     * <p>
     * For any effect with owner=A, ticking for player B does NOT decrement that effect.
     * <p>
     * <b>Validates: Requirements 10.4</b>
     */
    @Property(tries = 50)
    void durationOnlyTicksForOwningPlayer(@ForAll @IntRange(min = 1, max = 10) int duration) {
        DurationTracker tracker = new DurationTracker();
        Player ownerRed = new Player(PlayerColor.RED);
        Player otherBlue = new Player(PlayerColor.BLUE);
        Piece piece = ownerRed.getPieces()[0];

        PowerDefinition def = new PowerDefinition("TestPower", PowerCategory.DEFENSE,
                TimingWindow.BEFORE_ROLL, null, null, null, duration, 1, null);
        Map<String, Object> params = new HashMap<>();
        EffectAction action = new EffectAction("PROTECT", "SELF", params);

        ActiveEffect effect = new ActiveEffect(def, action, ownerRed, piece, duration);
        tracker.addEffect(effect);

        // Tick for a DIFFERENT player many times — effect should be unchanged
        for (int i = 0; i < 20; i++) {
            List<ActiveEffect> expired = tracker.tickDurations(otherBlue);
            assert expired.isEmpty() : "Should not expire for non-owner";
            assert effect.getTurnsRemaining() == duration :
                    "turnsRemaining should remain " + duration + " when ticking non-owner";
        }

        assert tracker.size() == 1 : "Effect should still be tracked";
    }

    /**
     * Property 23 (continued): Shield(2) explicit scenario from design doc.
     * <p>
     * Shield(duration=2): activate → turnsRemaining=2 → end activation turn → 1 →
     * end next owning turn → 0 → effect removed.
     * <p>
     * <b>Validates: Requirements 10.4</b>
     */
    @Property(tries = 1)
    void shieldDuration2ExplicitScenario() {
        DurationTracker tracker = new DurationTracker();
        Player owner = new Player(PlayerColor.RED);
        Piece piece = owner.getPieces()[0];

        PowerDefinition shieldDef = new PowerDefinition("Shield", PowerCategory.DEFENSE,
                TimingWindow.BEFORE_ROLL, null, null, null, 2, 1, null);
        Map<String, Object> params = new HashMap<>();
        EffectAction protectAction = new EffectAction("PROTECT", "SELF", params);

        // Activate Shield(duration=2)
        ActiveEffect shield = new ActiveEffect(shieldDef, protectAction, owner, piece, 2);
        piece.setShielded(true);
        piece.setShieldTurnsRemaining(2);
        tracker.addEffect(shield);

        // Verify activation state
        assert shield.getTurnsRemaining() == 2 : "After activation: turnsRemaining should be 2";
        assert piece.isShielded() : "Piece should be shielded";

        // End of activation turn (activation turn counts as turn 1)
        List<ActiveEffect> expired1 = tracker.tickDurations(owner);
        assert expired1.isEmpty() : "Shield should NOT expire after activation turn";
        assert shield.getTurnsRemaining() == 1 : "After activation turn end: turnsRemaining should be 1";
        assert piece.isShielded() : "Piece should still be shielded after turn 1";

        // End of next owning turn (turn 2)
        List<ActiveEffect> expired2 = tracker.tickDurations(owner);
        assert expired2.size() == 1 : "Shield should expire after second turn";
        assert shield.getTurnsRemaining() == 0 : "turnsRemaining should be 0";
        assert !piece.isShielded() : "Piece should NOT be shielded after expiration";
        assert piece.getShieldTurnsRemaining() == 0 : "shieldTurnsRemaining should be 0";
        assert tracker.isEmpty() : "Tracker should be empty";
    }
}
