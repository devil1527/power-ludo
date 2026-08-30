package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.event.TurnEndEvent;
import com.hiddenpower.ludo.event.TurnStartEvent;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.TimingWindow;
import com.hiddenpower.ludo.model.TurnPhase;
import com.hiddenpower.ludo.model.TurnState;

import java.util.List;

/**
 * Generic power activation engine.
 * <p>
 * Handles timing-window enforcement, prerequisite validation, activation state management,
 * availability querying, duration tracking, and effect resolution. Operates entirely on
 * PowerDefinition data — no power is referenced by name.
 * <p>
 * Activation flow:
 * <ol>
 *   <li>Check if power is consumed → CONSUMED</li>
 *   <li>Check if permanently unusable → PERMANENTLY_UNUSABLE</li>
 *   <li>Check timing window → UNAVAILABLE_WRONG_PHASE</li>
 *   <li>Check powerUsedThisTurn → denied "already used power this turn"</li>
 *   <li>Check eligibility → UNAVAILABLE_CONDITION_UNMET</li>
 *   <li>All pass → mark powerUsedThisTurn=true, power.consumed=true → success</li>
 *   <li>Resolve effect via EffectResolver (if provided)</li>
 *   <li>If effect fails → handleFailedActivation (power retained, opportunity spent)</li>
 *   <li>If duration > 0 → register active effect with DurationTracker</li>
 * </ol>
 * <p>
 * Integration with EventBus:
 * <ul>
 *   <li>Subscribes to TurnEndEvent → ticks durations for the player whose turn ended</li>
 *   <li>Subscribes to TurnStartEvent → resets powerUsedThisTurn for bonus turns</li>
 * </ul>
 */
public class PowerEngine {

    private final IEligibilityEvaluator eligibilityEvaluator;
    private IEffectResolver effectResolver;
    private DurationTracker durationTracker;
    private GameState gameState;

    /**
     * Creates a PowerEngine with the given eligibility evaluator.
     *
     * @param eligibilityEvaluator evaluator for eligibility conditions
     */
    public PowerEngine(IEligibilityEvaluator eligibilityEvaluator) {
        if (eligibilityEvaluator == null) {
            throw new IllegalArgumentException("eligibilityEvaluator must not be null");
        }
        this.eligibilityEvaluator = eligibilityEvaluator;
        this.durationTracker = new DurationTracker();
    }

    /**
     * Creates a PowerEngine with full integration support.
     *
     * @param eligibilityEvaluator evaluator for eligibility conditions
     * @param effectResolver       resolver for power effects
     * @param durationTracker      tracker for duration-based effects
     */
    public PowerEngine(IEligibilityEvaluator eligibilityEvaluator, IEffectResolver effectResolver,
                       DurationTracker durationTracker) {
        if (eligibilityEvaluator == null) {
            throw new IllegalArgumentException("eligibilityEvaluator must not be null");
        }
        this.eligibilityEvaluator = eligibilityEvaluator;
        this.effectResolver = effectResolver;
        this.durationTracker = durationTracker != null ? durationTracker : new DurationTracker();
    }

    /**
     * Registers this PowerEngine with the given EventBus.
     * <p>
     * Subscribes to:
     * <ul>
     *   <li>TurnEndEvent — ticks durations for the player whose turn ended</li>
     *   <li>TurnStartEvent — can be used for turn-start processing</li>
     * </ul>
     *
     * @param eventBus the event bus to subscribe to
     */
    public void registerWithEventBus(EventBus eventBus) {
        if (eventBus == null) {
            throw new IllegalArgumentException("eventBus must not be null");
        }
        eventBus.subscribe(TurnEndEvent.class, this::onTurnEnd);
        eventBus.subscribe(TurnStartEvent.class, this::onTurnStart);
    }

    /**
     * Handler for TurnEndEvent: ticks durations for the player whose turn ended.
     */
    private void onTurnEnd(TurnEndEvent event) {
        if (gameState == null || event == null) {
            return;
        }
        PlayerColor color = event.getPlayerColor();
        Player player = findPlayerByColor(color);
        if (player != null) {
            durationTracker.tickDurations(player);
        }
    }

    /**
     * Handler for TurnStartEvent: placeholder for turn-start processing.
     */
    private void onTurnStart(TurnStartEvent event) {
        // Turn-start processing can be added here if needed
        // powerUsedThisTurn reset is handled by the GameEngine when creating new TurnState
    }

    /**
     * Finds a player by color in the current game state.
     */
    private Player findPlayerByColor(PlayerColor color) {
        if (gameState == null || color == null) {
            return null;
        }
        for (Player p : gameState.getPlayers()) {
            if (p.getColor() == color) {
                return p;
            }
        }
        return null;
    }

    /**
     * Sets the game state reference for event-driven processing.
     *
     * @param gameState the current game state
     */
    public void setGameState(GameState gameState) {
        this.gameState = gameState;
    }

    /**
     * Returns the DurationTracker used by this engine.
     *
     * @return the duration tracker
     */
    public DurationTracker getDurationTracker() {
        return durationTracker;
    }

    /**
     * Returns the effect resolver used by this engine.
     *
     * @return the effect resolver, or null if not configured
     */
    public IEffectResolver getEffectResolver() {
        return effectResolver;
    }

    /**
     * Sets the effect resolver.
     *
     * @param effectResolver the resolver for power effects
     */
    public void setEffectResolver(IEffectResolver effectResolver) {
        this.effectResolver = effectResolver;
    }

    /**
     * Returns all currently active effects tracked by the duration system.
     *
     * @return unmodifiable list of active effects
     */
    public List<ActiveEffect> getActiveEffects() {
        return durationTracker.getActiveEffects();
    }

    /**
     * Performs the full activation flow including effect resolution and duration registration.
     * <p>
     * Flow: validate → mark opportunity → resolve effect → register duration (if applicable).
     * <p>
     * If the effect resolver is not configured, this behaves like the basic activatePower
     * (validation + state marking only).
     *
     * @param state  current game state
     * @param turn   current turn state
     * @param player the activating player
     * @param power  the power instance to activate
     * @param target the target piece (may be null for targetless powers)
     * @return activation result (success or denied with reason)
     */
    public ActivationResult activateWithEffect(GameState state, TurnState turn, Player player,
                                                PowerInstance power, Piece target) {
        // Step 1: Run basic activation validation and state marking
        ActivationResult result = activatePower(state, turn, player, power, target);
        if (!result.isSuccess()) {
            return result;
        }

        // Step 2: Resolve effect if resolver is available
        if (effectResolver != null) {
            EffectResult effectResult = effectResolver.resolve(power.getDefinition(), state, player, target);
            if (!effectResult.isSuccess()) {
                // Effect failed — undo consumption, keep turn opportunity spent
                handleFailedActivation(power);
                return ActivationResult.denied(
                        "Effect resolution failed: " + effectResult.getFailureReason(), null);
            }
        }

        // Step 3: Register duration-based effect if duration > 0
        PowerDefinition def = power.getDefinition();
        if (def.getDuration() > 0 && def.getEffect() != null
                && def.getEffect().getActions() != null && !def.getEffect().getActions().isEmpty()) {
            for (EffectAction action : def.getEffect().getActions()) {
                ActiveEffect activeEffect = new ActiveEffect(
                        def, action, player, target, def.getDuration());
                durationTracker.addEffect(activeEffect);
            }
        }

        return ActivationResult.success();
    }

    /**
     * Checks whether the given power has INSTEAD_OF_MOVE timing.
     * <p>
     * When a power with INSTEAD_OF_MOVE timing is activated, normal dice-based
     * movement is consumed — the player does NOT get an additional move.
     *
     * @param power the power instance to check
     * @return true if the power replaces normal movement
     */
    public boolean isInsteadOfMove(PowerInstance power) {
        if (power == null || power.getDefinition() == null) {
            return false;
        }
        return power.getDefinition().getTimingWindow() == TimingWindow.INSTEAD_OF_MOVE;
    }

    /**
     * Determines whether the given TimingWindow matches the current TurnPhase.
     * <p>
     * Mapping:
     * <ul>
     *   <li>BEFORE_ROLL → TurnPhase.BEFORE_ROLL</li>
     *   <li>AFTER_ROLL → TurnPhase.AFTER_ROLL</li>
     *   <li>INSTEAD_OF_MOVE → TurnPhase.MOVEMENT</li>
     * </ul>
     *
     * @param powerWindow  the power's defined timing window
     * @param currentPhase the current turn phase
     * @return true if the timing window matches the phase
     */
    public boolean isCorrectTimingWindow(TimingWindow powerWindow, TurnPhase currentPhase) {
        if (powerWindow == null || currentPhase == null) {
            return false;
        }
        return switch (powerWindow) {
            case BEFORE_ROLL -> currentPhase == TurnPhase.BEFORE_ROLL;
            case AFTER_ROLL -> currentPhase == TurnPhase.AFTER_ROLL;
            case INSTEAD_OF_MOVE -> currentPhase == TurnPhase.MOVEMENT;
        };
    }

    /**
     * Queries the availability of a power for the given player in the current state.
     * <p>
     * Checks are performed in priority order:
     * <ol>
     *   <li>CONSUMED — power already used this match</li>
     *   <li>PERMANENTLY_UNUSABLE — can never become eligible again</li>
     *   <li>UNAVAILABLE_WRONG_PHASE — timing window mismatch</li>
     *   <li>UNAVAILABLE_CONDITION_UNMET — eligibility condition not met</li>
     *   <li>AVAILABLE — all checks pass</li>
     * </ol>
     *
     * @param state  current game state
     * @param turn   current turn state
     * @param player the player querying
     * @param power  the power instance to check
     * @return the availability status
     */
    public PowerAvailability getAvailability(GameState state, TurnState turn, Player player, PowerInstance power) {
        if (power.isConsumed()) {
            return PowerAvailability.CONSUMED;
        }

        if (power.isPermanentlyUnusable()) {
            return PowerAvailability.PERMANENTLY_UNUSABLE;
        }

        PowerDefinition definition = power.getDefinition();

        if (!isCorrectTimingWindow(definition.getTimingWindow(), turn.getPhase())) {
            return PowerAvailability.UNAVAILABLE_WRONG_PHASE;
        }

        if (!eligibilityEvaluator.isEligible(definition, state, player)) {
            return PowerAvailability.UNAVAILABLE_CONDITION_UNMET;
        }

        return PowerAvailability.AVAILABLE;
    }

    /**
     * Attempts to activate a power for the given player.
     * <p>
     * On success: sets powerUsedThisTurn=true and power.consumed=true.
     * On denial: no state is changed.
     * <p>
     * If the caller later determines the effect failed, call
     * {@link #handleFailedActivation(PowerInstance)} to undo consumption
     * while keeping powerUsedThisTurn=true.
     *
     * @param state  current game state
     * @param turn   current turn state
     * @param player the activating player
     * @param power  the power instance to activate
     * @param target the target piece (may be null for targetless powers)
     * @return activation result (success or denied with reason)
     */
    public ActivationResult activatePower(GameState state, TurnState turn, Player player,
                                          PowerInstance power, Piece target) {
        // 1. Check consumed
        if (power.isConsumed()) {
            return ActivationResult.denied("Power has already been consumed", PowerAvailability.CONSUMED);
        }

        // 2. Check permanently unusable
        if (power.isPermanentlyUnusable()) {
            return ActivationResult.denied("Power is permanently unusable",
                    PowerAvailability.PERMANENTLY_UNUSABLE);
        }

        PowerDefinition definition = power.getDefinition();

        // 3. Check timing window
        if (!isCorrectTimingWindow(definition.getTimingWindow(), turn.getPhase())) {
            return ActivationResult.denied(
                    "Power not available in current phase (requires "
                            + definition.getTimingWindow() + ", current phase is " + turn.getPhase() + ")",
                    PowerAvailability.UNAVAILABLE_WRONG_PHASE);
        }

        // 4. Check powerUsedThisTurn
        if (turn.isPowerUsedThisTurn()) {
            return ActivationResult.denied("Already used a power this turn", null);
        }

        // 5. Check eligibility
        if (!eligibilityEvaluator.isEligible(definition, state, player)) {
            return ActivationResult.denied("Eligibility condition not met",
                    PowerAvailability.UNAVAILABLE_CONDITION_UNMET);
        }

        // 6. All checks pass — commit activation state
        turn.setPowerUsedThisTurn(true);
        power.setConsumed(true);

        return ActivationResult.success();
    }

    /**
     * Handles a failed activation (effect resolution failed after prerequisites passed).
     * <p>
     * Undoes power consumption but keeps the turn's power opportunity consumed:
     * <ul>
     *   <li>powerUsedThisTurn remains true (turn's power opportunity is spent)</li>
     *   <li>power.consumed = false (power retained for future turns)</li>
     * </ul>
     * The caller is responsible for ensuring GameState is unchanged (no partial mutations).
     *
     * @param power the power instance whose activation effect failed
     */
    public void handleFailedActivation(PowerInstance power) {
        power.setConsumed(false);
        // powerUsedThisTurn remains true — the turn's power opportunity is consumed
    }
}
