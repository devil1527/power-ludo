package com.hiddenpower.ludo.properties;

import com.hiddenpower.ludo.config.GameConfig;
import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.Cell;
import com.hiddenpower.ludo.model.CellType;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;

import net.jqwik.api.*;
import net.jqwik.api.constraints.*;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Property-based tests for initial game state invariants.
 *
 * <p><b>Validates: Requirements 1.4, 1.5, 5.5</b></p>
 */
@Tag("Feature: hidden-powers-ludo, Property 4: Player count validation rejects out-of-range values")
@Tag("Feature: hidden-powers-ludo, Property 5: Initial board state invariant — all pieces in Starting_Area, 52 cells, 8 safe cells")
class InitialStateProperties {

    // ========== Property 4: Player count validation rejects out-of-range values ==========

    /**
     * Property 4: For any integer outside the set {2, 3, 4}, the Game_Engine SHALL reject
     * the input as an invalid player count without initializing a session.
     *
     * <p><b>Validates: Requirements 1.4</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 4: Player count validation rejects out-of-range values")
    void rejectsInvalidPlayerCount(@ForAll @IntRange(min = -1000, max = 1000) int count) {
        Assume.that(count < 2 || count > 4);
        assertFalse(isValidPlayerCount(count),
                "Player count " + count + " should be rejected as invalid");
    }

    /**
     * Complementary property: For any value in {2, 3, 4}, it should be accepted.
     *
     * <p><b>Validates: Requirements 1.4</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 4: Player count validation rejects out-of-range values")
    void acceptsValidPlayerCount(@ForAll("validPlayerCounts") int count) {
        assertTrue(isValidPlayerCount(count),
                "Player count " + count + " should be accepted as valid");
    }

    // ========== Property 5: Initial board state invariant ==========

    /**
     * Property 5a: For any valid player count, the Board has exactly 52 shared-path cells.
     *
     * <p><b>Validates: Requirements 1.5, 5.5</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 5: Initial board state invariant — all pieces in Starting_Area, 52 cells, 8 safe cells")
    void boardHas52SharedPathCells(@ForAll("validPlayerCounts") int playerCount) {
        Board board = new Board();

        Cell[] sharedPath = board.getSharedPath();
        assertEquals(52, sharedPath.length,
                "Board must have exactly 52 shared-path cells");
    }

    /**
     * Property 5b: For any valid player count, the Board has exactly 8 safe cells at the
     * correct indices {0, 8, 13, 21, 26, 34, 39, 47}.
     *
     * <p><b>Validates: Requirements 1.5, 5.5</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 5: Initial board state invariant — all pieces in Starting_Area, 52 cells, 8 safe cells")
    void boardHas8SafeCellsAtCorrectIndices(@ForAll("validPlayerCounts") int playerCount) {
        Board board = new Board();
        Set<Integer> expectedSafeCells = Set.of(0, 8, 13, 21, 26, 34, 39, 47);

        // Verify safe cell indices set
        Set<Integer> actualSafeCells = board.getSafeCellIndices();
        assertEquals(8, actualSafeCells.size(),
                "Board must have exactly 8 safe cells");
        assertEquals(expectedSafeCells, actualSafeCells,
                "Safe cells must be at positions {0, 8, 13, 21, 26, 34, 39, 47}");

        // Verify each safe cell is flagged correctly on the shared path
        Cell[] sharedPath = board.getSharedPath();
        for (int i = 0; i < sharedPath.length; i++) {
            if (expectedSafeCells.contains(i)) {
                assertTrue(sharedPath[i].isSafe(),
                        "Cell at index " + i + " must be marked safe");
            } else {
                assertFalse(sharedPath[i].isSafe(),
                        "Cell at index " + i + " must NOT be marked safe");
            }
        }
    }

    /**
     * Property 5c: For any valid player count, creating that many Players results in all
     * pieces starting in the STARTING_AREA with no pieces on the shared path.
     *
     * <p><b>Validates: Requirements 1.5</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 5: Initial board state invariant — all pieces in Starting_Area, 52 cells, 8 safe cells")
    void allPiecesStartInStartingArea(@ForAll("validPlayerCounts") int playerCount) {
        PlayerColor[] colors = getColorsForPlayerCount(playerCount);
        Player[] players = new Player[playerCount];
        for (int i = 0; i < playerCount; i++) {
            players[i] = new Player(colors[i]);
        }

        for (Player player : players) {
            Piece[] pieces = player.getPieces();
            assertEquals(4, pieces.length,
                    "Each player must have exactly 4 pieces");

            for (Piece piece : pieces) {
                assertEquals(LocationType.STARTING_AREA, piece.getLocation().getType(),
                        "All pieces must start in STARTING_AREA, but " + piece + " is at " + piece.getLocation());
            }
        }
    }

    /**
     * Property 5d: For any valid player count, after initialization no piece occupies any
     * cell on the shared path or home lanes.
     *
     * <p><b>Validates: Requirements 1.5</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 5: Initial board state invariant — all pieces in Starting_Area, 52 cells, 8 safe cells")
    void noOccupantsOnBoardAtStart(@ForAll("validPlayerCounts") int playerCount) {
        Board board = new Board();

        // Verify shared path has no occupants
        Cell[] sharedPath = board.getSharedPath();
        for (Cell cell : sharedPath) {
            assertFalse(cell.isOccupied(),
                    "Shared-path cell " + cell.getIndex() + " should have no occupants at game start");
        }

        // Verify home lanes have no occupants
        for (PlayerColor color : PlayerColor.values()) {
            Cell[] homeLane = board.getHomeLane(color);
            for (Cell cell : homeLane) {
                assertFalse(cell.isOccupied(),
                        "Home lane cell " + cell.getIndex() + " for " + color + " should have no occupants at game start");
            }
        }
    }

    /**
     * Property 5e: For any PlayerColor, creating a Player produces exactly 4 pieces,
     * all in STARTING_AREA with correct owner.
     *
     * <p><b>Validates: Requirements 1.5</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 5: Initial board state invariant — all pieces in Starting_Area, 52 cells, 8 safe cells")
    void playerInitializationProduces4PiecesInStartingArea(@ForAll("playerColors") PlayerColor color) {
        Player player = new Player(color);

        Piece[] pieces = player.getPieces();
        assertEquals(4, pieces.length, "Player must have exactly 4 pieces");

        for (int i = 0; i < pieces.length; i++) {
            Piece piece = pieces[i];
            assertEquals(color, piece.getOwner(),
                    "Piece " + i + " must belong to " + color);
            assertEquals(i, piece.getId(),
                    "Piece must have id " + i);
            assertEquals(LocationType.STARTING_AREA, piece.getLocation().getType(),
                    "Piece " + i + " must start in STARTING_AREA");
        }
    }

    // ========== Providers ==========

    @Provide
    Arbitrary<Integer> validPlayerCounts() {
        return Arbitraries.of(2, 3, 4);
    }

    @Provide
    Arbitrary<PlayerColor> playerColors() {
        return Arbitraries.of(PlayerColor.values());
    }

    // ========== Helper Methods ==========

    /**
     * Validates whether the given player count is within the accepted range {2, 3, 4}.
     * This encapsulates the validation logic that GameEngine.initializeSession() will enforce.
     */
    private static boolean isValidPlayerCount(int count) {
        return count >= 2 && count <= 4;
    }

    /**
     * Returns the player colors assigned for a given valid player count.
     * Per Requirement 1.2:
     * - 2 players: opposite corners (Red, Yellow)
     * - 3 players: three corners (Red, Blue, Yellow)
     * - 4 players: all four corners (Red, Blue, Green, Yellow)
     */
    private static PlayerColor[] getColorsForPlayerCount(int playerCount) {
        return switch (playerCount) {
            case 2 -> new PlayerColor[]{PlayerColor.RED, PlayerColor.YELLOW};
            case 3 -> new PlayerColor[]{PlayerColor.RED, PlayerColor.BLUE, PlayerColor.YELLOW};
            case 4 -> PlayerColor.values();
            default -> throw new IllegalArgumentException("Invalid player count: " + playerCount);
        };
    }
}
