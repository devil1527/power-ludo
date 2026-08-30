package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.event.CaptureEvent;
import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for capture mechanics: checkCapture() and executeCapture().
 * Validates Requirements 5.1, 5.4, 5.6.
 */
class CaptureTest {

    private GameEngine engine;
    private EventBus eventBus;
    private IMoveValidator moveValidator;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        moveValidator = new MoveValidator();
        engine = new GameEngine(new FixedDiceRoller(1), moveValidator, eventBus);
    }

    private GameState createTwoPlayerState() {
        return engine.initializeSession(2); // RED and YELLOW
    }

    private GameState createFourPlayerState() {
        return engine.initializeSession(4); // RED, BLUE, GREEN, YELLOW
    }

    // ========== Capture on non-safe cell ==========

    @Test
    @DisplayName("Capture occurs when landing on non-safe cell occupied by opponent")
    void captureOnNonSafeCell() {
        GameState state = createTwoPlayerState();
        Player red = state.getPlayers().get(0);
        Player yellow = state.getPlayers().get(1);

        // Place RED piece on cell 5 (not safe)
        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));

        // Place YELLOW piece on cell 5 (same cell)
        Piece yellowPiece = yellow.getPieces()[0];
        yellowPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));

        CaptureResult result = engine.checkCapture(state, redPiece);

        assertTrue(result.isCaptureOccurred());
        assertEquals(1, result.getCapturedPieces().size());
        assertEquals(yellowPiece, result.getCapturedPieces().get(0));
        assertEquals(redPiece, result.getCaptor());
    }

    // ========== No capture on safe cell ==========

    @Test
    @DisplayName("No capture on safe cell - pieces coexist")
    void noCaptureOnSafeCell() {
        GameState state = createTwoPlayerState();
        Player red = state.getPlayers().get(0);
        Player yellow = state.getPlayers().get(1);

        // Cell 0 is a safe cell (entry for RED)
        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 0));

        Piece yellowPiece = yellow.getPieces()[0];
        yellowPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 0));

        CaptureResult result = engine.checkCapture(state, redPiece);

        assertFalse(result.isCaptureOccurred());
        assertTrue(result.getCapturedPieces().isEmpty());
    }

    @Test
    @DisplayName("No capture on safe cell index 8")
    void noCaptureOnSafeCellIndex8() {
        GameState state = createTwoPlayerState();
        Player red = state.getPlayers().get(0);
        Player yellow = state.getPlayers().get(1);

        // Cell 8 is a safe cell
        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 8));

        Piece yellowPiece = yellow.getPieces()[0];
        yellowPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 8));

        CaptureResult result = engine.checkCapture(state, redPiece);

        assertFalse(result.isCaptureOccurred());
    }

    @Test
    @DisplayName("No capture on safe cell index 13 (BLUE entry)")
    void noCaptureOnSafeCellIndex13() {
        GameState state = createTwoPlayerState();
        Player red = state.getPlayers().get(0);
        Player yellow = state.getPlayers().get(1);

        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 13));

        Piece yellowPiece = yellow.getPieces()[0];
        yellowPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 13));

        CaptureResult result = engine.checkCapture(state, redPiece);

        assertFalse(result.isCaptureOccurred());
    }

    // ========== No capture in home lane ==========

    @Test
    @DisplayName("No capture in home lane")
    void noCaptureInHomeLane() {
        GameState state = createTwoPlayerState();
        Player red = state.getPlayers().get(0);

        // Place piece in home lane (only own pieces can be here, but test the logic)
        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.HOME_LANE, 3));

        CaptureResult result = engine.checkCapture(state, redPiece);

        assertFalse(result.isCaptureOccurred());
        assertTrue(result.getCapturedPieces().isEmpty());
    }

    @Test
    @DisplayName("No capture in starting area")
    void noCaptureInStartingArea() {
        GameState state = createTwoPlayerState();
        Player red = state.getPlayers().get(0);

        Piece redPiece = red.getPieces()[0];
        // Piece is still in starting area (default)

        CaptureResult result = engine.checkCapture(state, redPiece);

        assertFalse(result.isCaptureOccurred());
    }

    @Test
    @DisplayName("No capture in final home")
    void noCaptureInFinalHome() {
        GameState state = createTwoPlayerState();
        Player red = state.getPlayers().get(0);

        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));

        CaptureResult result = engine.checkCapture(state, redPiece);

        assertFalse(result.isCaptureOccurred());
    }

    // ========== Shielded piece not captured ==========

    @Test
    @DisplayName("Shielded opponent piece is not captured")
    void shieldedPieceNotCaptured() {
        GameState state = createTwoPlayerState();
        Player red = state.getPlayers().get(0);
        Player yellow = state.getPlayers().get(1);

        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));

        Piece yellowPiece = yellow.getPieces()[0];
        yellowPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));
        yellowPiece.setShielded(true);
        yellowPiece.setShieldTurnsRemaining(2);

        CaptureResult result = engine.checkCapture(state, redPiece);

        assertFalse(result.isCaptureOccurred());
        assertTrue(result.getCapturedPieces().isEmpty());
    }

    // ========== Ghosted piece not captured ==========

    @Test
    @DisplayName("Ghosted opponent piece is not captured")
    void ghostedPieceNotCaptured() {
        GameState state = createTwoPlayerState();
        Player red = state.getPlayers().get(0);
        Player yellow = state.getPlayers().get(1);

        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));

        Piece yellowPiece = yellow.getPieces()[0];
        yellowPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));
        yellowPiece.setGhosted(true);
        yellowPiece.setGhostTurnsRemaining(3);

        CaptureResult result = engine.checkCapture(state, redPiece);

        assertFalse(result.isCaptureOccurred());
        assertTrue(result.getCapturedPieces().isEmpty());
    }

    @Test
    @DisplayName("Mixed shielded and unshielded - only unshielded captured")
    void mixedShieldedAndUnshielded() {
        GameState state = createFourPlayerState();
        Player red = state.getPlayers().get(0);   // RED
        Player blue = state.getPlayers().get(1);   // BLUE
        Player green = state.getPlayers().get(2);  // GREEN

        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        // BLUE piece at same cell - shielded
        Piece bluePiece = blue.getPieces()[0];
        bluePiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));
        bluePiece.setShielded(true);

        // GREEN piece at same cell - not shielded
        Piece greenPiece = green.getPieces()[0];
        greenPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        CaptureResult result = engine.checkCapture(state, redPiece);

        assertTrue(result.isCaptureOccurred());
        assertEquals(1, result.getCapturedPieces().size());
        assertEquals(greenPiece, result.getCapturedPieces().get(0));
    }

    // ========== Multiple opponent pieces captured at once ==========

    @Test
    @DisplayName("Multiple opponent pieces captured at once")
    void multipleOpponentPiecesCaptured() {
        GameState state = createFourPlayerState();
        Player red = state.getPlayers().get(0);   // RED
        Player blue = state.getPlayers().get(1);   // BLUE
        Player green = state.getPlayers().get(2);  // GREEN
        Player yellow = state.getPlayers().get(3); // YELLOW

        // RED piece lands on cell 10
        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        // BLUE, GREEN, and YELLOW each have a piece on cell 10
        Piece bluePiece = blue.getPieces()[0];
        bluePiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        Piece greenPiece = green.getPieces()[0];
        greenPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        Piece yellowPiece = yellow.getPieces()[0];
        yellowPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        CaptureResult result = engine.checkCapture(state, redPiece);

        assertTrue(result.isCaptureOccurred());
        assertEquals(3, result.getCapturedPieces().size());
        assertTrue(result.getCapturedPieces().contains(bluePiece));
        assertTrue(result.getCapturedPieces().contains(greenPiece));
        assertTrue(result.getCapturedPieces().contains(yellowPiece));
    }

    // ========== executeCapture tests ==========

    @Test
    @DisplayName("executeCapture sends captured pieces back to Starting_Area")
    void executeCaptureResetsLocation() {
        GameState state = createTwoPlayerState();
        Player red = state.getPlayers().get(0);
        Player yellow = state.getPlayers().get(1);

        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));

        Piece yellowPiece = yellow.getPieces()[0];
        yellowPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));

        CaptureResult result = engine.checkCapture(state, redPiece);
        engine.executeCapture(state, result);

        // Yellow piece should be back in Starting_Area
        assertEquals(LocationType.STARTING_AREA, yellowPiece.getLocation().getType());
        assertEquals(-1, yellowPiece.getLocation().getCellIndex());
    }

    @Test
    @DisplayName("executeCapture publishes CaptureEvent for each captured piece")
    void executeCapturePublishesEvents() {
        GameState state = createFourPlayerState();
        Player red = state.getPlayers().get(0);
        Player blue = state.getPlayers().get(1);
        Player green = state.getPlayers().get(2);

        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        Piece bluePiece = blue.getPieces()[0];
        bluePiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        Piece greenPiece = green.getPieces()[0];
        greenPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        // Track published events
        List<CaptureEvent> publishedEvents = new ArrayList<>();
        eventBus.subscribe(CaptureEvent.class, publishedEvents::add);

        CaptureResult result = engine.checkCapture(state, redPiece);
        engine.executeCapture(state, result);

        assertEquals(2, publishedEvents.size());

        // All events should have RED as the captor
        for (CaptureEvent event : publishedEvents) {
            assertEquals(PlayerColor.RED, event.getCaptor());
        }
    }

    @Test
    @DisplayName("executeCapture with no capture returns state unchanged")
    void executeCaptureNoCapture() {
        GameState state = createTwoPlayerState();
        Player red = state.getPlayers().get(0);

        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));
        // No opponent at cell 5

        CaptureResult result = engine.checkCapture(state, redPiece);
        GameState returnedState = engine.executeCapture(state, result);

        assertSame(state, returnedState);
    }

    @Test
    @DisplayName("executeCapture sends multiple captured pieces to Starting_Area")
    void executeCaptureMultiplePieces() {
        GameState state = createFourPlayerState();
        Player red = state.getPlayers().get(0);
        Player blue = state.getPlayers().get(1);
        Player green = state.getPlayers().get(2);

        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        Piece bluePiece = blue.getPieces()[0];
        bluePiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        Piece greenPiece = green.getPieces()[0];
        greenPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        CaptureResult result = engine.checkCapture(state, redPiece);
        engine.executeCapture(state, result);

        // Both captured pieces should be in Starting_Area
        assertEquals(LocationType.STARTING_AREA, bluePiece.getLocation().getType());
        assertEquals(-1, bluePiece.getLocation().getCellIndex());
        assertEquals(LocationType.STARTING_AREA, greenPiece.getLocation().getType());
        assertEquals(-1, greenPiece.getLocation().getCellIndex());

        // Red piece should remain where it is
        assertEquals(LocationType.SHARED_PATH, redPiece.getLocation().getType());
        assertEquals(10, redPiece.getLocation().getCellIndex());
    }

    @Test
    @DisplayName("No capture when opponent piece is at different cell")
    void noCaptureWhenDifferentCell() {
        GameState state = createTwoPlayerState();
        Player red = state.getPlayers().get(0);
        Player yellow = state.getPlayers().get(1);

        Piece redPiece = red.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));

        Piece yellowPiece = yellow.getPieces()[0];
        yellowPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 6)); // Different cell

        CaptureResult result = engine.checkCapture(state, redPiece);

        assertFalse(result.isCaptureOccurred());
    }

    @Test
    @DisplayName("No capture against own pieces on same cell")
    void noCaptureAgainstOwnPieces() {
        GameState state = createTwoPlayerState();
        Player red = state.getPlayers().get(0);

        // Two red pieces on same cell (shouldn't happen in normal play, but tests logic)
        Piece redPiece0 = red.getPieces()[0];
        redPiece0.setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));

        Piece redPiece1 = red.getPieces()[1];
        redPiece1.setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));

        CaptureResult result = engine.checkCapture(state, redPiece0);

        assertFalse(result.isCaptureOccurred());
    }
}
