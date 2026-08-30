package com.hiddenpower.ludo.properties;

import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.TimingWindow;
import com.hiddenpower.ludo.model.TurnPhase;
import com.hiddenpower.ludo.model.TurnState;
import com.hiddenpower.ludo.power.ActivationResult;
import com.hiddenpower.ludo.power.EligibilityEvaluator;
import com.hiddenpower.ludo.power.EligibilityRules;
import com.hiddenpower.ludo.power.LeafCondition;
import com.hiddenpower.ludo.power.PowerAvailability;
import com.hiddenpower.ludo.power.PowerDefinition;
import com.hiddenpower.ludo.power.PowerEngine;
import com.hiddenpower.ludo.power.PowerInstance;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.Tag;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Property-based tests for the PowerEngine activation system.
 * <p>
 * Tests Properties 17, 18, 19, 20, and 21 from the design document.
 * <p>
 * <b>Validates: Requirements 9.1, 9.2, 9.3, 9.4, 9.5, 9.7, 10.3, 10.5</b>
 */
public class PowerActivationProperties {

    private final EligibilityEvaluator eligibilityEvaluator = new EligibilityEvaluator();
    private final PowerEngine powerEngine = new PowerEngine(eligibilityEvaluator);

    // ========== Property 17: Timing Window Enforcement ==========

    /**
     * Property 17: Timing window enforcement.
     * <p>
     * For any PowerInstance with TimingWindow T, activation is allowed if and only if
     * the current TurnPhase matches T:
     * BEFORE_ROLL → BEFORE_ROLL, AFTER_ROLL → AFTER_ROLL, INSTEAD_OF_MOVE → MOVEMENT.
     * <p>
     * <b>Validates: Requirements 9.1, 9.2, 9.3, 9.4</b>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 17: Timing window enforcement")
    void timingWindowAllowsActivationOnlyInMatchingPhase(
            @ForAll("timingWindows") TimingWindow window,
            @ForAll("turnPhases") TurnPhase phase) {

        boolean shouldMatch = switch (window) {
            case BEFORE_ROLL -> phase == TurnPhase.BEFORE_ROLL;
            case AFTER_ROLL -> phase == TurnPhase.AFTER_ROLL;
            case INSTEAD_OF_MOVE -> phase == TurnPhase.MOVEMENT;
        };

        assert powerEngine.isCorrectTimingWindow(window, phase) == shouldMatch
                : "Window " + window + " + Phase " + phase + " should " +
                  (shouldMatch ? "match" : "not match");
    }

    /**
     * Property 17 (activation denial): Activation outside matching phase is denied
     * with UNAVAILABLE_WRONG_PHASE.
     * <p>
     * <b>Validates: Requirements 9.4</b>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 17: Timing window enforcement")
    void activationDeniedOutsideMatchingPhase(
            @ForAll("timingWindows") TimingWindow window,
            @ForAll("nonMatchingPhases") TurnPhase wrongPhase) {

        // Skip if accidentally matching
        if (powerEngine.isCorrectTimingWindow(window, wrongPhase)) return;

        Player player = createPlayerWithPieceOnBoard();
        GameState state = createGameState(player);
        TurnState turn = new TurnState(player);
        turn.setPhase(wrongPhase);
        turn.setDiceResult(3); // Ensure dice rolled for AFTER_ROLL powers
        state.setCurrentTurn(turn);

        PowerInstance power = createEligiblePower(window);

        ActivationResult result = powerEngine.activatePower(state, turn, player, power, null);

        assert !result.isSuccess() : "Should be denied outside timing window";
        assert result.getAvailabilityStatus() == PowerAvailability.UNAVAILABLE_WRONG_PHASE
                : "Expected UNAVAILABLE_WRONG_PHASE, got " + result.getAvailabilityStatus();
        assert !turn.isPowerUsedThisTurn() : "No state change on denial";
        assert !power.isConsumed() : "Power should not be consumed on denial";
    }

    // ========== Property 18: Successful Power Activation ==========

    /**
     * Property 18: Successful activation sets powerUsedThisTurn=true and consumed=true.
     * <p>
     * For any activation where all prerequisites are met, the Power_Engine SHALL:
     * (a) set powerUsedThisTurn = true
     * (b) mark the power as consumed = true
     * <p>
     * <b>Validates: Requirements 9.5, 10.5</b>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 18: Successful power activation")
    void successfulActivationSetsFlags(@ForAll("timingWindows") TimingWindow window) {

        Player player = createPlayerWithPieceOnBoard();
        GameState state = createGameState(player);
        TurnState turn = new TurnState(player);
        turn.setPhase(matchingPhase(window));
        turn.setDiceResult(4); // For AFTER_ROLL eligibility
        state.setCurrentTurn(turn);

        PowerInstance power = createEligiblePower(window);

        assert !turn.isPowerUsedThisTurn() : "Precondition: not used yet";
        assert !power.isConsumed() : "Precondition: not consumed";

        ActivationResult result = powerEngine.activatePower(state, turn, player, power, null);

        assert result.isSuccess() : "Activation should succeed, got: " + result;
        assert turn.isPowerUsedThisTurn() : "powerUsedThisTurn should be true after success";
        assert power.isConsumed() : "power.consumed should be true after success";
    }

    // ========== Property 19: Failed Power Activation (Effect Rejected) ==========

    /**
     * Property 19: Failed activation — powerUsedThisTurn=true, consumed=false, state unchanged.
     * <p>
     * When prerequisites pass but effect fails, the caller uses handleFailedActivation to:
     * (a) keep powerUsedThisTurn = true
     * (b) set power.consumed = false
     * (c) GameState must be unchanged (no partial mutations)
     * <p>
     * <b>Validates: Requirements 10.3</b>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 19: Failed power activation")
    void failedActivationKeepsTurnFlagButUndoesConsumption(
            @ForAll("timingWindows") TimingWindow window) {

        Player player = createPlayerWithPieceOnBoard();
        GameState state = createGameState(player);
        TurnState turn = new TurnState(player);
        turn.setPhase(matchingPhase(window));
        turn.setDiceResult(4);
        state.setCurrentTurn(turn);

        PowerInstance power = createEligiblePower(window);

        // Capture pre-activation piece position
        PieceLocation originalLocation = player.getPieces()[0].getLocation();

        // Activate (passes prerequisites)
        ActivationResult result = powerEngine.activatePower(state, turn, player, power, null);
        assert result.isSuccess() : "Precondition: activation passes prerequisites";

        // Simulate effect failure — caller invokes handleFailedActivation
        powerEngine.handleFailedActivation(power);

        // Verify post-failure state
        assert turn.isPowerUsedThisTurn()
                : "powerUsedThisTurn must remain true (opportunity consumed)";
        assert !power.isConsumed()
                : "power.consumed must be false (power retained for future turns)";
        // Game state unchanged (piece still at original location)
        assert player.getPieces()[0].getLocation().equals(originalLocation)
                : "GameState must be unchanged after failed activation";
    }

    // ========== Property 20: Power Activation Denial ==========

    /**
     * Property 20: Activation denial — no state change when consumed.
     * <p>
     * <b>Validates: Requirements 9.4, 9.5, 9.7</b>
     */
    @Property(tries = 50)
    @Tag("Feature: hidden-powers-ludo, Property 20: Activation denial")
    void denialWhenConsumed(@ForAll("timingWindows") TimingWindow window) {
        Player player = createPlayerWithPieceOnBoard();
        GameState state = createGameState(player);
        TurnState turn = new TurnState(player);
        turn.setPhase(matchingPhase(window));
        turn.setDiceResult(4);
        state.setCurrentTurn(turn);

        PowerInstance power = createEligiblePower(window);
        power.setConsumed(true); // Already consumed

        ActivationResult result = powerEngine.activatePower(state, turn, player, power, null);

        assert !result.isSuccess() : "Should be denied when consumed";
        assert result.getAvailabilityStatus() == PowerAvailability.CONSUMED;
        assert !turn.isPowerUsedThisTurn() : "No state change on denial";
    }

    /**
     * Property 20: Activation denial — no state change when already used this turn.
     * <p>
     * <b>Validates: Requirements 9.5, 9.7</b>
     */
    @Property(tries = 50)
    @Tag("Feature: hidden-powers-ludo, Property 20: Activation denial")
    void denialWhenAlreadyUsedThisTurn(@ForAll("timingWindows") TimingWindow window) {
        Player player = createPlayerWithPieceOnBoard();
        GameState state = createGameState(player);
        TurnState turn = new TurnState(player);
        turn.setPhase(matchingPhase(window));
        turn.setDiceResult(4);
        turn.setPowerUsedThisTurn(true); // Already used
        state.setCurrentTurn(turn);

        PowerInstance power = createEligiblePower(window);

        ActivationResult result = powerEngine.activatePower(state, turn, player, power, null);

        assert !result.isSuccess() : "Should be denied when already used this turn";
        assert power.isConsumed() == false : "Power should remain unconsumed";
    }

    /**
     * Property 20: Activation denial — no state change when ineligible.
     * <p>
     * <b>Validates: Requirements 9.5, 9.7</b>
     */
    @Property(tries = 50)
    @Tag("Feature: hidden-powers-ludo, Property 20: Activation denial")
    void denialWhenIneligible(@ForAll("timingWindows") TimingWindow window) {
        // Player has NO pieces on shared path → PLAYER_HAS_PIECE(SHARED_PATH) fails
        Player player = new Player(PlayerColor.RED);
        Player opponent = new Player(PlayerColor.BLUE);
        opponent.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));
        GameState state = createGameState(player, opponent);
        TurnState turn = new TurnState(player);
        turn.setPhase(matchingPhase(window));
        turn.setDiceResult(4);
        state.setCurrentTurn(turn);

        // Power requires PLAYER_HAS_PIECE at SHARED_PATH
        PowerDefinition def = new PowerDefinition();
        def.setTimingWindow(window);
        LeafCondition condition = new LeafCondition("PLAYER_HAS_PIECE",
                Map.of("location", "SHARED_PATH"));
        def.setEligibilityRules(new EligibilityRules(condition));
        PowerInstance power = new PowerInstance(def);

        ActivationResult result = powerEngine.activatePower(state, turn, player, power, null);

        assert !result.isSuccess() : "Should be denied when ineligible";
        assert result.getAvailabilityStatus() == PowerAvailability.UNAVAILABLE_CONDITION_UNMET;
        assert !turn.isPowerUsedThisTurn() : "No state change on denial";
        assert !power.isConsumed() : "Power not consumed on denial";
    }

    /**
     * Property 20: Activation denial — no state change when permanently unusable.
     * <p>
     * <b>Validates: Requirements 9.4, 9.7</b>
     */
    @Property(tries = 50)
    @Tag("Feature: hidden-powers-ludo, Property 20: Activation denial")
    void denialWhenPermanentlyUnusable(@ForAll("timingWindows") TimingWindow window) {
        Player player = createPlayerWithPieceOnBoard();
        GameState state = createGameState(player);
        TurnState turn = new TurnState(player);
        turn.setPhase(matchingPhase(window));
        turn.setDiceResult(4);
        state.setCurrentTurn(turn);

        PowerInstance power = createEligiblePower(window);
        power.setPermanentlyUnusable(true);

        ActivationResult result = powerEngine.activatePower(state, turn, player, power, null);

        assert !result.isSuccess() : "Should be denied when permanently unusable";
        assert result.getAvailabilityStatus() == PowerAvailability.PERMANENTLY_UNUSABLE;
        assert !turn.isPowerUsedThisTurn() : "No state change on denial";
        assert !power.isConsumed() : "Power not consumed on denial";
    }

    // ========== Property 21: One Power Per Turn Across All Windows ==========

    /**
     * Property 21: One power per turn across all windows.
     * <p>
     * After using a BEFORE_ROLL power, AFTER_ROLL and INSTEAD_OF_MOVE are denied.
     * After using an AFTER_ROLL power, INSTEAD_OF_MOVE is denied.
     * Bonus turn resets powerUsedThisTurn=false.
     * <p>
     * <b>Validates: Requirements 9.5, 9.7</b>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 21: One power per turn across all windows")
    void onePowerPerTurnAcrossAllWindows(@ForAll("timingWindows") TimingWindow firstWindow) {
        Player player = createPlayerWithPieceOnBoard();
        GameState state = createGameState(player);
        TurnState turn = new TurnState(player);
        turn.setDiceResult(4);
        state.setCurrentTurn(turn);

        // Activate a power in the first window
        turn.setPhase(matchingPhase(firstWindow));
        PowerInstance firstPower = createEligiblePower(firstWindow);
        ActivationResult firstResult = powerEngine.activatePower(
                state, turn, player, firstPower, null);
        assert firstResult.isSuccess() : "First activation should succeed";

        // Try to activate in subsequent windows — should all be denied
        TimingWindow[] allWindows = TimingWindow.values();
        for (TimingWindow nextWindow : allWindows) {
            turn.setPhase(matchingPhase(nextWindow));
            PowerInstance secondPower = createEligiblePower(nextWindow);
            ActivationResult secondResult = powerEngine.activatePower(
                    state, turn, player, secondPower, null);
            assert !secondResult.isSuccess()
                    : "Second activation in " + nextWindow + " should be denied "
                      + "(first was " + firstWindow + ")";
        }
    }

    /**
     * Property 21: Bonus turn resets powerUsedThisTurn, allowing a new activation.
     * <p>
     * <b>Validates: Requirements 9.5</b>
     */
    @Property(tries = 50)
    @Tag("Feature: hidden-powers-ludo, Property 21: One power per turn across all windows")
    void bonusTurnResetsPowerUsedFlag(@ForAll("timingWindows") TimingWindow window) {
        Player player = createPlayerWithPieceOnBoard();
        GameState state = createGameState(player);
        TurnState turn = new TurnState(player);
        turn.setDiceResult(4);
        turn.setPhase(matchingPhase(window));
        state.setCurrentTurn(turn);

        // Activate first power
        PowerInstance firstPower = createEligiblePower(window);
        ActivationResult firstResult = powerEngine.activatePower(
                state, turn, player, firstPower, null);
        assert firstResult.isSuccess() : "First activation should succeed";
        assert turn.isPowerUsedThisTurn() : "Flag should be set after first activation";

        // Simulate bonus turn: reset powerUsedThisTurn
        turn.setPowerUsedThisTurn(false);

        // Second power should now be activatable
        PowerInstance secondPower = createEligiblePower(window);
        ActivationResult secondResult = powerEngine.activatePower(
                state, turn, player, secondPower, null);
        assert secondResult.isSuccess()
                : "Activation after bonus turn reset should succeed, got: " + secondResult;
    }

    // ========== Arbitraries ==========

    @Provide
    Arbitrary<TimingWindow> timingWindows() {
        return Arbitraries.of(TimingWindow.values());
    }

    @Provide
    Arbitrary<TurnPhase> turnPhases() {
        return Arbitraries.of(TurnPhase.values());
    }

    @Provide
    Arbitrary<TurnPhase> nonMatchingPhases() {
        // Return phases that don't match any timing window directly
        // (DICE_ROLL, MOVE_EXECUTION, CAPTURE_CHECK, TURN_END) plus some that mismatch
        return Arbitraries.of(TurnPhase.values());
    }

    // ========== Helpers ==========

    /**
     * Returns the TurnPhase that corresponds to the given TimingWindow.
     */
    private TurnPhase matchingPhase(TimingWindow window) {
        return switch (window) {
            case BEFORE_ROLL -> TurnPhase.BEFORE_ROLL;
            case AFTER_ROLL -> TurnPhase.AFTER_ROLL;
            case INSTEAD_OF_MOVE -> TurnPhase.MOVEMENT;
        };
    }

    /**
     * Creates a player with at least one piece on the shared path (for eligibility).
     */
    private Player createPlayerWithPieceOnBoard() {
        Player player = new Player(PlayerColor.RED);
        player.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));
        return player;
    }

    /**
     * Creates a PowerInstance that is eligible (no eligibility rules = always eligible)
     * with the given timing window.
     */
    private PowerInstance createEligiblePower(TimingWindow window) {
        PowerDefinition def = new PowerDefinition();
        def.setTimingWindow(window);
        // No eligibility rules → always eligible
        def.setEligibilityRules(null);
        return new PowerInstance(def);
    }

    private GameState createGameState(Player... players) {
        Board board = new Board();
        List<Player> playerList = new ArrayList<>(Arrays.asList(players));
        // Ensure at least 2 players for valid GameState
        while (playerList.size() < 2) {
            PlayerColor[] colors = PlayerColor.values();
            for (PlayerColor c : colors) {
                boolean used = playerList.stream().anyMatch(p -> p.getColor() == c);
                if (!used) {
                    playerList.add(new Player(c));
                    break;
                }
            }
        }
        GameState state = new GameState(board, playerList);
        state.setCurrentTurn(new TurnState(playerList.get(0)));
        return state;
    }
}
