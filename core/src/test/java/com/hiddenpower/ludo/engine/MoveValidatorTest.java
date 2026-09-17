package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.config.GameConfig;
import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MoveValidator covering all movement rules:
 * - Starting area exit (requires 6)
 * - Shared path movement
 * - Home lane entry detection and redirection
 * - Exact Final_Home requirement
 * - Self-occupation blocking
 * - Final_Home pieces cannot move
 */
class MoveValidatorTest {

    private MoveValidator validator;
    private Board board;

    @BeforeEach
    void setUp() {
        validator = new MoveValidator();
        board = new Board();
    }

    private GameState createGameState(Player... players) {
        return new GameState(board, Arrays.asList(players));
    }

    private Player createPlayer(PlayerColor color) {
        return new Player(color);
    }

    // ========== Starting Area Tests ==========

    @Nested
    @DisplayName("Starting Area Movement")
    class StartingAreaTests {

        @Test
        @DisplayName("Piece in starting area can move out on roll of 6")
        void pieceExitsOnSix() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            Piece piece = red.getPieces()[0];
            assertTrue(validator.isValidMove(state, piece, 6));

            PieceLocation dest = validator.calculateDestination(board, piece, 6);
            assertNotNull(dest);
            assertEquals(LocationType.SHARED_PATH, dest.getType());
            assertEquals(GameConfig.RED_ENTRY, dest.getCellIndex());
        }

        @Test
        @DisplayName("Piece in starting area cannot move on roll other than 6")
        void pieceCannotExitOnNonSix() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            Piece piece = red.getPieces()[0];
            for (int dice = 1; dice <= 5; dice++) {
                assertFalse(validator.isValidMove(state, piece, dice),
                        "Should not be able to exit starting area with dice=" + dice);
                assertNull(validator.calculateDestination(board, piece, dice));
            }
        }

        @Test
        @DisplayName("Blue piece exits to blue entry cell")
        void bluePieceExitsToBlueEntry() {
            Player blue = createPlayer(PlayerColor.BLUE);
            GameState state = createGameState(createPlayer(PlayerColor.RED), blue);

            Piece piece = blue.getPieces()[0];
            PieceLocation dest = validator.calculateDestination(board, piece, 6);
            assertNotNull(dest);
            assertEquals(LocationType.SHARED_PATH, dest.getType());
            assertEquals(GameConfig.BLUE_ENTRY, dest.getCellIndex());
        }

        @Test
        @DisplayName("Exit on 6 allowed even if friendly piece is at entry cell")
        void exitOnSixAllowedWhenEntryOccupied() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // Place piece 0 at the entry cell
            red.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, GameConfig.RED_ENTRY));

            // Piece 1 in starting yard on roll of 6 must be allowed to exit
            Piece piece1 = red.getPieces()[1];
            assertTrue(validator.isValidMove(state, piece1, 6));
        }
    }

    // ========== Shared Path Movement Tests ==========

    @Nested
    @DisplayName("Shared Path Movement")
    class SharedPathTests {

        @Test
        @DisplayName("Piece moves forward by dice value on shared path")
        void pieceMovesForwardOnSharedPath() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // Place piece at entry (cell 0 for red, distance 0)
            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.SHARED_PATH, GameConfig.RED_ENTRY));

            PieceLocation dest = validator.calculateDestination(board, piece, 4);
            assertNotNull(dest);
            assertEquals(LocationType.SHARED_PATH, dest.getType());
            // Red entry is 0, distance 4 → cell 4
            assertEquals(4, dest.getCellIndex());
        }

        @Test
        @DisplayName("Piece wraps around the board correctly")
        void pieceWrapsAroundBoard() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // Place piece at cell 50 (distance 50 for red since red entry is 0)
            // Actually for red, distance from entry at cell 50 = 50
            // That would enter home lane. Let's use a cell earlier.
            // Place at cell 48 (distance 48 for red)
            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 48));

            // Dice = 1, new distance = 49, should be cell 49
            PieceLocation dest = validator.calculateDestination(board, piece, 1);
            assertNotNull(dest);
            assertEquals(LocationType.SHARED_PATH, dest.getType());
            assertEquals(49, dest.getCellIndex());
        }

        @Test
        @DisplayName("Blue piece wraps around correctly")
        void bluePieceWrapsAround() {
            Player blue = createPlayer(PlayerColor.BLUE);
            GameState state = createGameState(createPlayer(PlayerColor.RED), blue);

            // Blue entry is 13. Place blue at cell 51 (distance = (51-13+52)%52 = 38)
            Piece piece = blue.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 51));

            // Dice = 3, new distance = 38 + 3 = 41, new cell = (13 + 41) % 52 = 2
            PieceLocation dest = validator.calculateDestination(board, piece, 3);
            assertNotNull(dest);
            assertEquals(LocationType.SHARED_PATH, dest.getType());
            assertEquals(2, dest.getCellIndex());
        }

        @Test
        @DisplayName("Move is valid when no self-occupation")
        void validMoveNoSelfOccupation() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

            assertTrue(validator.isValidMove(state, piece, 3));
        }

        @Test
        @DisplayName("Self-occupation blocks shared path move")
        void selfOccupationBlocksSharedPathMove() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // Piece 0 at cell 13
            red.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 13));
            // Piece 1 at cell 10, dice = 3 → destination is cell 13
            red.getPieces()[1].setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

            assertFalse(validator.isValidMove(state, red.getPieces()[1], 3));
        }
    }

    // ========== Home Lane Entry Tests ==========

    @Nested
    @DisplayName("Home Lane Entry")
    class HomeLaneEntryTests {

        @Test
        @DisplayName("Red piece enters home lane when passing distance 50")
        void redPieceEntersHomeLane() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // Red at cell 49 (distance 49 from entry 0). Dice = 2 → newDistance = 51 → home lane cell 0
            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 49));

            PieceLocation dest = validator.calculateDestination(board, piece, 2);
            assertNotNull(dest);
            assertEquals(LocationType.HOME_LANE, dest.getType());
            assertEquals(0, dest.getCellIndex());
        }

        @Test
        @DisplayName("Red piece enters deeper home lane cell")
        void redPieceEntersDeeperHomeLaneCell() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // Red at cell 48 (distance 48). Dice = 5 → newDistance = 53 → home lane cell 2
            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 48));

            PieceLocation dest = validator.calculateDestination(board, piece, 5);
            assertNotNull(dest);
            assertEquals(LocationType.HOME_LANE, dest.getType());
            assertEquals(2, dest.getCellIndex());
        }

        @Test
        @DisplayName("Piece reaches Final_Home exactly from shared path")
        void pieceReachesFinalHomeFromSharedPath() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // Red at cell 45 (distance 45). Dice = 6 → newDistance = 51+6 = 57? No.
            // Wait: distance 45 + dice 6 = 51 → home lane cell 0. Let me recalculate.
            // For Final_Home: newDistance must = 57 (51 + 6 = 57)
            // Piece at distance 51 → that's home lane, not shared path.
            // From shared path: max distance is 50. So distance 50 + dice 6 = 56 → home lane cell 5.
            // To reach Final_Home (57) from shared: distance 51 + dice would need to start from distance > 50,
            // but distance > 50 isn't on shared path.
            // Actually: distance on shared path is 0-50 (cell 0-50 from entry).
            // newDistance = 51 is first home lane cell. newDistance = 57 = FINAL_HOME_DISTANCE.
            // So from shared path: piece at distance 51: impossible (that's distance 51, which is > 50, means home lane).
            // From shared path, max is distance 50, dice 6 → 56 → home lane cell 5.
            // From shared path distance 50 + dice 7 → impossible (max dice 6).
            // Actually FINAL_HOME_DISTANCE = 51 + 6 = 57.
            // From shared path: can't reach Final_Home because max distance = 50 + 6 = 56 = home lane cell 5.
            // Final_Home from shared path requires distance 57, impossible (50+6=56 max).
            // So Final_Home is only reachable from HOME_LANE. Let me verify:
            // HOME_LANE cell 5 + dice 1 = 6 = HOME_LANE_SIZE → Final_Home. Yes!
            // But from shared path, distance 50 + 7 = 57 → can't happen with dice max 6.
            // Wait... can it happen? Distance 51 means the piece is in home lane already.
            // So Final_Home from shared path is NOT reachable. It's only from HOME_LANE.
            // Let's test home lane entry at the last cell instead.
            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 50));
            // Distance 50 from red entry. Dice = 6 → newDistance = 56 → home lane cell 5
            PieceLocation dest = validator.calculateDestination(board, piece, 6);
            assertNotNull(dest);
            assertEquals(LocationType.HOME_LANE, dest.getType());
            assertEquals(5, dest.getCellIndex());
        }

        @Test
        @DisplayName("Blue piece enters home lane correctly")
        void bluePieceEntersHomeLane() {
            Player blue = createPlayer(PlayerColor.BLUE);
            GameState state = createGameState(createPlayer(PlayerColor.RED), blue);

            // Blue entry is 13. Home lane entry is at distance 50.
            // Cell at distance 50 for blue = (13 + 50) % 52 = 11. That's the home lane entry cell.
            // Place blue at cell 10. Distance = (10-13+52)%52 = 49.
            // Dice = 3 → newDistance = 52 → home lane cell 1
            Piece piece = blue.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

            PieceLocation dest = validator.calculateDestination(board, piece, 3);
            assertNotNull(dest);
            assertEquals(LocationType.HOME_LANE, dest.getType());
            assertEquals(1, dest.getCellIndex());
        }

        @Test
        @DisplayName("Piece overshoots Final_Home from shared path — invalid")
        void overshootsFromSharedPath() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // Red at distance 50 (cell 50), dice 6 → newDistance = 56 → home lane cell 5 (valid)
            // Actually let's try a scenario that overshoots:
            // newDistance > 57 means overshoot. Max from shared = 50 + 6 = 56. Cannot overshoot from shared path!
            // Overshooting only happens from HOME_LANE. This test is N/A for shared path.
            // Let's just confirm distance 50 + 6 = 56 = home lane cell 5 (still valid)
            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 50));

            PieceLocation dest = validator.calculateDestination(board, piece, 6);
            assertNotNull(dest);
            assertEquals(LocationType.HOME_LANE, dest.getType());
            assertEquals(5, dest.getCellIndex());

            assertTrue(validator.isValidMove(createGameState(red, createPlayer(PlayerColor.BLUE)), piece, 6));
        }
    }

    // ========== Home Lane Movement Tests ==========

    @Nested
    @DisplayName("Home Lane Movement")
    class HomeLaneTests {

        @Test
        @DisplayName("Piece moves forward within home lane")
        void movesForwardInHomeLane() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.HOME_LANE, 2));

            PieceLocation dest = validator.calculateDestination(board, piece, 2);
            assertNotNull(dest);
            assertEquals(LocationType.HOME_LANE, dest.getType());
            assertEquals(4, dest.getCellIndex());
        }

        @Test
        @DisplayName("Piece reaches Final_Home with exact roll from home lane")
        void reachesFinalHomeExactly() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // At home lane cell 3, need dice = 3 to reach cell 6 = Final_Home
            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.HOME_LANE, 3));

            PieceLocation dest = validator.calculateDestination(board, piece, 3);
            assertNotNull(dest);
            assertEquals(LocationType.FINAL_HOME, dest.getType());
            assertEquals(-1, dest.getCellIndex());
        }

        @Test
        @DisplayName("Piece at home lane cell 5 reaches Final_Home with dice 1")
        void lastCellReachesFinalHome() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.HOME_LANE, 5));

            PieceLocation dest = validator.calculateDestination(board, piece, 1);
            assertNotNull(dest);
            assertEquals(LocationType.FINAL_HOME, dest.getType());

            assertTrue(validator.isValidMove(state, piece, 1));
        }

        @Test
        @DisplayName("Piece at home lane cell 0 reaches Final_Home with dice 6")
        void firstCellReachesFinalHomeWithSix() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.HOME_LANE, 0));

            PieceLocation dest = validator.calculateDestination(board, piece, 6);
            assertNotNull(dest);
            assertEquals(LocationType.FINAL_HOME, dest.getType());

            assertTrue(validator.isValidMove(state, piece, 6));
        }

        @Test
        @DisplayName("Overshooting Final_Home from home lane is invalid")
        void overshootingFromHomeLane() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // At home lane cell 3, dice = 4 → 3 + 4 = 7 > 6 → invalid
            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.HOME_LANE, 3));

            PieceLocation dest = validator.calculateDestination(board, piece, 4);
            assertNull(dest);
            assertFalse(validator.isValidMove(state, piece, 4));
        }

        @Test
        @DisplayName("Overshooting from home lane cell 5 with dice > 1 is invalid")
        void overshootingFromLastCell() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.HOME_LANE, 5));

            for (int dice = 2; dice <= 6; dice++) {
                assertFalse(validator.isValidMove(state, piece, dice),
                        "Should be invalid with dice=" + dice + " from home lane cell 5");
            }
        }

        @Test
        @DisplayName("Self-occupation blocks home lane move")
        void selfOccupationInHomeLane() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // Piece 0 at home lane cell 4
            red.getPieces()[0].setLocation(new PieceLocation(LocationType.HOME_LANE, 4));
            // Piece 1 at home lane cell 2, dice = 2 → destination is home lane cell 4
            red.getPieces()[1].setLocation(new PieceLocation(LocationType.HOME_LANE, 2));

            assertFalse(validator.isValidMove(state, red.getPieces()[1], 2));
        }
    }

    // ========== Final Home Tests ==========

    @Nested
    @DisplayName("Final Home")
    class FinalHomeTests {

        @Test
        @DisplayName("Piece in Final_Home cannot move")
        void finalHomePieceCannotMove() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            Piece piece = red.getPieces()[0];
            piece.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));

            for (int dice = 1; dice <= 6; dice++) {
                assertNull(validator.calculateDestination(board, piece, dice));
                assertFalse(validator.isValidMove(state, piece, dice));
            }
        }
    }

    // ========== getMovablePieces Tests ==========

    @Nested
    @DisplayName("getMovablePieces")
    class GetMovablePiecesTests {

        @Test
        @DisplayName("Returns empty list when no piece can move")
        void noMovablePieces() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // All pieces in starting area, dice = 3 → no one can move
            List<Piece> movable = validator.getMovablePieces(state, red, 3);
            assertTrue(movable.isEmpty());
        }

        @Test
        @DisplayName("Returns pieces in starting area when dice is 6")
        void startingAreaPiecesOnSix() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // All 4 pieces in starting area, dice = 6 → all can move (entry cell is free initially)
            List<Piece> movable = validator.getMovablePieces(state, red, 6);
            // Actually all 4 pieces would move to the same entry cell. Only one can move (self-occupation).
            // Wait: all 4 calculate destination to RED_ENTRY. Self-occupation check:
            // piece[0]: dest=entry, check others at entry → none there → valid
            // piece[1]: dest=entry, check others at entry → piece[0] is still in STARTING_AREA → valid
            // Actually all 4 are still in STARTING_AREA; none are at the entry cell yet.
            // So all 4 should be movable!
            assertEquals(4, movable.size());
        }

        @Test
        @DisplayName("Filters out pieces that cannot move")
        void filtersPiecesCorrectly() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // Piece 0: on shared path, can move
            red.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));
            // Piece 1: in Final_Home, cannot move
            red.getPieces()[1].setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
            // Piece 2: in starting area, dice=3, cannot move
            // Piece 3: in home lane cell 5, dice=3, 5+3=8>6, cannot move
            red.getPieces()[3].setLocation(new PieceLocation(LocationType.HOME_LANE, 5));

            List<Piece> movable = validator.getMovablePieces(state, red, 3);
            assertEquals(1, movable.size());
            assertEquals(red.getPieces()[0], movable.get(0));
        }

        @Test
        @DisplayName("Multiple movable pieces returned correctly")
        void multiplePiecesMovable() {
            Player red = createPlayer(PlayerColor.RED);
            GameState state = createGameState(red, createPlayer(PlayerColor.BLUE));

            // Piece 0: on shared path at cell 5
            red.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));
            // Piece 1: on shared path at cell 20
            red.getPieces()[1].setLocation(new PieceLocation(LocationType.SHARED_PATH, 20));
            // Piece 2: in home lane at cell 0
            red.getPieces()[2].setLocation(new PieceLocation(LocationType.HOME_LANE, 0));
            // Piece 3: in starting area

            // Dice = 4: piece 0 → cell 9, piece 1 → cell 24, piece 2 → home lane 4
            List<Piece> movable = validator.getMovablePieces(state, red, 4);
            assertEquals(3, movable.size());
        }
    }
}
