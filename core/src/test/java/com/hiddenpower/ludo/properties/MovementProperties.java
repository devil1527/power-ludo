package com.hiddenpower.ludo.properties;

import com.hiddenpower.ludo.config.GameConfig;
import com.hiddenpower.ludo.engine.MoveValidator;
import com.hiddenpower.ludo.engine.RandomDiceRoller;
import com.hiddenpower.ludo.model.Board;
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

import static org.junit.jupiter.api.Assertions.*;

/**
 * Property-based tests for movement mechanics: dice range, movement correctness,
 * self-occupation blocking, and home lane exact dice.
 *
 * <p><b>Validates: Requirements 3.1, 4.1, 4.2, 4.3, 4.4</b></p>
 */
@Tag("Feature: hidden-powers-ludo, Property 8: Dice result range [1,6]")
@Tag("Feature: hidden-powers-ludo, Property 9: Movement correctness along board path")
@Tag("Feature: hidden-powers-ludo, Property 10: Self-occupation blocks move")
@Tag("Feature: hidden-powers-ludo, Property 11: Home lane requires exact dice")
class MovementProperties {

    // ========== Property 8: Dice Result Range Invariant ==========

    /**
     * Property 8: For any dice roll invocation, the RandomDiceRoller SHALL produce a result
     * that is an integer in the inclusive range [1, 6].
     *
     * <p><b>Validates: Requirements 3.1</b></p>
     */
    @Property(tries = 1000)
    @Tag("Feature: hidden-powers-ludo, Property 8: Dice result range [1,6]")
    void diceResultIsAlwaysInRange1To6() {
        RandomDiceRoller roller = new RandomDiceRoller();
        int result = roller.roll();

        assertTrue(result >= 1 && result <= 6,
                "Dice result must be in [1,6], got: " + result);
    }

    // ========== Property 9: Movement Correctness Along Board Path ==========

    /**
     * Property 9a: For any piece on the shared path at a distance that does NOT enter the home lane,
     * moving by dice D results in the piece at shared-path distance (currentDistance + D).
     *
     * <p><b>Validates: Requirements 4.1, 4.3</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 9: Movement correctness along board path")
    void movementOnSharedPathIsCorrect(
            @ForAll("playerColors") PlayerColor color,
            @ForAll @IntRange(min = 0, max = 44) int startDistance,
            @ForAll @IntRange(min = 1, max = 6) int dice) {

        // Only test cases where piece stays on shared path (distance + dice <= 50)
        int newDistance = startDistance + dice;
        Assume.that(newDistance <= 50);

        Board board = new Board();
        MoveValidator validator = new MoveValidator();

        // Place piece at the given distance from entry
        int startCell = board.getSharedCellAtDistance(color, startDistance);
        Piece piece = new Piece(color, 0);
        piece.setLocation(new PieceLocation(LocationType.SHARED_PATH, startCell));

        PieceLocation destination = validator.calculateDestination(board, piece, dice);

        assertNotNull(destination, "Destination should not be null for valid shared-path move");
        assertEquals(LocationType.SHARED_PATH, destination.getType(),
                "Piece should remain on SHARED_PATH when distance + dice <= 50");

        int expectedCell = board.getSharedCellAtDistance(color, newDistance);
        assertEquals(expectedCell, destination.getCellIndex(),
                "Piece at distance " + startDistance + " moving " + dice + " should land at distance " + newDistance);
    }

    /**
     * Property 9b: For any piece on the shared path that ENTERS the home lane when moving,
     * the destination should be HOME_LANE at the correct index.
     *
     * <p><b>Validates: Requirements 4.1, 4.3</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 9: Movement correctness along board path")
    void movementEnteringHomeLaneIsCorrect(
            @ForAll("playerColors") PlayerColor color,
            @ForAll @IntRange(min = 45, max = 50) int startDistance,
            @ForAll @IntRange(min = 1, max = 6) int dice) {

        int newDistance = startDistance + dice;
        // Must enter home lane: distance 51-56 maps to home lane cells 0-5
        Assume.that(newDistance >= 51 && newDistance <= 56);

        Board board = new Board();
        MoveValidator validator = new MoveValidator();

        int startCell = board.getSharedCellAtDistance(color, startDistance);
        Piece piece = new Piece(color, 0);
        piece.setLocation(new PieceLocation(LocationType.SHARED_PATH, startCell));

        PieceLocation destination = validator.calculateDestination(board, piece, dice);

        assertNotNull(destination, "Destination should not be null for valid home-lane entry");

        int expectedHomeLaneIndex = newDistance - 51;
        if (expectedHomeLaneIndex < GameConfig.HOME_LANE_SIZE) {
            assertEquals(LocationType.HOME_LANE, destination.getType(),
                    "Piece entering home lane should have HOME_LANE type");
            assertEquals(expectedHomeLaneIndex, destination.getCellIndex(),
                    "Home lane index should be (distance - 51) = " + expectedHomeLaneIndex);
        } else if (expectedHomeLaneIndex == GameConfig.HOME_LANE_SIZE) {
            // Exactly reaches Final_Home
            assertEquals(LocationType.FINAL_HOME, destination.getType(),
                    "Piece reaching exactly Final_Home should have FINAL_HOME type");
        }
    }

    /**
     * Property 9c: For any piece on the shared path at maximum distance (50), any dice result
     * maps to a valid home lane entry or Final_Home, never null (no overshoot possible from shared path).
     * This confirms that the Board path model correctly handles the transition from shared path to home lane.
     *
     * <p><b>Validates: Requirements 4.1, 4.3</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 9: Movement correctness along board path")
    void movementFromMaxDistanceAlwaysValid(
            @ForAll("playerColors") PlayerColor color,
            @ForAll @IntRange(min = 1, max = 6) int dice) {

        Board board = new Board();
        MoveValidator validator = new MoveValidator();

        // Place piece at distance 50 from entry (the last shared-path cell before home lane)
        int startCell = board.getSharedCellAtDistance(color, 50);
        Piece piece = new Piece(color, 0);
        piece.setLocation(new PieceLocation(LocationType.SHARED_PATH, startCell));

        PieceLocation destination = validator.calculateDestination(board, piece, dice);

        // From distance 50, dice 1-6 maps to: 51-56 → home lane cells 0-5 or 57 → Final_Home
        assertNotNull(destination,
                "From distance 50, any dice result (1-6) should produce a valid destination");

        int newDistance = 50 + dice;
        if (newDistance <= 56) {
            assertEquals(LocationType.HOME_LANE, destination.getType(),
                    "Distance 50 + " + dice + " = " + newDistance + " should enter HOME_LANE");
            assertEquals(newDistance - 51, destination.getCellIndex(),
                    "Home lane index should be " + (newDistance - 51));
        } else {
            // newDistance == 57 means exactly reaching Final_Home (distance 50 + dice 6 not possible to be 57)
            // Actually 50 + 6 = 56 which is home lane cell 5. 50+7 would be needed for final home which isn't possible.
            // With HOME_LANE_START_DISTANCE=51 and FINAL_HOME_DISTANCE=57, distance 57 = Final_Home
            assertEquals(LocationType.FINAL_HOME, destination.getType(),
                    "Distance 50 + " + dice + " = " + newDistance + " should reach FINAL_HOME");
        }
    }

    // ========== Property 10: Self-Occupation Blocks Move ==========

    /**
     * Property 10: For any piece and dice value where the destination is occupied by another piece
     * of the same player, isValidMove returns false.
     *
     * <p><b>Validates: Requirements 4.2</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 10: Self-occupation blocks move")
    void selfOccupationBlocksMove(
            @ForAll("playerColors") PlayerColor color,
            @ForAll @IntRange(min = 0, max = 44) int startDistance,
            @ForAll @IntRange(min = 1, max = 6) int dice) {

        // Ensure piece stays on shared path
        int newDistance = startDistance + dice;
        Assume.that(newDistance <= 50);

        Board board = new Board();
        MoveValidator validator = new MoveValidator();

        int startCell = board.getSharedCellAtDistance(color, startDistance);
        int destCell = board.getSharedCellAtDistance(color, newDistance);

        // Create a player with piece A at startCell and piece B at destCell
        Player player = new Player(color);
        Piece pieceA = player.getPieces()[0];
        pieceA.setLocation(new PieceLocation(LocationType.SHARED_PATH, startCell));
        Piece pieceB = player.getPieces()[1];
        pieceB.setLocation(new PieceLocation(LocationType.SHARED_PATH, destCell));

        // Create a game state with this player
        List<Player> players = createPlayersWithFirst(player);
        GameState state = new GameState(board, players);

        boolean valid = validator.isValidMove(state, pieceA, dice);

        assertFalse(valid,
                "Move should be invalid when destination is occupied by same player's piece. " +
                "Piece A at cell " + startCell + " moving " + dice + " to cell " + destCell +
                " where Piece B is located.");
    }

    /**
     * Property 10b (complementary): When the destination is NOT occupied by the same player's piece,
     * and the move is geometrically valid, isValidMove returns true.
     *
     * <p><b>Validates: Requirements 4.2</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 10: Self-occupation blocks move")
    void noSelfOccupationAllowsMove(
            @ForAll("playerColors") PlayerColor color,
            @ForAll @IntRange(min = 0, max = 44) int startDistance,
            @ForAll @IntRange(min = 1, max = 6) int dice) {

        int newDistance = startDistance + dice;
        Assume.that(newDistance <= 50);

        Board board = new Board();
        MoveValidator validator = new MoveValidator();

        int startCell = board.getSharedCellAtDistance(color, startDistance);

        // Create a player where only piece A is on the board, others in starting area
        Player player = new Player(color);
        Piece pieceA = player.getPieces()[0];
        pieceA.setLocation(new PieceLocation(LocationType.SHARED_PATH, startCell));
        // All other pieces remain in STARTING_AREA (no self-occupation possible)

        List<Player> players = createPlayersWithFirst(player);
        GameState state = new GameState(board, players);

        boolean valid = validator.isValidMove(state, pieceA, dice);

        assertTrue(valid,
                "Move should be valid when no self-occupation at destination. " +
                "Piece at cell " + startCell + " moving " + dice);
    }

    // ========== Property 11: Home Lane Requires Exact Dice ==========

    /**
     * Property 11a: For any piece in HOME_LANE at position H with dice D where H + D > 6,
     * the move is invalid.
     *
     * <p><b>Validates: Requirements 4.4</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 11: Home lane requires exact dice")
    void homeLaneOvershotIsInvalid(
            @ForAll("playerColors") PlayerColor color,
            @ForAll @IntRange(min = 0, max = 5) int homeLanePosition,
            @ForAll @IntRange(min = 1, max = 6) int dice) {

        // Only test cases where H + dice > HOME_LANE_SIZE (6)
        Assume.that(homeLanePosition + dice > GameConfig.HOME_LANE_SIZE);

        Board board = new Board();
        MoveValidator validator = new MoveValidator();

        Player player = new Player(color);
        Piece piece = player.getPieces()[0];
        piece.setLocation(new PieceLocation(LocationType.HOME_LANE, homeLanePosition));

        List<Player> players = createPlayersWithFirst(player);
        GameState state = new GameState(board, players);

        boolean valid = validator.isValidMove(state, piece, dice);

        assertFalse(valid,
                "Move should be invalid when H(" + homeLanePosition + ") + D(" + dice +
                ") = " + (homeLanePosition + dice) + " > 6 (overshoots Final_Home)");
    }

    /**
     * Property 11b: For any piece in HOME_LANE at position H with dice D where H + D == 6,
     * the move is valid and destination is FINAL_HOME.
     *
     * <p><b>Validates: Requirements 4.4</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 11: Home lane requires exact dice")
    void homeLaneExactDiceReachesFinalHome(
            @ForAll("playerColors") PlayerColor color,
            @ForAll("exactFinalHomePairs") int[] pair) {

        int homeLanePosition = pair[0];
        int dice = pair[1];

        Board board = new Board();
        MoveValidator validator = new MoveValidator();

        Player player = new Player(color);
        Piece piece = player.getPieces()[0];
        piece.setLocation(new PieceLocation(LocationType.HOME_LANE, homeLanePosition));

        List<Player> players = createPlayersWithFirst(player);
        GameState state = new GameState(board, players);

        // Should be valid
        boolean valid = validator.isValidMove(state, piece, dice);
        assertTrue(valid,
                "Move should be valid when H(" + homeLanePosition + ") + D(" + dice + ") == 6 (reaches Final_Home exactly)");

        // Destination should be FINAL_HOME
        PieceLocation destination = validator.calculateDestination(board, piece, dice);
        assertNotNull(destination);
        assertEquals(LocationType.FINAL_HOME, destination.getType(),
                "Destination should be FINAL_HOME when H + D == 6");
    }

    /**
     * Property 11c: For any piece in HOME_LANE at position H with dice D where H + D < 6,
     * the move is valid and destination is HOME_LANE at H + D.
     *
     * <p><b>Validates: Requirements 4.4</b></p>
     */
    @Property(tries = 200)
    @Tag("Feature: hidden-powers-ludo, Property 11: Home lane requires exact dice")
    void homeLaneForwardMoveIsValid(
            @ForAll("playerColors") PlayerColor color,
            @ForAll @IntRange(min = 0, max = 4) int homeLanePosition,
            @ForAll @IntRange(min = 1, max = 5) int dice) {

        // Only test cases where H + dice < HOME_LANE_SIZE (6)
        Assume.that(homeLanePosition + dice < GameConfig.HOME_LANE_SIZE);

        Board board = new Board();
        MoveValidator validator = new MoveValidator();

        Player player = new Player(color);
        Piece piece = player.getPieces()[0];
        piece.setLocation(new PieceLocation(LocationType.HOME_LANE, homeLanePosition));

        List<Player> players = createPlayersWithFirst(player);
        GameState state = new GameState(board, players);

        // Should be valid
        boolean valid = validator.isValidMove(state, piece, dice);
        assertTrue(valid,
                "Move should be valid when H(" + homeLanePosition + ") + D(" + dice +
                ") = " + (homeLanePosition + dice) + " < 6 (moves within home lane)");

        // Destination should be HOME_LANE at H + D
        PieceLocation destination = validator.calculateDestination(board, piece, dice);
        assertNotNull(destination);
        assertEquals(LocationType.HOME_LANE, destination.getType(),
                "Destination should be HOME_LANE when H + D < 6");
        assertEquals(homeLanePosition + dice, destination.getCellIndex(),
                "Destination index should be H + D = " + (homeLanePosition + dice));
    }

    // ========== Providers ==========

    @Provide
    Arbitrary<PlayerColor> playerColors() {
        return Arbitraries.of(PlayerColor.values());
    }

    /**
     * Generates (homeLanePosition, dice) pairs where homeLanePosition + dice == 6.
     * Valid pairs: (0,6), (1,5), (2,4), (3,3), (4,2), (5,1)
     */
    @Provide
    Arbitrary<int[]> exactFinalHomePairs() {
        return Arbitraries.of(
                new int[]{0, 6},
                new int[]{1, 5},
                new int[]{2, 4},
                new int[]{3, 3},
                new int[]{4, 2},
                new int[]{5, 1}
        );
    }

    // ========== Helpers ==========

    /**
     * Creates a list of at least 2 players for a valid GameState, with the given player first.
     * The second player is a different color.
     */
    private List<Player> createPlayersWithFirst(Player first) {
        List<Player> players = new ArrayList<>();
        players.add(first);

        // Add a second player of a different color to satisfy GameState's 2-player minimum
        PlayerColor otherColor = getOtherColor(first.getColor());
        players.add(new Player(otherColor));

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
        return color; // Should never happen
    }
}
