package com.hiddenpower.ludo.properties;

import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.LogicalOperator;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.TurnState;
import com.hiddenpower.ludo.power.CompoundCondition;
import com.hiddenpower.ludo.power.ConditionNode;
import com.hiddenpower.ludo.power.EligibilityEvaluator;
import com.hiddenpower.ludo.power.EligibilityRules;
import com.hiddenpower.ludo.power.LeafCondition;
import com.hiddenpower.ludo.power.PowerDefinition;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Property-based tests for the generic eligibility engine.
 * <p>
 * Tests leaf conditions, compound conditions (AND, OR, NOT),
 * NOT_LAST_REMAINING_PIECE, and permanent unusability conservatism.
 * <p>
 * <b>Validates: Requirements 12.1, 12.3</b>
 */
public class EligibilityProperties {

    private final EligibilityEvaluator evaluator = new EligibilityEvaluator();

    // ========== Leaf Condition Properties ==========

    /**
     * PLAYER_HAS_PIECE returns true when activator has at least one piece at the specified location.
     * <b>Validates: Requirements 12.1</b>
     */
    @Property(tries = 100)
    void playerHasPieceIsTrueWhenPieceAtLocation(@ForAll("sharedPathPositions") int position) {
        Player activator = new Player(PlayerColor.RED);
        activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, position));

        GameState state = createGameState(activator);

        LeafCondition condition = new LeafCondition("PLAYER_HAS_PIECE",
                Map.of("location", "SHARED_PATH"));

        assert evaluator.evaluateNode(condition, state, activator);
    }

    /**
     * PLAYER_HAS_PIECE returns false when activator has no pieces at the specified location.
     * <b>Validates: Requirements 12.1</b>
     */
    @Property(tries = 50)
    void playerHasPieceIsFalseWhenNoPieceAtLocation() {
        Player activator = new Player(PlayerColor.RED);
        // All pieces remain in STARTING_AREA (default)

        GameState state = createGameState(activator);

        LeafCondition condition = new LeafCondition("PLAYER_HAS_PIECE",
                Map.of("location", "SHARED_PATH"));

        assert !evaluator.evaluateNode(condition, state, activator);
    }

    /**
     * OPPONENT_HAS_PIECE returns true when any opponent has a piece at the location.
     * <b>Validates: Requirements 12.1</b>
     */
    @Property(tries = 100)
    void opponentHasPieceIsTrueWhenOpponentPieceAtLocation(@ForAll("sharedPathPositions") int position) {
        Player activator = new Player(PlayerColor.RED);
        Player opponent = new Player(PlayerColor.BLUE);
        opponent.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, position));

        GameState state = createGameState(activator, opponent);

        LeafCondition condition = new LeafCondition("OPPONENT_HAS_PIECE",
                Map.of("location", "SHARED_PATH"));

        assert evaluator.evaluateNode(condition, state, activator);
    }

    /**
     * DICE_ROLLED returns true only when diceResult > 0.
     * <b>Validates: Requirements 12.1</b>
     */
    @Property(tries = 50)
    void diceRolledIsTrueWhenDiceResultPositive(@ForAll("diceValues") int diceValue) {
        Player activator = new Player(PlayerColor.RED);
        GameState state = createGameState(activator);
        TurnState turn = new TurnState(activator);
        turn.setDiceResult(diceValue);
        state.setCurrentTurn(turn);

        LeafCondition condition = new LeafCondition("DICE_ROLLED", Map.of());

        assert evaluator.evaluateNode(condition, state, activator);
    }

    /**
     * DICE_ROLLED returns false when diceResult is 0 (not yet rolled).
     * <b>Validates: Requirements 12.1</b>
     */
    @Property(tries = 10)
    void diceRolledIsFalseWhenDiceNotRolled() {
        Player activator = new Player(PlayerColor.RED);
        GameState state = createGameState(activator);
        TurnState turn = new TurnState(activator);
        turn.setDiceResult(0);
        state.setCurrentTurn(turn);

        LeafCondition condition = new LeafCondition("DICE_ROLLED", Map.of());

        assert !evaluator.evaluateNode(condition, state, activator);
    }

    // ========== Compound Condition Properties ==========

    /**
     * CompoundCondition AND: true only if ALL children are true.
     * <b>Validates: Requirements 12.1</b>
     */
    @Property(tries = 100)
    void compoundAndIsTrueOnlyIfAllChildrenTrue(@ForAll("booleanLists") List<Boolean> childResults) {
        if (childResults.isEmpty()) return;

        Player activator = new Player(PlayerColor.RED);
        GameState state = createGameState(activator);

        List<ConditionNode> children = createBooleanLeaves(childResults, activator);
        CompoundCondition andCondition = new CompoundCondition(LogicalOperator.AND, children);

        boolean expected = childResults.stream().allMatch(b -> b);
        boolean actual = evaluator.evaluateNode(andCondition, state, activator);

        assert expected == actual : "AND: expected " + expected + " but got " + actual
                + " for " + childResults;
    }

    /**
     * CompoundCondition OR: true if ANY child is true.
     * <b>Validates: Requirements 12.1</b>
     */
    @Property(tries = 100)
    void compoundOrIsTrueIfAnyChildTrue(@ForAll("booleanLists") List<Boolean> childResults) {
        if (childResults.isEmpty()) return;

        Player activator = new Player(PlayerColor.RED);
        GameState state = createGameState(activator);

        List<ConditionNode> children = createBooleanLeaves(childResults, activator);
        CompoundCondition orCondition = new CompoundCondition(LogicalOperator.OR, children);

        boolean expected = childResults.stream().anyMatch(b -> b);
        boolean actual = evaluator.evaluateNode(orCondition, state, activator);

        assert expected == actual : "OR: expected " + expected + " but got " + actual
                + " for " + childResults;
    }

    /**
     * CompoundCondition NOT: inverts the single child result.
     * <b>Validates: Requirements 12.1</b>
     */
    @Property(tries = 50)
    void compoundNotInvertsChild(@ForAll("booleans") boolean childValue) {
        Player activator = new Player(PlayerColor.RED);
        GameState state = createGameState(activator);

        List<ConditionNode> children = createBooleanLeaves(List.of(childValue), activator);
        CompoundCondition notCondition = new CompoundCondition(LogicalOperator.NOT, children);

        boolean actual = evaluator.evaluateNode(notCondition, state, activator);
        assert actual == !childValue : "NOT: expected " + (!childValue) + " but got " + actual;
    }

    // ========== NOT_LAST_REMAINING_PIECE ==========

    /**
     * NOT_LAST_REMAINING_PIECE: false when only 1 piece on board, true when 2+.
     * <b>Validates: Requirements 12.1</b>
     */
    @Property(tries = 50)
    void notLastRemainingPieceIsFalseWithOnlyOnePiece(@ForAll("sharedPathPositions") int position) {
        Player activator = new Player(PlayerColor.RED);
        // Place exactly 1 piece on shared path
        activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, position));
        // Others remain in starting area

        GameState state = createGameState(activator);

        LeafCondition condition = new LeafCondition("NOT_LAST_REMAINING_PIECE",
                Map.of("location", "SHARED_PATH"));

        assert !evaluator.evaluateNode(condition, state, activator);
    }

    /**
     * NOT_LAST_REMAINING_PIECE: true when 2+ pieces at the location.
     * <b>Validates: Requirements 12.1</b>
     */
    @Property(tries = 50)
    void notLastRemainingPieceIsTrueWithTwoOrMorePieces(
            @ForAll("sharedPathPositions") int pos1,
            @ForAll("sharedPathPositions") int pos2) {
        Player activator = new Player(PlayerColor.RED);
        activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, pos1));
        activator.getPieces()[1].setLocation(new PieceLocation(LocationType.SHARED_PATH, pos2));

        GameState state = createGameState(activator);

        LeafCondition condition = new LeafCondition("NOT_LAST_REMAINING_PIECE",
                Map.of("location", "SHARED_PATH"));

        assert evaluator.evaluateNode(condition, state, activator);
    }

    // ========== Permanent Unusability Conservatism ==========

    /**
     * Property 25: Permanent unusability is conservative — engine must NOT mark a power
     * permanently unusable merely because it isn't currently eligible.
     * <p>
     * Test: power with no current valid target but reachable future state
     * → NOT permanently unusable.
     * <b>Validates: Requirements 12.3</b>
     */
    @Property(tries = 100)
    void permanentUnusabilityIsConservative(@ForAll("sharedPathPositions") int position) {
        // Setup: activator has pieces in starting area (not on shared path),
        // so PLAYER_HAS_PIECE(SHARED_PATH) is false (currently ineligible),
        // but pieces CAN move to shared path in the future.
        Player activator = new Player(PlayerColor.RED);
        Player opponent = new Player(PlayerColor.BLUE);
        // Opponent has a piece on board (so opponent isn't eliminated)
        opponent.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, position));

        GameState state = createGameState(activator, opponent);

        // Power requires PLAYER_HAS_PIECE at SHARED_PATH — currently false
        LeafCondition condition = new LeafCondition("PLAYER_HAS_PIECE",
                Map.of("location", "SHARED_PATH"));
        EligibilityRules rules = new EligibilityRules(condition);
        PowerDefinition power = createPowerWithRules(rules);

        // Currently NOT eligible
        assert !evaluator.isEligible(power, state, activator);
        // But NOT permanently unusable (pieces can still move to shared path)
        assert !evaluator.isPermanentlyUnusable(power, state, activator);
    }

    /**
     * When all own pieces are in FINAL_HOME, power requiring own board piece IS permanently unusable.
     * <b>Validates: Requirements 12.3</b>
     */
    @Property(tries = 10)
    void permanentlyUnusableWhenAllPiecesInFinalHome() {
        Player activator = new Player(PlayerColor.RED);
        Player opponent = new Player(PlayerColor.BLUE);
        // Put all activator pieces in final home
        for (Piece p : activator.getPieces()) {
            p.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        }
        opponent.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        GameState state = createGameState(activator, opponent);

        LeafCondition condition = new LeafCondition("PLAYER_HAS_PIECE",
                Map.of("location", "SHARED_PATH"));
        EligibilityRules rules = new EligibilityRules(condition);
        PowerDefinition power = createPowerWithRules(rules);

        assert evaluator.isPermanentlyUnusable(power, state, activator);
    }

    /**
     * When all opponents are eliminated, power requiring opponent pieces IS permanently unusable.
     * <b>Validates: Requirements 12.3</b>
     */
    @Property(tries = 10)
    void permanentlyUnusableWhenAllOpponentsEliminated() {
        Player activator = new Player(PlayerColor.RED);
        Player opponent = new Player(PlayerColor.BLUE);
        // Put activator piece on board
        activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));
        // Put ALL opponent pieces in final home (eliminated)
        for (Piece p : opponent.getPieces()) {
            p.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        }

        GameState state = createGameState(activator, opponent);

        LeafCondition condition = new LeafCondition("OPPONENT_HAS_PIECE",
                Map.of("location", "SHARED_PATH"));
        EligibilityRules rules = new EligibilityRules(condition);
        PowerDefinition power = createPowerWithRules(rules);

        assert evaluator.isPermanentlyUnusable(power, state, activator);
    }

    // ========== Arbitraries ==========

    @Provide
    Arbitrary<Integer> sharedPathPositions() {
        return Arbitraries.integers().between(0, 51);
    }

    @Provide
    Arbitrary<Integer> diceValues() {
        return Arbitraries.integers().between(1, 6);
    }

    @Provide
    Arbitrary<List<Boolean>> booleanLists() {
        return Arbitraries.of(true, false).list().ofMinSize(1).ofMaxSize(5);
    }

    @Provide
    Arbitrary<Boolean> booleans() {
        return Arbitraries.of(true, false);
    }

    // ========== Helpers ==========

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

    private PowerDefinition createPowerWithRules(EligibilityRules rules) {
        PowerDefinition power = new PowerDefinition();
        power.setEligibilityRules(rules);
        return power;
    }

    /**
     * Creates leaf conditions that evaluate to the given boolean values.
     * Uses PLAYER_HAS_PIECE(SHARED_PATH) for true and PLAYER_HAS_PIECE(HOME_LANE) for false,
     * setting up the player state accordingly.
     */
    private List<ConditionNode> createBooleanLeaves(List<Boolean> values, Player activator) {
        // For compound tests, we use a trick: DICE_ROLLED evaluates based on turnState.diceResult.
        // true → place piece on shared path for PIECE_ON_LOCATION(SHARED_PATH)
        // false → check PIECE_ON_LOCATION(FINAL_HOME) when no piece is there
        //
        // Simpler approach: use a condition type we fully control.
        // Actually let's just manipulate player state for PIECE_ON_LOCATION checks:

        // We'll use different approach: for true conditions, use PIECE_ON_LOCATION with STARTING_AREA
        // (since by default all pieces are in STARTING_AREA it will be true).
        // For false conditions, use PIECE_ON_LOCATION with FINAL_HOME (no pieces there).
        List<ConditionNode> leaves = new ArrayList<>();
        for (boolean val : values) {
            if (val) {
                // STARTING_AREA is where pieces are by default → true
                leaves.add(new LeafCondition("PIECE_ON_LOCATION",
                        Map.of("location", "STARTING_AREA")));
            } else {
                // No pieces in FINAL_HOME by default → false
                leaves.add(new LeafCondition("PIECE_ON_LOCATION",
                        Map.of("location", "FINAL_HOME")));
            }
        }
        return leaves;
    }
}
