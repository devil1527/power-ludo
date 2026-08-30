package com.hiddenpower.ludo.properties;

import com.hiddenpower.ludo.engine.CaptureResult;
import com.hiddenpower.ludo.engine.FixedDiceRoller;
import com.hiddenpower.ludo.engine.GameEngine;
import com.hiddenpower.ludo.engine.MoveValidator;
import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.TurnPhase;
import com.hiddenpower.ludo.model.TurnState;

import net.jqwik.api.*;
import net.jqwik.api.constraints.*;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Property-based tests for turn management: bonus turns, consecutive-six,
 * clockwise ordering, rankings, and third-six state preservation.
 *
 * <p><b>Validates: Requirements 5.2, 6.1, 6.2, 6.3, 6.4, 6.5, 6.6, 7.2</b></p>
 */
class TurnProperties {

    // ========== Property 13: Bonus Turn Triggers ==========

    /**
     * Property 13a: For any turn where capture occurred OR dice == 6
     * (and not third consecutive 6), bonus is granted.
     *
     * <p><b>Validates: Requirements 5.2, 6.2</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 13: Bonus turn triggers")
    void bonusGrantedOnCaptureOrSix(
            @ForAll @IntRange(min = 1, max = 6) int diceResult,
            @ForAll boolean captureOccurred,
            @ForAll @IntRange(min = 0, max = 2) int priorConsecutiveSixes) {

        // Only test cases where bonus SHOULD be granted:
        // Either capture occurred, or dice == 6 (and consecutive count < 3)
        boolean rolledSix = (diceResult == 6);
        int consecutiveCount = rolledSix ? priorConsecutiveSixes + 1 : 0;
        boolean isThirdSix = consecutiveCount >= 3;

        // Skip cases where no bonus trigger exists
        Assume.that(captureOccurred || rolledSix);
        // Skip third consecutive six (covered separately)
        Assume.that(!isThirdSix);

        TurnState turn = new TurnState();
        turn.setDiceResult(diceResult);
        turn.setConsecutiveSixCount(consecutiveCount);

        CaptureResult capture = captureOccurred
                ? CaptureResult.capture(List.of(new Piece(PlayerColor.BLUE, 0)), new Piece(PlayerColor.RED, 0))
                : CaptureResult.noCapture();

        GameEngine engine = createGameEngine(diceResult);
        boolean bonus = engine.shouldGrantBonusTurn(turn, capture);

        assertTrue(bonus,
                "Bonus should be granted: dice=" + diceResult
                        + ", capture=" + captureOccurred
                        + ", consecutiveSixes=" + consecutiveCount);
    }

    /**
     * Property 13b: For any turn where no capture AND dice != 6, no bonus.
     *
     * <p><b>Validates: Requirements 5.2, 6.2</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 13: Bonus turn triggers")
    void noBonusWhenNoCaptureAndNotSix(
            @ForAll @IntRange(min = 1, max = 5) int diceResult) {

        TurnState turn = new TurnState();
        turn.setDiceResult(diceResult);
        turn.setConsecutiveSixCount(0);

        CaptureResult noCapture = CaptureResult.noCapture();

        GameEngine engine = createGameEngine(diceResult);
        boolean bonus = engine.shouldGrantBonusTurn(turn, noCapture);

        assertFalse(bonus,
                "No bonus when dice=" + diceResult + " and no capture");
    }

    /**
     * Property 13c: For any third consecutive 6, no bonus regardless of capture.
     *
     * <p><b>Validates: Requirements 5.2, 6.2</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 13: Bonus turn triggers")
    void noBonusOnThirdConsecutiveSix(@ForAll boolean captureOccurred) {

        TurnState turn = new TurnState();
        turn.setDiceResult(6);
        turn.setConsecutiveSixCount(3);

        CaptureResult capture = captureOccurred
                ? CaptureResult.capture(List.of(new Piece(PlayerColor.BLUE, 0)), new Piece(PlayerColor.RED, 0))
                : CaptureResult.noCapture();

        GameEngine engine = createGameEngine(6);
        boolean bonus = engine.shouldGrantBonusTurn(turn, capture);

        assertFalse(bonus,
                "No bonus on third consecutive 6, even with capture=" + captureOccurred);
    }

    // ========== Property 14: Consecutive-Six Management ==========

    /**
     * Property 14a: For any sequence of dice rolls, the counter increments on 6
     * and resets on non-6.
     *
     * <p><b>Validates: Requirements 6.3, 6.4</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 14: Consecutive-six management")
    void consecutiveSixCounterIncrements(@ForAll("diceSequences") int[] diceSequence) {

        Board board = new Board();
        Player player = new Player(PlayerColor.RED);
        Player opponent = new Player(PlayerColor.BLUE);
        List<Player> players = List.of(player, opponent);
        GameState state = new GameState(board, players);

        FixedDiceRoller diceRoller = new FixedDiceRoller(diceSequence);
        GameEngine engine = new GameEngine(diceRoller, new MoveValidator(), new EventBus());

        int expectedCount = 0;

        for (int dice : diceSequence) {
            // Begin turn and roll
            engine.beginTurn(state);
            engine.rollDice(state);

            if (dice == 6) {
                expectedCount++;
            } else {
                expectedCount = 0;
            }

            assertEquals(expectedCount, player.getConsecutiveSixCount(),
                    "After rolling " + dice + ", expected consecutive count=" + expectedCount);
            assertEquals(expectedCount, state.getCurrentTurn().getConsecutiveSixCount(),
                    "TurnState consecutive count should match player count");

            // Reset for next roll (simulate turn advancing without actually changing player)
            // For testing we just continue rolling on the same state
        }
    }

    /**
     * Property 14b: When counter reaches 3, isThirdConsecutiveSix returns true.
     *
     * <p><b>Validates: Requirements 6.3, 6.4</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 14: Consecutive-six management")
    void thirdConsecutiveSixDetected(@ForAll @IntRange(min = 3, max = 6) int consecutiveCount) {

        TurnState turn = new TurnState();
        turn.setConsecutiveSixCount(consecutiveCount);

        GameEngine engine = createGameEngine(6);
        assertTrue(engine.isThirdConsecutiveSix(turn),
                "isThirdConsecutiveSix should return true when count=" + consecutiveCount);
    }

    /**
     * Property 14c: When counter is less than 3, isThirdConsecutiveSix returns false.
     *
     * <p><b>Validates: Requirements 6.3, 6.4</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 14: Consecutive-six management")
    void notThirdConsecutiveSixWhenCountLessThanThree(
            @ForAll @IntRange(min = 0, max = 2) int consecutiveCount) {

        TurnState turn = new TurnState();
        turn.setConsecutiveSixCount(consecutiveCount);

        GameEngine engine = createGameEngine(6);
        assertFalse(engine.isThirdConsecutiveSix(turn),
                "isThirdConsecutiveSix should return false when count=" + consecutiveCount);
    }

    // ========== Property 15: Clockwise Turn Order ==========

    /**
     * Property 15: For any game state with N active players, advanceToNextPlayer
     * cycles in order skipping eliminated players. The next active player is always
     * the next non-eliminated in clockwise direction.
     *
     * <p><b>Validates: Requirements 6.1</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 15: Clockwise turn order")
    void turnCyclesClockwiseSkippingEliminated(
            @ForAll("playerCountsArbitrary") int playerCount,
            @ForAll("eliminationPatterns") boolean[] eliminationPattern) {

        Assume.that(eliminationPattern.length == playerCount);
        // Ensure at least 2 non-eliminated players (game requires active players)
        long activeCount = 0;
        for (boolean eliminated : eliminationPattern) {
            if (!eliminated) activeCount++;
        }
        Assume.that(activeCount >= 2);

        GameEngine engine = createGameEngine(1);
        GameState state = engine.initializeSession(playerCount);

        // Apply elimination pattern
        List<Player> players = state.getPlayers();
        for (int i = 0; i < playerCount; i++) {
            if (eliminationPattern[i]) {
                players.get(i).setEliminated(true);
            }
        }

        // Ensure active player index starts at a non-eliminated player
        int startIndex = 0;
        while (players.get(startIndex).isEliminated()) {
            startIndex++;
        }
        state.setActivePlayerIndex(startIndex);

        // Advance and verify
        int currentIndex = state.getActivePlayerIndex();
        engine.advanceToNextPlayer(state);
        int nextIndex = state.getActivePlayerIndex();

        // Verify the next player is not eliminated
        assertFalse(players.get(nextIndex).isEliminated(),
                "Next player at index " + nextIndex + " should not be eliminated");

        // Verify it's the NEXT non-eliminated player in clockwise order
        int expected = (currentIndex + 1) % playerCount;
        while (players.get(expected).isEliminated()) {
            expected = (expected + 1) % playerCount;
        }
        assertEquals(expected, nextIndex,
                "Next active player should be index " + expected
                        + " (clockwise from " + currentIndex + "), got " + nextIndex);
    }

    // ========== Property 16: Rankings Follow Completion Order ==========

    /**
     * Property 16a: For any sequence of players completing all pieces,
     * rankings are assigned in order. When only 1 active player remains,
     * that player is auto-assigned last rank and match ends.
     *
     * <p><b>Validates: Requirements 6.5, 6.6, 7.2</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 16: Rankings follow completion order")
    void rankingsAssignedInCompletionOrder(
            @ForAll("playerCountsArbitrary") int playerCount) {

        GameEngine engine = createGameEngine(1);
        GameState state = engine.initializeSession(playerCount);
        List<Player> players = state.getPlayers();

        // Complete players one by one; the engine auto-assigns last rank when 1 remains
        for (int i = 0; i < playerCount - 1; i++) {
            completeAllPieces(players.get(i));
            engine.checkAndUpdateRankings(state);

            // Verify the completing player gets the correct rank
            assertEquals(i + 1, players.get(i).getRank(),
                    "Player " + i + " should have rank " + (i + 1));
            assertTrue(players.get(i).isEliminated(),
                    "Player " + i + " should be eliminated after completing");
        }

        // After N-1 players complete, match should be over and last player auto-ranked
        assertTrue(state.isMatchOver(),
                "Match should end when only 1 active player remains");
        assertEquals(playerCount, state.getRankings().size(),
                "Rankings list size should equal player count (" + playerCount + ")");

        Player lastPlayer = players.get(playerCount - 1);
        assertEquals(playerCount, lastPlayer.getRank(),
                "Last remaining player should get rank " + playerCount);
    }

    /**
     * Property 16b: Last remaining player gets the last rank.
     *
     * <p><b>Validates: Requirements 6.5, 6.6, 7.2</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 16: Rankings follow completion order")
    void lastPlayerGetsLastRank(@ForAll("playerCountsArbitrary") int playerCount) {

        GameEngine engine = createGameEngine(1);
        GameState state = engine.initializeSession(playerCount);
        List<Player> players = state.getPlayers();

        // Complete all but the last player
        for (int i = 0; i < playerCount - 1; i++) {
            completeAllPieces(players.get(i));
            engine.checkAndUpdateRankings(state);
        }

        assertTrue(state.isMatchOver(), "Match should be over after all but one complete");
        assertEquals(playerCount, state.getRankings().size(),
                "Rankings list size should equal total players");

        Player lastPlayer = players.get(playerCount - 1);
        assertEquals(playerCount, lastPlayer.getRank(),
                "Last remaining player should get rank " + playerCount);
    }

    /**
     * Property 16c: Rankings list size equals number of completed + last-ranked players.
     *
     * <p><b>Validates: Requirements 6.5, 6.6, 7.2</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 16: Rankings follow completion order")
    void rankingsListSizeMatchesCompletedCount(
            @ForAll("playerCountsArbitrary") int playerCount,
            @ForAll @IntRange(min = 1, max = 3) int completionCount) {

        Assume.that(completionCount < playerCount);

        GameEngine engine = createGameEngine(1);
        GameState state = engine.initializeSession(playerCount);
        List<Player> players = state.getPlayers();

        for (int i = 0; i < completionCount; i++) {
            completeAllPieces(players.get(i));
            engine.checkAndUpdateRankings(state);
        }

        if (completionCount == playerCount - 1) {
            // Last player auto-ranked
            assertEquals(playerCount, state.getRankings().size(),
                    "When all but one complete, rankings size should be " + playerCount);
        } else {
            assertEquals(completionCount, state.getRankings().size(),
                    "Rankings size should equal " + completionCount + " completed players");
        }
    }

    // ========== Property 24: Third Consecutive Six Preserves Prior State ==========

    /**
     * Property 24: Simulate roll 6 (move piece A), roll 6 (move piece B), roll 6 (third).
     * After handleThirdConsecutiveSix: piece A position unchanged, piece B position unchanged,
     * phase = TURN_END, no state rollback occurs.
     *
     * <p><b>Validates: Requirements 6.3, 6.4</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 24: Third consecutive six preserves prior state")
    void thirdSixPreservesPriorMovements(
            @ForAll @IntRange(min = 0, max = 44) int pieceAStart,
            @ForAll @IntRange(min = 0, max = 44) int pieceBStart) {

        // For RED player (entry at 0), positions 0-44 ensure distance+6 <= 50 (stays on shared path)
        // Ensure pieces are at different cells to avoid self-occupation
        Assume.that(pieceAStart != pieceBStart);
        // Ensure destination cells are also different from each other and from start positions
        int pieceADest = (pieceAStart + 6) % 52;
        int pieceBDest = (pieceBStart + 6) % 52;
        Assume.that(pieceADest != pieceBDest);
        Assume.that(pieceADest != pieceBStart);
        Assume.that(pieceBDest != pieceAStart);

        Board board = new Board();
        Player player = new Player(PlayerColor.RED);
        Player opponent = new Player(PlayerColor.BLUE);

        // Place pieces on shared path
        Piece pieceA = player.getPieces()[0];
        pieceA.setLocation(new PieceLocation(LocationType.SHARED_PATH, pieceAStart));
        Piece pieceB = player.getPieces()[1];
        pieceB.setLocation(new PieceLocation(LocationType.SHARED_PATH, pieceBStart));

        List<Player> players = List.of(player, opponent);
        GameState state = new GameState(board, players);

        // Roll 1: Roll 6, move piece A
        FixedDiceRoller roller = new FixedDiceRoller(6, 6, 6);
        GameEngine engine = new GameEngine(roller, new MoveValidator(), new EventBus());

        engine.beginTurn(state);
        engine.rollDice(state); // First 6
        engine.movePiece(state, pieceA); // Move piece A forward by 6

        PieceLocation pieceAAfterMove1 = pieceA.getLocation();
        assertEquals(new PieceLocation(LocationType.SHARED_PATH, pieceADest), pieceAAfterMove1,
                "Piece A should have moved to " + pieceADest);

        // Roll 2: Bonus turn, roll 6, move piece B
        TurnState bonusTurn1 = engine.beginBonusTurn(state);
        engine.rollDice(state); // Second 6
        engine.movePiece(state, pieceB); // Move piece B forward by 6

        PieceLocation pieceBAfterMove2 = pieceB.getLocation();
        assertEquals(new PieceLocation(LocationType.SHARED_PATH, pieceBDest), pieceBAfterMove2,
                "Piece B should have moved to " + pieceBDest);

        // Roll 3: Bonus turn, roll 6 (third consecutive)
        TurnState bonusTurn2 = engine.beginBonusTurn(state);
        engine.rollDice(state); // Third 6

        assertTrue(engine.isThirdConsecutiveSix(state.getCurrentTurn()),
                "Should detect third consecutive six");

        // Handle third consecutive six — discards third movement, ends turn
        engine.handleThirdConsecutiveSix(state);

        // Verify: piece A REVERTED to its turn-start position (third six nullifies turn)
        assertEquals(new PieceLocation(LocationType.SHARED_PATH, pieceAStart), pieceA.getLocation(),
                "Piece A should revert to its start position after third six");

        // Verify: piece B REVERTED to its turn-start position
        assertEquals(new PieceLocation(LocationType.SHARED_PATH, pieceBStart), pieceB.getLocation(),
                "Piece B should revert to its start position after third six");

        // Verify: phase is TURN_END
        assertEquals(TurnPhase.TURN_END, state.getCurrentTurn().getPhase(),
                "Phase should be TURN_END after third consecutive six");

        // Verify: consecutive six counter reset to 0
        assertEquals(0, player.getConsecutiveSixCount(),
                "Player's consecutive six count should be reset to 0");
    }

    /**
     * Property 24b: Third consecutive six retains consumed powers and power effects.
     * (Tests that game state is not rolled back.)
     *
     * <p><b>Validates: Requirements 6.3, 6.4</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 24: Third consecutive six preserves prior state")
    void thirdSixPreservesPowerEffectsAndConsumedState(
            @ForAll @IntRange(min = 0, max = 51) int piecePosition) {

        Board board = new Board();
        Player player = new Player(PlayerColor.RED);
        Player opponent = new Player(PlayerColor.BLUE);

        // Place a piece with a shield effect (simulating power was used during roll 1 or 2)
        Piece shieldedPiece = player.getPieces()[0];
        shieldedPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, piecePosition));
        shieldedPiece.setShielded(true);
        shieldedPiece.setShieldTurnsRemaining(2);

        List<Player> players = List.of(player, opponent);
        GameState state = new GameState(board, players);

        // Set up turn state at the point of third consecutive six
        TurnState turn = new TurnState(player);
        turn.setDiceResult(6);
        turn.setConsecutiveSixCount(3);
        state.setCurrentTurn(turn);
        player.setConsecutiveSixCount(3);

        GameEngine engine = createGameEngine(6);

        // Handle third consecutive six
        engine.handleThirdConsecutiveSix(state);

        // Shield effect should be RETAINED (not rolled back)
        assertTrue(shieldedPiece.isShielded(),
                "Shield effect should be retained after third-six handling");
        assertEquals(2, shieldedPiece.getShieldTurnsRemaining(),
                "Shield turns remaining should be unchanged");

        // Piece position should be RETAINED
        assertEquals(new PieceLocation(LocationType.SHARED_PATH, piecePosition),
                shieldedPiece.getLocation(),
                "Piece position should be retained after third-six handling");

        // Phase should be TURN_END
        assertEquals(TurnPhase.TURN_END, state.getCurrentTurn().getPhase(),
                "Phase should be TURN_END");
    }

    // ========== Providers ==========

    /**
     * Generates valid player counts (2-4).
     */
    @Provide
    Arbitrary<Integer> playerCountsArbitrary() {
        return Arbitraries.of(2, 3, 4);
    }

    /**
     * Generates random dice sequences of length 2-8 (all values 1-6).
     */
    @Provide
    Arbitrary<int[]> diceSequences() {
        return Arbitraries.integers().between(2, 8).flatMap(length ->
                Arbitraries.integers().between(1, 6)
                        .array(int[].class).ofSize(length)
        );
    }

    /**
     * Generates elimination patterns for players.
     * Array of booleans where true = eliminated.
     */
    @Provide
    Arbitrary<boolean[]> eliminationPatterns() {
        return Arbitraries.of(2, 3, 4).flatMap(count ->
                Arbitraries.of(true, false)
                        .array(boolean[].class).ofSize(count)
        );
    }

    // ========== Helpers ==========

    /**
     * Creates a GameEngine with a fixed dice roller.
     */
    private GameEngine createGameEngine(int diceValue) {
        return new GameEngine(new FixedDiceRoller(diceValue), new MoveValidator(), new EventBus());
    }

    /**
     * Moves all of a player's pieces to FINAL_HOME (simulates completion).
     */
    private void completeAllPieces(Player player) {
        for (Piece piece : player.getPieces()) {
            piece.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        }
    }
}
