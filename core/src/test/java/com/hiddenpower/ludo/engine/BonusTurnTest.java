package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.TurnState;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for bonus turn logic: shouldGrantBonusTurn() and isThirdConsecutiveSix().
 * Validates Requirements 5.2 and 6.2.
 */
class BonusTurnTest {

    private GameEngine engine;

    @BeforeEach
    void setUp() {
        EventBus eventBus = new EventBus();
        MoveValidator moveValidator = new MoveValidator();
        engine = new GameEngine(new FixedDiceRoller(1), moveValidator, eventBus);
    }

    // ========== shouldGrantBonusTurn tests ==========

    @Test
    @DisplayName("Bonus granted on capture when dice is not 6")
    void shouldGrantBonusTurn_captureOccurred_diceNot6() {
        TurnState turn = new TurnState();
        turn.setDiceResult(3);
        turn.setConsecutiveSixCount(0);

        Piece captor = new Piece(PlayerColor.RED, 0);
        Piece captured = new Piece(PlayerColor.BLUE, 0);
        CaptureResult captureResult = CaptureResult.capture(List.of(captured), captor);

        assertTrue(engine.shouldGrantBonusTurn(turn, captureResult));
    }

    @Test
    @DisplayName("Bonus granted on rolling 6 without capture")
    void shouldGrantBonusTurn_rolled6_noCapture() {
        TurnState turn = new TurnState();
        turn.setDiceResult(6);
        turn.setConsecutiveSixCount(1); // first consecutive 6

        CaptureResult noCapture = CaptureResult.noCapture();

        assertTrue(engine.shouldGrantBonusTurn(turn, noCapture));
    }

    @Test
    @DisplayName("Bonus granted on rolling second consecutive 6 without capture")
    void shouldGrantBonusTurn_secondConsecutive6_noCapture() {
        TurnState turn = new TurnState();
        turn.setDiceResult(6);
        turn.setConsecutiveSixCount(2); // second consecutive 6

        CaptureResult noCapture = CaptureResult.noCapture();

        assertTrue(engine.shouldGrantBonusTurn(turn, noCapture));
    }

    @Test
    @DisplayName("No bonus on third consecutive 6 even without capture")
    void shouldGrantBonusTurn_thirdConsecutive6_noCapture() {
        TurnState turn = new TurnState();
        turn.setDiceResult(6);
        turn.setConsecutiveSixCount(3); // third consecutive 6

        CaptureResult noCapture = CaptureResult.noCapture();

        assertFalse(engine.shouldGrantBonusTurn(turn, noCapture));
    }

    @Test
    @DisplayName("No bonus on third consecutive 6 even WITH capture - third-6 rule takes precedence")
    void shouldGrantBonusTurn_thirdConsecutive6_withCapture() {
        TurnState turn = new TurnState();
        turn.setDiceResult(6);
        turn.setConsecutiveSixCount(3); // third consecutive 6

        Piece captor = new Piece(PlayerColor.RED, 0);
        Piece captured = new Piece(PlayerColor.BLUE, 0);
        CaptureResult captureResult = CaptureResult.capture(List.of(captured), captor);

        // Third-6 rule takes absolute precedence per Requirement 6.3
        assertFalse(engine.shouldGrantBonusTurn(turn, captureResult));
    }

    @Test
    @DisplayName("No bonus when dice is not 6 and no capture occurred")
    void shouldGrantBonusTurn_noCapture_diceNot6() {
        TurnState turn = new TurnState();
        turn.setDiceResult(4);
        turn.setConsecutiveSixCount(0);

        CaptureResult noCapture = CaptureResult.noCapture();

        assertFalse(engine.shouldGrantBonusTurn(turn, noCapture));
    }

    @Test
    @DisplayName("Bonus granted on both capture and rolling 6 (first 6)")
    void shouldGrantBonusTurn_captureAndRolled6() {
        TurnState turn = new TurnState();
        turn.setDiceResult(6);
        turn.setConsecutiveSixCount(1);

        Piece captor = new Piece(PlayerColor.RED, 0);
        Piece captured = new Piece(PlayerColor.BLUE, 0);
        CaptureResult captureResult = CaptureResult.capture(List.of(captured), captor);

        assertTrue(engine.shouldGrantBonusTurn(turn, captureResult));
    }

    // ========== isThirdConsecutiveSix tests ==========

    @Test
    @DisplayName("Not third consecutive 6 when count is 0")
    void isThirdConsecutiveSix_countZero() {
        TurnState turn = new TurnState();
        turn.setConsecutiveSixCount(0);

        assertFalse(engine.isThirdConsecutiveSix(turn));
    }

    @Test
    @DisplayName("Not third consecutive 6 when count is 1")
    void isThirdConsecutiveSix_countOne() {
        TurnState turn = new TurnState();
        turn.setConsecutiveSixCount(1);

        assertFalse(engine.isThirdConsecutiveSix(turn));
    }

    @Test
    @DisplayName("Not third consecutive 6 when count is 2")
    void isThirdConsecutiveSix_countTwo() {
        TurnState turn = new TurnState();
        turn.setConsecutiveSixCount(2);

        assertFalse(engine.isThirdConsecutiveSix(turn));
    }

    @Test
    @DisplayName("Is third consecutive 6 when count is exactly 3")
    void isThirdConsecutiveSix_countThree() {
        TurnState turn = new TurnState();
        turn.setConsecutiveSixCount(3);

        assertTrue(engine.isThirdConsecutiveSix(turn));
    }

    @Test
    @DisplayName("Is third consecutive 6 when count exceeds 3 (defensive)")
    void isThirdConsecutiveSix_countAboveThree() {
        TurnState turn = new TurnState();
        turn.setConsecutiveSixCount(5);

        assertTrue(engine.isThirdConsecutiveSix(turn));
    }
}
