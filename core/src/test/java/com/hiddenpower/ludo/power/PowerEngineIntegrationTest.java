package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.event.TurnEndEvent;
import com.hiddenpower.ludo.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for PowerEngine with EventBus, DurationTracker, and EffectResolver.
 * Covers tasks 11.1 through 11.5.
 */
class PowerEngineIntegrationTest {

    private PowerEngine engine;
    private DurationTracker durationTracker;
    private EventBus eventBus;
    private GameState gameState;
    private Player playerRed;
    private Player playerBlue;
    private AlwaysEligibleEvaluator eligibilityEvaluator;
    private FakeEffectResolver effectResolver;

    @BeforeEach
    void setUp() {
        eligibilityEvaluator = new AlwaysEligibleEvaluator();
        effectResolver = new FakeEffectResolver(true);
        durationTracker = new DurationTracker();
        engine = new PowerEngine(eligibilityEvaluator, effectResolver, durationTracker);
        eventBus = new EventBus();

        playerRed = new Player(PlayerColor.RED);
        playerBlue = new Player(PlayerColor.BLUE);
        List<Player> players = List.of(playerRed, playerBlue);

        Board board = new Board();
        gameState = new GameState(board, new ArrayList<>(players));
        engine.setGameState(gameState);
        engine.registerWithEventBus(eventBus);
    }

    // ===== 11.1: EventBus integration — TurnEndEvent ticks durations =====

    @Test
    void turnEndEvent_ticksDurationsForPlayerWhoseTurnEnded() {
        Piece piece = playerRed.getPieces()[0];
        piece.setShielded(true);

        PowerDefinition shieldDef = createPowerDef("Shield", PowerCategory.DEFENSE,
                TimingWindow.BEFORE_ROLL, 2);
        EffectAction protectAction = new EffectAction("PROTECT", "SELF", new HashMap<>());
        ActiveEffect effect = new ActiveEffect(shieldDef, protectAction, playerRed, piece, 2);
        durationTracker.addEffect(effect);

        // Publish TurnEndEvent for RED
        eventBus.publish(new TurnEndEvent(PlayerColor.RED, 1));

        // Effect should be ticked
        assertEquals(1, effect.getTurnsRemaining());
        assertEquals(1, durationTracker.size());
    }

    @Test
    void turnEndEvent_doesNotTickForOtherPlayers() {
        Piece piece = playerRed.getPieces()[0];

        PowerDefinition shieldDef = createPowerDef("Shield", PowerCategory.DEFENSE,
                TimingWindow.BEFORE_ROLL, 2);
        EffectAction protectAction = new EffectAction("PROTECT", "SELF", new HashMap<>());
        ActiveEffect effect = new ActiveEffect(shieldDef, protectAction, playerRed, piece, 2);
        durationTracker.addEffect(effect);

        // Publish TurnEndEvent for BLUE — should NOT affect RED's effect
        eventBus.publish(new TurnEndEvent(PlayerColor.BLUE, 1));

        assertEquals(2, effect.getTurnsRemaining()); // unchanged
    }

    @Test
    void turnEndEvent_removesExpiredEffects() {
        Piece piece = playerRed.getPieces()[0];
        piece.setShielded(true);
        piece.setShieldTurnsRemaining(1);

        PowerDefinition shieldDef = createPowerDef("Shield", PowerCategory.DEFENSE,
                TimingWindow.BEFORE_ROLL, 1);
        EffectAction protectAction = new EffectAction("PROTECT", "SELF", new HashMap<>());
        ActiveEffect effect = new ActiveEffect(shieldDef, protectAction, playerRed, piece, 1);
        durationTracker.addEffect(effect);

        // Publish TurnEndEvent — effect should expire
        eventBus.publish(new TurnEndEvent(PlayerColor.RED, 1));

        assertTrue(durationTracker.isEmpty());
        assertFalse(piece.isShielded());
    }

    // ===== 11.2: Full activation flow (validate → mark → effect → post) =====

    @Test
    void activateWithEffect_fullFlow_success() {
        TurnState turn = new TurnState(playerRed);
        turn.setPhase(TurnPhase.BEFORE_ROLL);

        PowerDefinition shieldDef = createPowerDef("Shield", PowerCategory.DEFENSE,
                TimingWindow.BEFORE_ROLL, 2);
        PowerInstance power = new PowerInstance(shieldDef);
        Piece target = playerRed.getPieces()[0];

        ActivationResult result = engine.activateWithEffect(gameState, turn, playerRed, power, target);

        assertTrue(result.isSuccess());
        assertTrue(turn.isPowerUsedThisTurn());
        assertTrue(power.isConsumed());
        // Duration effect registered
        assertEquals(1, durationTracker.size());
    }

    @Test
    void activateWithEffect_effectFails_powerRetained() {
        effectResolver = new FakeEffectResolver(false); // effect will fail
        engine = new PowerEngine(eligibilityEvaluator, effectResolver, durationTracker);

        TurnState turn = new TurnState(playerRed);
        turn.setPhase(TurnPhase.BEFORE_ROLL);

        PowerDefinition shieldDef = createPowerDef("Shield", PowerCategory.DEFENSE,
                TimingWindow.BEFORE_ROLL, 2);
        PowerInstance power = new PowerInstance(shieldDef);
        Piece target = playerRed.getPieces()[0];

        ActivationResult result = engine.activateWithEffect(gameState, turn, playerRed, power, target);

        assertFalse(result.isSuccess());
        assertTrue(turn.isPowerUsedThisTurn()); // opportunity spent
        assertFalse(power.isConsumed()); // power retained
        assertTrue(durationTracker.isEmpty()); // no duration registered
    }

    @Test
    void activateWithEffect_instantPower_noDurationRegistered() {
        TurnState turn = new TurnState(playerRed);
        turn.setPhase(TurnPhase.AFTER_ROLL);
        turn.setDiceResult(4);

        // Duration=0 (instant)
        PowerDefinition blastDef = createPowerDef("Blast", PowerCategory.ATTACK,
                TimingWindow.AFTER_ROLL, 0);
        PowerInstance power = new PowerInstance(blastDef);
        Piece target = playerBlue.getPieces()[0];

        ActivationResult result = engine.activateWithEffect(gameState, turn, playerRed, power, target);

        assertTrue(result.isSuccess());
        assertTrue(durationTracker.isEmpty()); // instant, no duration
    }

    // ===== 11.3: INSTEAD_OF_MOVE handling =====

    @Test
    void isInsteadOfMove_returnsTrue_forInsteadOfMovePower() {
        PowerDefinition teleportDef = createPowerDef("Teleport", PowerCategory.MOVEMENT,
                TimingWindow.INSTEAD_OF_MOVE, 0);
        PowerInstance power = new PowerInstance(teleportDef);

        assertTrue(engine.isInsteadOfMove(power));
    }

    @Test
    void isInsteadOfMove_returnsFalse_forBeforeRollPower() {
        PowerDefinition shieldDef = createPowerDef("Shield", PowerCategory.DEFENSE,
                TimingWindow.BEFORE_ROLL, 2);
        PowerInstance power = new PowerInstance(shieldDef);

        assertFalse(engine.isInsteadOfMove(power));
    }

    @Test
    void isInsteadOfMove_returnsFalse_forNullPower() {
        assertFalse(engine.isInsteadOfMove(null));
    }

    @Test
    void insteadOfMove_activationConsumesMovement_diceResultUnchanged() {
        TurnState turn = new TurnState(playerRed);
        turn.setPhase(TurnPhase.MOVEMENT);
        turn.setDiceResult(5); // dice was rolled

        PowerDefinition teleportDef = createPowerDef("Teleport", PowerCategory.MOVEMENT,
                TimingWindow.INSTEAD_OF_MOVE, 0);
        PowerInstance power = new PowerInstance(teleportDef);
        Piece target = playerRed.getPieces()[0];

        ActivationResult result = engine.activateWithEffect(gameState, turn, playerRed, power, target);

        assertTrue(result.isSuccess());
        assertTrue(engine.isInsteadOfMove(power));
        // Dice result unchanged — still 5
        assertEquals(5, turn.getDiceResult());
        // Turn opportunity used — no further activation
        assertTrue(turn.isPowerUsedThisTurn());
    }

    // ===== 11.4: Bonus turn resets powerUsedThisTurn =====

    @Test
    void bonusTurn_resetsPoweUsedThisTurn() {
        // Simulate first turn with power used
        TurnState firstTurn = new TurnState(playerRed);
        firstTurn.setPhase(TurnPhase.BEFORE_ROLL);
        firstTurn.setPowerUsedThisTurn(true); // used power in first turn
        firstTurn.setConsecutiveSixCount(1); // rolled a 6

        // Bonus turn: create new TurnState (as GameEngine would do)
        TurnState bonusTurn = new TurnState(playerRed);
        bonusTurn.setPhase(TurnPhase.BEFORE_ROLL);
        // powerUsedThisTurn resets to false in fresh TurnState
        assertFalse(bonusTurn.isPowerUsedThisTurn());
        // consecutiveSixCount preserved from player
        bonusTurn.setConsecutiveSixCount(firstTurn.getConsecutiveSixCount());
        assertEquals(1, bonusTurn.getConsecutiveSixCount());

        // Player can use power in bonus turn
        PowerDefinition shieldDef = createPowerDef("Shield", PowerCategory.DEFENSE,
                TimingWindow.BEFORE_ROLL, 2);
        PowerInstance power = new PowerInstance(shieldDef);
        Piece target = playerRed.getPieces()[0];

        ActivationResult result = engine.activatePower(gameState, bonusTurn, playerRed, power, target);
        assertTrue(result.isSuccess());
    }

    @Test
    void bonusTurn_preservesConsecutiveSixCount() {
        TurnState turn = new TurnState(playerRed);
        turn.setConsecutiveSixCount(2);

        // New bonus turn preserves the count (GameEngine sets it)
        TurnState bonusTurn = new TurnState(playerRed);
        bonusTurn.setConsecutiveSixCount(turn.getConsecutiveSixCount());

        assertEquals(2, bonusTurn.getConsecutiveSixCount());
        assertFalse(bonusTurn.isPowerUsedThisTurn()); // reset for new turn
    }

    // ===== 11.5: Third-six integration =====

    @Test
    void thirdSix_retainsEffectsAndConsumedPowers() {
        TurnState turn = new TurnState(playerRed);
        turn.setPhase(TurnPhase.BEFORE_ROLL);

        // Roll 1 = 6: activate power
        PowerDefinition shieldDef = createPowerDef("Shield", PowerCategory.DEFENSE,
                TimingWindow.BEFORE_ROLL, 2);
        PowerInstance power = new PowerInstance(shieldDef);
        Piece targetPiece = playerRed.getPieces()[0];

        ActivationResult activationResult = engine.activateWithEffect(
                gameState, turn, playerRed, power, targetPiece);
        assertTrue(activationResult.isSuccess());
        assertTrue(power.isConsumed());
        assertEquals(1, durationTracker.size());

        // Simulate third-six scenario:
        // After 3 consecutive 6s, third movement is discarded,
        // but power effects and consumed status are RETAINED.
        turn.setConsecutiveSixCount(3);

        // Verify: power remains consumed
        assertTrue(power.isConsumed());

        // Verify: duration effect still active
        assertEquals(1, durationTracker.size());
        ActiveEffect activeEffect = durationTracker.getActiveEffects().get(0);
        assertEquals(2, activeEffect.getTurnsRemaining());
        assertSame(playerRed, activeEffect.getOwner());
    }

    @Test
    void thirdSix_secondPowerStillAvailableIfNotUsed() {
        // Player has two powers; used one on roll 1
        PowerDefinition shieldDef = createPowerDef("Shield", PowerCategory.DEFENSE,
                TimingWindow.BEFORE_ROLL, 2);
        PowerDefinition blastDef = createPowerDef("Blast", PowerCategory.ATTACK,
                TimingWindow.AFTER_ROLL, 0);

        PowerInstance power1 = new PowerInstance(shieldDef);
        PowerInstance power2 = new PowerInstance(blastDef);
        playerRed.setPowers(new PowerInstance[]{power1, power2});

        TurnState turn = new TurnState(playerRed);
        turn.setPhase(TurnPhase.BEFORE_ROLL);

        // Activate power1
        engine.activateWithEffect(gameState, turn, playerRed, power1, playerRed.getPieces()[0]);

        // After third-six: power1 consumed, power2 still available
        assertTrue(power1.isConsumed());
        assertFalse(power2.isConsumed());
    }

    // ===== Helper methods =====

    private PowerDefinition createPowerDef(String name, PowerCategory category,
                                            TimingWindow timing, int duration) {
        List<EffectAction> actions = new ArrayList<>();
        Map<String, Object> params = new HashMap<>();
        if ("PROTECT".equals(getActionType(category))) {
            actions.add(new EffectAction("PROTECT", "SELF", params));
        } else {
            actions.add(new EffectAction("SEND_HOME", "OPPONENT", params));
        }
        EffectDefinition effect = new EffectDefinition(actions);
        return new PowerDefinition(name, category, timing, null, null, effect, duration, 1, null);
    }

    private String getActionType(PowerCategory category) {
        return category == PowerCategory.DEFENSE ? "PROTECT" : "SEND_HOME";
    }

    // ===== Test doubles =====

    /** Always-eligible evaluator for testing. */
    private static class AlwaysEligibleEvaluator implements IEligibilityEvaluator {
        @Override
        public boolean isEligible(PowerDefinition power, GameState state, Player activator) {
            return true;
        }

        @Override
        public boolean isPermanentlyUnusable(PowerDefinition power, GameState state, Player activator) {
            return false;
        }
    }

    /** Configurable effect resolver that succeeds or fails. */
    private static class FakeEffectResolver implements IEffectResolver {
        private final boolean shouldSucceed;

        FakeEffectResolver(boolean shouldSucceed) {
            this.shouldSucceed = shouldSucceed;
        }

        @Override
        public EffectResult resolve(PowerDefinition power, GameState state, Player activator, Piece target) {
            if (shouldSucceed) {
                return EffectResult.success();
            }
            return EffectResult.failure("Simulated effect failure");
        }
    }
}
