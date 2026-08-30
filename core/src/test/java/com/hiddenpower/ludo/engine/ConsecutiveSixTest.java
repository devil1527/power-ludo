package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.TurnPhase;
import com.hiddenpower.ludo.model.TurnState;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for consecutive-six management (Task 3.8).
 * <p>
 * Validates Requirements 6.3 and 6.4:
 * - Rolling a 6 increments the counter
 * - Rolling non-6 resets the counter
 * - Counter persists across bonus turns within the same sequence
 * - Third consecutive 6 sets phase to TURN_END without movement
 * - State from previous rolls is not modified
 */
class ConsecutiveSixTest {

    private EventBus eventBus;
    private MoveValidator moveValidator;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        moveValidator = new MoveValidator();
    }

    // ========== Rolling a 6 increments the counter ==========

    @Test
    void rollDice_rolling6_incrementsPlayerConsecutiveSixCount() {
        GameEngine engine = createEngine(new FixedDiceRoller(6));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);

        Player activePlayer = state.getActivePlayer();
        assertEquals(0, activePlayer.getConsecutiveSixCount());

        engine.rollDice(state);

        assertEquals(1, activePlayer.getConsecutiveSixCount());
    }

    @Test
    void rollDice_rolling6_setsTurnStateConsecutiveSixCount() {
        GameEngine engine = createEngine(new FixedDiceRoller(6));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);

        engine.rollDice(state);

        TurnState turn = state.getCurrentTurn();
        assertEquals(1, turn.getConsecutiveSixCount());
    }

    @Test
    void rollDice_twoConsecutiveSixes_incrementsCounterToTwo() {
        // Simulate two consecutive 6 rolls (bonus turns in same sequence)
        GameEngine engine = createEngine(new FixedDiceRoller(6, 6));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);

        Player activePlayer = state.getActivePlayer();

        // First roll of 6
        engine.rollDice(state);
        assertEquals(1, activePlayer.getConsecutiveSixCount());
        assertEquals(1, state.getCurrentTurn().getConsecutiveSixCount());

        // Simulate bonus turn: reset phase to BEFORE_ROLL for next roll
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);

        // Second roll of 6
        engine.rollDice(state);
        assertEquals(2, activePlayer.getConsecutiveSixCount());
        assertEquals(2, state.getCurrentTurn().getConsecutiveSixCount());
    }

    // ========== Rolling non-6 resets the counter ==========

    @Test
    void rollDice_rollingNon6_resetsPlayerConsecutiveSixCount() {
        GameEngine engine = createEngine(new FixedDiceRoller(6, 3));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);

        Player activePlayer = state.getActivePlayer();

        // First roll is 6 — increment
        engine.rollDice(state);
        assertEquals(1, activePlayer.getConsecutiveSixCount());

        // Simulate bonus turn
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);

        // Second roll is 3 — reset
        engine.rollDice(state);
        assertEquals(0, activePlayer.getConsecutiveSixCount());
        assertEquals(0, state.getCurrentTurn().getConsecutiveSixCount());
    }

    @Test
    void rollDice_rollingNon6FromZero_remainsAtZero() {
        GameEngine engine = createEngine(new FixedDiceRoller(4));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);

        Player activePlayer = state.getActivePlayer();
        assertEquals(0, activePlayer.getConsecutiveSixCount());

        engine.rollDice(state);

        assertEquals(0, activePlayer.getConsecutiveSixCount());
        assertEquals(0, state.getCurrentTurn().getConsecutiveSixCount());
    }

    // ========== Counter persists across bonus turns within the same sequence ==========

    @Test
    void consecutiveSixCount_persistsAcrossBonusTurns() {
        // Simulates the full sequence: roll 6, bonus turn, roll 6, bonus turn, roll 6
        GameEngine engine = createEngine(new FixedDiceRoller(6, 6, 6));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);

        Player activePlayer = state.getActivePlayer();

        // First 6
        engine.rollDice(state);
        assertEquals(1, activePlayer.getConsecutiveSixCount());

        // Bonus turn (same player continues)
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);
        engine.rollDice(state);
        assertEquals(2, activePlayer.getConsecutiveSixCount());

        // Third 6 in the sequence
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);
        engine.rollDice(state);
        assertEquals(3, activePlayer.getConsecutiveSixCount());
        assertEquals(3, state.getCurrentTurn().getConsecutiveSixCount());
    }

    // ========== Third consecutive 6 sets phase to TURN_END without movement ==========

    @Test
    void handleThirdConsecutiveSix_setsPhaseToTurnEnd() {
        GameEngine engine = createEngine(new FixedDiceRoller(6, 6, 6));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);

        // Simulate three consecutive 6s
        engine.rollDice(state);
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);
        engine.rollDice(state);
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);
        engine.rollDice(state);

        // Confirm third 6 detected
        assertTrue(engine.isThirdConsecutiveSix(state.getCurrentTurn()));

        // Handle the third six
        engine.handleThirdConsecutiveSix(state);

        assertEquals(TurnPhase.TURN_END, state.getCurrentTurn().getPhase());
    }

    @Test
    void handleThirdConsecutiveSix_resetsConsecutiveSixCount() {
        GameEngine engine = createEngine(new FixedDiceRoller(6, 6, 6));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);

        Player activePlayer = state.getActivePlayer();

        engine.rollDice(state);
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);
        engine.rollDice(state);
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);
        engine.rollDice(state);

        engine.handleThirdConsecutiveSix(state);

        assertEquals(0, activePlayer.getConsecutiveSixCount());
        assertEquals(0, state.getCurrentTurn().getConsecutiveSixCount());
    }

    @Test
    void isThirdConsecutiveSix_returnsTrueWhenCountIsThree() {
        GameEngine engine = createEngine(new FixedDiceRoller(6));
        TurnState turn = new TurnState();
        turn.setConsecutiveSixCount(3);

        assertTrue(engine.isThirdConsecutiveSix(turn));
    }

    @Test
    void isThirdConsecutiveSix_returnsFalseWhenCountIsLessThanThree() {
        GameEngine engine = createEngine(new FixedDiceRoller(6));
        TurnState turn = new TurnState();

        turn.setConsecutiveSixCount(0);
        assertFalse(engine.isThirdConsecutiveSix(turn));

        turn.setConsecutiveSixCount(1);
        assertFalse(engine.isThirdConsecutiveSix(turn));

        turn.setConsecutiveSixCount(2);
        assertFalse(engine.isThirdConsecutiveSix(turn));
    }

    // ========== State from previous rolls is not modified ==========

    @Test
    void handleThirdConsecutiveSix_doesNotModifyPreviouslyMovedPieces() {
        GameEngine engine = createEngine(new FixedDiceRoller(6, 6, 6));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);

        Player activePlayer = state.getActivePlayer();
        Piece piece0 = activePlayer.getPieces()[0];
        Piece piece1 = activePlayer.getPieces()[1];

        // First roll of 6: move piece0 from starting area to entry cell
        engine.rollDice(state);
        engine.movePiece(state, piece0);
        PieceLocation piece0LocationAfterFirstMove = new PieceLocation(
                piece0.getLocation().getType(), piece0.getLocation().getCellIndex());

        // Second roll of 6: move piece1 from starting area to entry cell
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);
        engine.rollDice(state);
        engine.movePiece(state, piece1);
        PieceLocation piece1LocationAfterSecondMove = new PieceLocation(
                piece1.getLocation().getType(), piece1.getLocation().getCellIndex());

        // Third roll of 6
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);
        engine.rollDice(state);

        // Handle third consecutive six — should NOT move any piece
        assertTrue(engine.isThirdConsecutiveSix(state.getCurrentTurn()));
        engine.handleThirdConsecutiveSix(state);

        // Verify that piece0 and piece1 positions are unchanged (retained from rolls 1 and 2)
        assertEquals(piece0LocationAfterFirstMove.getType(), piece0.getLocation().getType());
        assertEquals(piece0LocationAfterFirstMove.getCellIndex(), piece0.getLocation().getCellIndex());
        assertEquals(piece1LocationAfterSecondMove.getType(), piece1.getLocation().getType());
        assertEquals(piece1LocationAfterSecondMove.getCellIndex(), piece1.getLocation().getCellIndex());
    }

    @Test
    void handleThirdConsecutiveSix_otherPlayersStateUnchanged() {
        GameEngine engine = createEngine(new FixedDiceRoller(6, 6, 6));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);

        Player opponent = state.getPlayers().get(1);
        // Place an opponent piece on shared path to confirm it's unaffected
        Piece opponentPiece = opponent.getPieces()[0];
        opponentPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 20));

        // Three rolls of 6
        engine.rollDice(state);
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);
        engine.rollDice(state);
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);
        engine.rollDice(state);

        engine.handleThirdConsecutiveSix(state);

        // Opponent's piece is completely unaffected
        assertEquals(LocationType.SHARED_PATH, opponentPiece.getLocation().getType());
        assertEquals(20, opponentPiece.getLocation().getCellIndex());
    }

    @Test
    void handleThirdConsecutiveSix_noMovementPerformed() {
        // Ensure that calling handleThirdConsecutiveSix does NOT move any piece
        GameEngine engine = createEngine(new FixedDiceRoller(6, 6, 6));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);

        Player activePlayer = state.getActivePlayer();

        // All pieces start in STARTING_AREA — don't move any on first two rolls
        // (simulating a scenario where we just track the counter)
        engine.rollDice(state);
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);
        engine.rollDice(state);
        state.getCurrentTurn().setPhase(TurnPhase.BEFORE_ROLL);
        engine.rollDice(state);

        // All pieces should still be in starting area
        engine.handleThirdConsecutiveSix(state);

        for (Piece piece : activePlayer.getPieces()) {
            assertEquals(LocationType.STARTING_AREA, piece.getLocation().getType());
        }
    }

    // ========== Helpers ==========

    private GameEngine createEngine(IDiceRoller diceRoller) {
        return new GameEngine(diceRoller, moveValidator, eventBus);
    }
}
