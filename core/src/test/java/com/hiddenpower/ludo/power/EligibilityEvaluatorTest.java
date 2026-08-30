package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.LogicalOperator;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.TurnState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the EligibilityEvaluator covering leaf conditions,
 * compound evaluation, and permanent unusability.
 */
class EligibilityEvaluatorTest {

    private EligibilityEvaluator evaluator;
    private Player activator;
    private Player opponent;
    private GameState state;

    @BeforeEach
    void setUp() {
        evaluator = new EligibilityEvaluator();
        activator = new Player(PlayerColor.RED);
        opponent = new Player(PlayerColor.BLUE);
        state = new GameState(new Board(), List.of(activator, opponent));
        state.setCurrentTurn(new TurnState(activator));
    }

    @Nested
    @DisplayName("PLAYER_HAS_PIECE handler")
    class PlayerHasPieceTests {

        @Test
        void returnsTrueWhenPieceOnSharedPath() {
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

            LeafCondition condition = new LeafCondition("PLAYER_HAS_PIECE",
                    Map.of("location", "SHARED_PATH"));

            assertTrue(evaluator.evaluateNode(condition, state, activator));
        }

        @Test
        void returnsFalseWhenNoPieceOnSharedPath() {
            LeafCondition condition = new LeafCondition("PLAYER_HAS_PIECE",
                    Map.of("location", "SHARED_PATH"));

            assertFalse(evaluator.evaluateNode(condition, state, activator));
        }

        @Test
        void respectsExcludeParam() {
            // Piece on HOME_LANE should not satisfy PLAYER_HAS_PIECE(SHARED_PATH, exclude=HOME_LANE)
            // because it's not on SHARED_PATH at all
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.HOME_LANE, 3));

            LeafCondition condition = new LeafCondition("PLAYER_HAS_PIECE",
                    Map.of("location", "SHARED_PATH", "exclude", "HOME_LANE"));

            assertFalse(evaluator.evaluateNode(condition, state, activator));
        }
    }

    @Nested
    @DisplayName("OPPONENT_HAS_PIECE handler")
    class OpponentHasPieceTests {

        @Test
        void returnsTrueWhenOpponentHasPieceOnPath() {
            opponent.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 20));

            LeafCondition condition = new LeafCondition("OPPONENT_HAS_PIECE",
                    Map.of("location", "SHARED_PATH"));

            assertTrue(evaluator.evaluateNode(condition, state, activator));
        }

        @Test
        void returnsFalseWhenNoOpponentPieceOnPath() {
            LeafCondition condition = new LeafCondition("OPPONENT_HAS_PIECE",
                    Map.of("location", "SHARED_PATH"));

            assertFalse(evaluator.evaluateNode(condition, state, activator));
        }

        @Test
        void doesNotCountActivatorPieces() {
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));

            LeafCondition condition = new LeafCondition("OPPONENT_HAS_PIECE",
                    Map.of("location", "SHARED_PATH"));

            assertFalse(evaluator.evaluateNode(condition, state, activator));
        }
    }

    @Nested
    @DisplayName("DICE_ROLLED handler")
    class DiceRolledTests {

        @Test
        void returnsTrueWhenDiceRolled() {
            state.getCurrentTurn().setDiceResult(4);

            LeafCondition condition = new LeafCondition("DICE_ROLLED", Map.of());

            assertTrue(evaluator.evaluateNode(condition, state, activator));
        }

        @Test
        void returnsFalseWhenDiceNotRolled() {
            state.getCurrentTurn().setDiceResult(0);

            LeafCondition condition = new LeafCondition("DICE_ROLLED", Map.of());

            assertFalse(evaluator.evaluateNode(condition, state, activator));
        }
    }

    @Nested
    @DisplayName("PROXIMITY handler")
    class ProximityTests {

        @Test
        void returnsTrueWhenOpponentWithinRange() {
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));
            opponent.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 13));

            LeafCondition condition = new LeafCondition("PROXIMITY",
                    Map.of("withinCells", 5));

            assertTrue(evaluator.evaluateNode(condition, state, activator));
        }

        @Test
        void returnsFalseWhenOpponentOutOfRange() {
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));
            opponent.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 30));

            LeafCondition condition = new LeafCondition("PROXIMITY",
                    Map.of("withinCells", 5));

            assertFalse(evaluator.evaluateNode(condition, state, activator));
        }

        @Test
        void handlesCircularDistance() {
            // Position 50 and position 2 are 4 apart circularly (50→51→0→1→2)
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 50));
            opponent.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 2));

            LeafCondition condition = new LeafCondition("PROXIMITY",
                    Map.of("withinCells", 5));

            assertTrue(evaluator.evaluateNode(condition, state, activator));
        }
    }

    @Nested
    @DisplayName("NOT_LAST_REMAINING_PIECE handler")
    class NotLastRemainingPieceTests {

        @Test
        void returnsFalseWithOnlyOnePieceOnPath() {
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));

            LeafCondition condition = new LeafCondition("NOT_LAST_REMAINING_PIECE",
                    Map.of("location", "SHARED_PATH"));

            assertFalse(evaluator.evaluateNode(condition, state, activator));
        }

        @Test
        void returnsTrueWithTwoPiecesOnPath() {
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));
            activator.getPieces()[1].setLocation(new PieceLocation(LocationType.SHARED_PATH, 20));

            LeafCondition condition = new LeafCondition("NOT_LAST_REMAINING_PIECE",
                    Map.of("location", "SHARED_PATH"));

            assertTrue(evaluator.evaluateNode(condition, state, activator));
        }

        @Test
        void returnsFalseWithNoPiecesOnPath() {
            LeafCondition condition = new LeafCondition("NOT_LAST_REMAINING_PIECE",
                    Map.of("location", "SHARED_PATH"));

            assertFalse(evaluator.evaluateNode(condition, state, activator));
        }
    }

    @Nested
    @DisplayName("Compound condition evaluation")
    class CompoundConditionTests {

        @Test
        void andReturnsTrueWhenAllChildrenTrue() {
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));
            state.getCurrentTurn().setDiceResult(4);

            CompoundCondition and = new CompoundCondition(LogicalOperator.AND, List.of(
                    new LeafCondition("PLAYER_HAS_PIECE", Map.of("location", "SHARED_PATH")),
                    new LeafCondition("DICE_ROLLED", Map.of())
            ));

            assertTrue(evaluator.evaluateNode(and, state, activator));
        }

        @Test
        void andReturnsFalseWhenOneChildFalse() {
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));
            state.getCurrentTurn().setDiceResult(0);

            CompoundCondition and = new CompoundCondition(LogicalOperator.AND, List.of(
                    new LeafCondition("PLAYER_HAS_PIECE", Map.of("location", "SHARED_PATH")),
                    new LeafCondition("DICE_ROLLED", Map.of())
            ));

            assertFalse(evaluator.evaluateNode(and, state, activator));
        }

        @Test
        void orReturnsTrueWhenOneChildTrue() {
            // No piece on shared path, but dice is rolled
            state.getCurrentTurn().setDiceResult(3);

            CompoundCondition or = new CompoundCondition(LogicalOperator.OR, List.of(
                    new LeafCondition("PLAYER_HAS_PIECE", Map.of("location", "SHARED_PATH")),
                    new LeafCondition("DICE_ROLLED", Map.of())
            ));

            assertTrue(evaluator.evaluateNode(or, state, activator));
        }

        @Test
        void orReturnsFalseWhenAllChildrenFalse() {
            state.getCurrentTurn().setDiceResult(0);

            CompoundCondition or = new CompoundCondition(LogicalOperator.OR, List.of(
                    new LeafCondition("PLAYER_HAS_PIECE", Map.of("location", "SHARED_PATH")),
                    new LeafCondition("DICE_ROLLED", Map.of())
            ));

            assertFalse(evaluator.evaluateNode(or, state, activator));
        }

        @Test
        void notInvertsChild() {
            // DICE_ROLLED is false (diceResult = 0), so NOT(DICE_ROLLED) is true
            state.getCurrentTurn().setDiceResult(0);

            CompoundCondition not = new CompoundCondition(LogicalOperator.NOT, List.of(
                    new LeafCondition("DICE_ROLLED", Map.of())
            ));

            assertTrue(evaluator.evaluateNode(not, state, activator));
        }

        @Test
        void nestedCompoundConditions() {
            // AND(PLAYER_HAS_PIECE(SHARED_PATH), NOT(DICE_ROLLED))
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));
            state.getCurrentTurn().setDiceResult(0);

            CompoundCondition nested = new CompoundCondition(LogicalOperator.AND, List.of(
                    new LeafCondition("PLAYER_HAS_PIECE", Map.of("location", "SHARED_PATH")),
                    new CompoundCondition(LogicalOperator.NOT, List.of(
                            new LeafCondition("DICE_ROLLED", Map.of())
                    ))
            ));

            assertTrue(evaluator.evaluateNode(nested, state, activator));
        }
    }

    @Nested
    @DisplayName("isEligible via PowerDefinition")
    class IsEligibleTests {

        @Test
        void returnsTrueWhenNoRulesDefined() {
            PowerDefinition power = new PowerDefinition();
            // No eligibility rules → always eligible
            assertTrue(evaluator.isEligible(power, state, activator));
        }

        @Test
        void returnsTrueWhenConditionMet() {
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

            PowerDefinition power = new PowerDefinition();
            power.setEligibilityRules(new EligibilityRules(
                    new LeafCondition("PLAYER_HAS_PIECE", Map.of("location", "SHARED_PATH"))
            ));

            assertTrue(evaluator.isEligible(power, state, activator));
        }

        @Test
        void returnsFalseWhenConditionNotMet() {
            PowerDefinition power = new PowerDefinition();
            power.setEligibilityRules(new EligibilityRules(
                    new LeafCondition("PLAYER_HAS_PIECE", Map.of("location", "SHARED_PATH"))
            ));

            assertFalse(evaluator.isEligible(power, state, activator));
        }
    }

    @Nested
    @DisplayName("isPermanentlyUnusable")
    class PermanentUnusabilityTests {

        @Test
        void notPermanentWhenPiecesCanStillMoveToBoard() {
            // Activator has pieces in starting area (can move to board later)
            PowerDefinition power = new PowerDefinition();
            power.setEligibilityRules(new EligibilityRules(
                    new LeafCondition("PLAYER_HAS_PIECE", Map.of("location", "SHARED_PATH"))
            ));

            assertFalse(evaluator.isPermanentlyUnusable(power, state, activator));
        }

        @Test
        void permanentWhenAllOwnPiecesInFinalHome() {
            for (Piece p : activator.getPieces()) {
                p.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
            }

            PowerDefinition power = new PowerDefinition();
            power.setEligibilityRules(new EligibilityRules(
                    new LeafCondition("PLAYER_HAS_PIECE", Map.of("location", "SHARED_PATH"))
            ));

            assertTrue(evaluator.isPermanentlyUnusable(power, state, activator));
        }

        @Test
        void permanentWhenAllOpponentsEliminatedAndPowerNeedsOpponent() {
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));
            for (Piece p : opponent.getPieces()) {
                p.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
            }

            PowerDefinition power = new PowerDefinition();
            power.setEligibilityRules(new EligibilityRules(
                    new LeafCondition("OPPONENT_HAS_PIECE", Map.of("location", "SHARED_PATH"))
            ));

            assertTrue(evaluator.isPermanentlyUnusable(power, state, activator));
        }

        @Test
        void notPermanentWhenOnlyCurrentlyIneligible() {
            // Opponent has pieces in starting area (not on path) - currently ineligible
            // but opponent pieces CAN move to path in future
            PowerDefinition power = new PowerDefinition();
            power.setEligibilityRules(new EligibilityRules(
                    new LeafCondition("OPPONENT_HAS_PIECE", Map.of("location", "SHARED_PATH"))
            ));

            // Currently not eligible
            assertFalse(evaluator.isEligible(power, state, activator));
            // But NOT permanently unusable
            assertFalse(evaluator.isPermanentlyUnusable(power, state, activator));
        }

        @Test
        void notPermanentWhenNoRules() {
            PowerDefinition power = new PowerDefinition();
            assertFalse(evaluator.isPermanentlyUnusable(power, state, activator));
        }

        @Test
        void permanentForProximityWhenAllOpponentsEliminated() {
            activator.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));
            for (Piece p : opponent.getPieces()) {
                p.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
            }

            PowerDefinition power = new PowerDefinition();
            power.setEligibilityRules(new EligibilityRules(
                    new LeafCondition("PROXIMITY", Map.of("withinCells", 5))
            ));

            assertTrue(evaluator.isPermanentlyUnusable(power, state, activator));
        }
    }
}
