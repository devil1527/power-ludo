package com.hiddenpower.ludo.properties;

import com.hiddenpower.ludo.config.GameConfig;
import com.hiddenpower.ludo.engine.CaptureResult;
import com.hiddenpower.ludo.engine.GameEngine;
import com.hiddenpower.ludo.engine.FixedDiceRoller;
import com.hiddenpower.ludo.engine.MoveValidator;
import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.Cell;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;

import net.jqwik.api.*;
import net.jqwik.api.constraints.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Property-based tests for capture mechanics on non-safe cells.
 *
 * <p><b>Validates: Requirements 5.1, 5.4, 5.6</b></p>
 */
@Tag("Feature: hidden-powers-ludo, Property 12: Capture mechanics on non-safe cells")
class CaptureProperties {

    private static final Set<Integer> SAFE_CELLS = GameConfig.SAFE_CELL_INDICES;

    // ========== Property 12a: Capture on non-safe shared-path cells ==========

    /**
     * Property 12a: For any piece that lands on a NON-SAFE shared-path cell containing
     * opponent piece(s) that are NOT shielded/ghosted, capture SHOULD occur and all
     * such opponent pieces should be sent to Starting_Area.
     *
     * <p><b>Validates: Requirements 5.1</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 12: Capture mechanics on non-safe cells")
    void captureOccursOnNonSafeCellWithUnprotectedOpponent(
            @ForAll("nonSafeCellIndices") int cellIndex,
            @ForAll("twoDistinctColors") PlayerColor[] colors) {

        PlayerColor moverColor = colors[0];
        PlayerColor opponentColor = colors[1];

        Board board = new Board();
        GameEngine engine = createGameEngine();

        // Create players
        Player mover = new Player(moverColor);
        Player opponent = new Player(opponentColor);

        // Place mover's piece on the non-safe cell (simulates having just landed there)
        Piece movingPiece = mover.getPieces()[0];
        movingPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));

        // Place opponent's piece on the same cell (not shielded, not ghosted)
        Piece opponentPiece = opponent.getPieces()[0];
        opponentPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));

        List<Player> players = createPlayerList(mover, opponent);
        GameState state = new GameState(board, players);

        // Check capture — API uses movedPiece's current location to determine destination
        CaptureResult result = engine.checkCapture(state, movingPiece);

        assertTrue(result.isCaptureOccurred(),
                "Capture should occur on non-safe cell " + cellIndex +
                " when opponent piece is present and unprotected");
        assertTrue(result.getCapturedPieces().contains(opponentPiece),
                "Captured pieces should include the opponent piece at cell " + cellIndex);
        assertEquals(movingPiece, result.getCaptor(),
                "The captor should be the moving piece");
    }

    /**
     * Property 12a (multiple opponents): When multiple opponent pieces are on the same
     * non-safe cell, ALL non-shielded non-ghosted opponent pieces should be captured.
     *
     * <p><b>Validates: Requirements 5.1</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 12: Capture mechanics on non-safe cells")
    void captureAllOpponentPiecesOnNonSafeCell(
            @ForAll("nonSafeCellIndices") int cellIndex,
            @ForAll("twoDistinctColors") PlayerColor[] colors) {

        PlayerColor moverColor = colors[0];
        PlayerColor opponentColor = colors[1];

        Board board = new Board();
        GameEngine engine = createGameEngine();

        Player mover = new Player(moverColor);
        Player opponent = new Player(opponentColor);

        // Place mover's piece on the non-safe cell
        Piece movingPiece = mover.getPieces()[0];
        movingPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));

        // Place TWO opponent pieces on the same cell
        Piece opponentPiece1 = opponent.getPieces()[0];
        opponentPiece1.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));
        Piece opponentPiece2 = opponent.getPieces()[1];
        opponentPiece2.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));

        List<Player> players = createPlayerList(mover, opponent);
        GameState state = new GameState(board, players);

        CaptureResult result = engine.checkCapture(state, movingPiece);

        assertTrue(result.isCaptureOccurred(),
                "Capture should occur when multiple opponents are on non-safe cell " + cellIndex);
        assertTrue(result.getCapturedPieces().contains(opponentPiece1),
                "First opponent piece should be captured");
        assertTrue(result.getCapturedPieces().contains(opponentPiece2),
                "Second opponent piece should be captured");
        assertEquals(2, result.getCapturedPieces().size(),
                "Exactly 2 opponent pieces should be captured");
    }

    // ========== Property 12b: No capture on safe cells ==========

    /**
     * Property 12b: For any piece that lands on a SAFE cell, capture should NOT occur
     * regardless of opponent presence. Both pieces coexist on the cell.
     *
     * <p><b>Validates: Requirements 5.4</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 12: Capture mechanics on non-safe cells")
    void noCaptureOnSafeCell(
            @ForAll("safeCellIndices") int cellIndex,
            @ForAll("twoDistinctColors") PlayerColor[] colors) {

        PlayerColor moverColor = colors[0];
        PlayerColor opponentColor = colors[1];

        Board board = new Board();
        GameEngine engine = createGameEngine();

        Player mover = new Player(moverColor);
        Player opponent = new Player(opponentColor);

        // Place mover's piece on the safe cell
        Piece movingPiece = mover.getPieces()[0];
        movingPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));

        // Place opponent's piece on the same safe cell (not shielded, not ghosted)
        Piece opponentPiece = opponent.getPieces()[0];
        opponentPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));

        List<Player> players = createPlayerList(mover, opponent);
        GameState state = new GameState(board, players);

        CaptureResult result = engine.checkCapture(state, movingPiece);

        assertFalse(result.isCaptureOccurred(),
                "Capture should NOT occur on safe cell " + cellIndex +
                " even when opponent piece is present");
        assertTrue(result.getCapturedPieces().isEmpty(),
                "No pieces should be captured on a safe cell");
    }

    // ========== Property 12c: No capture in Home Lane ==========

    /**
     * Property 12c: For any piece in HOME_LANE, capture should NOT occur.
     * Opponent pieces can't be in another player's home lane, but the engine must
     * still return no-capture for any piece located in a HOME_LANE cell.
     *
     * <p><b>Validates: Requirements 5.6</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 12: Capture mechanics on non-safe cells")
    void noCaptureInHomeLane(
            @ForAll("playerColors") PlayerColor color,
            @ForAll @IntRange(min = 0, max = 5) int homeLaneIndex) {

        Board board = new Board();
        GameEngine engine = createGameEngine();

        Player mover = new Player(color);
        PlayerColor opponentColor = getOtherColor(color);
        Player opponent = new Player(opponentColor);

        // Place mover's piece in home lane
        Piece movingPiece = mover.getPieces()[0];
        movingPiece.setLocation(new PieceLocation(LocationType.HOME_LANE, homeLaneIndex));

        List<Player> players = createPlayerList(mover, opponent);
        GameState state = new GameState(board, players);

        CaptureResult result = engine.checkCapture(state, movingPiece);

        assertFalse(result.isCaptureOccurred(),
                "Capture should NEVER occur in HOME_LANE at index " + homeLaneIndex);
        assertTrue(result.getCapturedPieces().isEmpty(),
                "No pieces should be captured in HOME_LANE");
    }

    // ========== Property 12d: Shielded/Ghosted pieces are immune ==========

    /**
     * Property 12d (shielded): If opponent piece is shielded, it should NOT be captured
     * even on a non-safe cell.
     *
     * <p><b>Validates: Requirements 5.1, 5.4, 5.6</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 12: Capture mechanics on non-safe cells")
    void shieldedPieceIsNotCaptured(
            @ForAll("nonSafeCellIndices") int cellIndex,
            @ForAll("twoDistinctColors") PlayerColor[] colors) {

        PlayerColor moverColor = colors[0];
        PlayerColor opponentColor = colors[1];

        Board board = new Board();
        GameEngine engine = createGameEngine();

        Player mover = new Player(moverColor);
        Player opponent = new Player(opponentColor);

        // Place mover's piece on the non-safe cell
        Piece movingPiece = mover.getPieces()[0];
        movingPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));

        // Place opponent's piece on the same cell — SHIELDED
        Piece opponentPiece = opponent.getPieces()[0];
        opponentPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));
        opponentPiece.setShielded(true);
        opponentPiece.setShieldTurnsRemaining(2);

        List<Player> players = createPlayerList(mover, opponent);
        GameState state = new GameState(board, players);

        CaptureResult result = engine.checkCapture(state, movingPiece);

        // If ALL opponent pieces at the cell are shielded, no capture occurs
        assertFalse(result.isCaptureOccurred(),
                "Capture should NOT occur when opponent piece is shielded on non-safe cell " + cellIndex);
        assertFalse(result.getCapturedPieces().contains(opponentPiece),
                "Shielded opponent piece should not be in captured list");
    }

    /**
     * Property 12d (ghosted): If opponent piece is ghosted, it should NOT be captured
     * even on a non-safe cell.
     *
     * <p><b>Validates: Requirements 5.1, 5.4, 5.6</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 12: Capture mechanics on non-safe cells")
    void ghostedPieceIsNotCaptured(
            @ForAll("nonSafeCellIndices") int cellIndex,
            @ForAll("twoDistinctColors") PlayerColor[] colors) {

        PlayerColor moverColor = colors[0];
        PlayerColor opponentColor = colors[1];

        Board board = new Board();
        GameEngine engine = createGameEngine();

        Player mover = new Player(moverColor);
        Player opponent = new Player(opponentColor);

        // Place mover's piece on the non-safe cell
        Piece movingPiece = mover.getPieces()[0];
        movingPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));

        // Place opponent's piece on the same cell — GHOSTED
        Piece opponentPiece = opponent.getPieces()[0];
        opponentPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));
        opponentPiece.setGhosted(true);
        opponentPiece.setGhostTurnsRemaining(3);

        List<Player> players = createPlayerList(mover, opponent);
        GameState state = new GameState(board, players);

        CaptureResult result = engine.checkCapture(state, movingPiece);

        // If ALL opponent pieces at the cell are ghosted, no capture occurs
        assertFalse(result.isCaptureOccurred(),
                "Capture should NOT occur when opponent piece is ghosted on non-safe cell " + cellIndex);
        assertFalse(result.getCapturedPieces().contains(opponentPiece),
                "Ghosted opponent piece should not be in captured list");
    }

    /**
     * Property 12d (mixed): On a non-safe cell with both a shielded and an unprotected
     * opponent piece, only the unprotected piece should be captured.
     *
     * <p><b>Validates: Requirements 5.1, 5.4, 5.6</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 12: Capture mechanics on non-safe cells")
    void onlyUnprotectedPiecesCapturedWhenMixed(
            @ForAll("nonSafeCellIndices") int cellIndex,
            @ForAll("twoDistinctColors") PlayerColor[] colors) {

        PlayerColor moverColor = colors[0];
        PlayerColor opponentColor = colors[1];

        Board board = new Board();
        GameEngine engine = createGameEngine();

        Player mover = new Player(moverColor);
        Player opponent = new Player(opponentColor);

        // Place mover's piece on the non-safe cell
        Piece movingPiece = mover.getPieces()[0];
        movingPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));

        // Opponent piece 1 — shielded (immune)
        Piece shieldedPiece = opponent.getPieces()[0];
        shieldedPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));
        shieldedPiece.setShielded(true);
        shieldedPiece.setShieldTurnsRemaining(2);

        // Opponent piece 2 — unprotected (capturable)
        Piece unprotectedPiece = opponent.getPieces()[1];
        unprotectedPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, cellIndex));

        List<Player> players = createPlayerList(mover, opponent);
        GameState state = new GameState(board, players);

        CaptureResult result = engine.checkCapture(state, movingPiece);

        assertTrue(result.isCaptureOccurred(),
                "Capture should occur when at least one unprotected opponent piece is on the cell");
        assertTrue(result.getCapturedPieces().contains(unprotectedPiece),
                "Unprotected opponent piece should be captured");
        assertFalse(result.getCapturedPieces().contains(shieldedPiece),
                "Shielded opponent piece should NOT be captured");
        assertEquals(1, result.getCapturedPieces().size(),
                "Only the unprotected piece should be captured, not the shielded one");
    }

    // ========== Providers ==========

    @Provide
    Arbitrary<PlayerColor> playerColors() {
        return Arbitraries.of(PlayerColor.values());
    }

    /**
     * Generates non-safe cell indices on the shared path (0-51 excluding safe cells).
     */
    @Provide
    Arbitrary<Integer> nonSafeCellIndices() {
        List<Integer> nonSafe = new ArrayList<>();
        for (int i = 0; i < GameConfig.SHARED_PATH_SIZE; i++) {
            if (!SAFE_CELLS.contains(i)) {
                nonSafe.add(i);
            }
        }
        return Arbitraries.of(nonSafe);
    }

    /**
     * Generates safe cell indices from the set {0, 8, 13, 21, 26, 34, 39, 47}.
     */
    @Provide
    Arbitrary<Integer> safeCellIndices() {
        return Arbitraries.of(new ArrayList<>(SAFE_CELLS));
    }

    /**
     * Generates two distinct player colors for mover and opponent.
     */
    @Provide
    Arbitrary<PlayerColor[]> twoDistinctColors() {
        return Arbitraries.of(PlayerColor.values()).flatMap(first ->
                Arbitraries.of(PlayerColor.values())
                        .filter(second -> second != first)
                        .map(second -> new PlayerColor[]{first, second})
        );
    }

    // ========== Helpers ==========

    /**
     * Creates a GameEngine with a fixed dice roller and standard move validator.
     */
    private GameEngine createGameEngine() {
        return new GameEngine(new FixedDiceRoller(1), new MoveValidator(), new EventBus());
    }

    /**
     * Creates a player list with at least 2 players for a valid GameState.
     */
    private List<Player> createPlayerList(Player first, Player second) {
        List<Player> players = new ArrayList<>();
        players.add(first);
        players.add(second);
        return players;
    }

    /**
     * Returns a different player color from the given one.
     */
    private PlayerColor getOtherColor(PlayerColor color) {
        for (PlayerColor c : PlayerColor.values()) {
            if (c != color) {
                return c;
            }
        }
        return color;
    }
}
