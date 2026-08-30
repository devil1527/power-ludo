package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.event.CaptureEvent;
import com.hiddenpower.ludo.event.DiceRolledEvent;
import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.event.GameEvent;
import com.hiddenpower.ludo.event.PieceMoveEvent;
import com.hiddenpower.ludo.event.TurnEndEvent;
import com.hiddenpower.ludo.event.TurnStartEvent;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.TurnState;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test verifying that a complete turn flow publishes events
 * in the correct order through the EventBus.
 * <p>
 * Validates Requirements 6.1 (turn management), 5.2 (bonus on capture), 5.3 (capture animation).
 */
class EventIntegrationTest {

    private EventBus eventBus;
    private List<GameEvent> publishedEvents;
    private MoveValidator moveValidator;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        publishedEvents = new ArrayList<>();
        moveValidator = new MoveValidator();

        // Subscribe to all event types to track ordering
        eventBus.subscribe(TurnStartEvent.class, publishedEvents::add);
        eventBus.subscribe(DiceRolledEvent.class, publishedEvents::add);
        eventBus.subscribe(PieceMoveEvent.class, publishedEvents::add);
        eventBus.subscribe(CaptureEvent.class, publishedEvents::add);
        eventBus.subscribe(TurnEndEvent.class, publishedEvents::add);
    }

    @Test
    void completeTurnFlow_publishesEventsInCorrectOrder() {
        // Roll a 6 to move piece from starting area to entry cell, then advance turn
        GameEngine engine = new GameEngine(new FixedDiceRoller(6), moveValidator, eventBus);
        GameState state = engine.initializeSession(2);

        // Execute a complete turn: beginTurn → rollDice → movePiece → advanceToNextPlayer
        TurnState turn = engine.beginTurn(state);
        engine.rollDice(state);

        Player activePlayer = state.getPlayers().get(0);
        Piece piece = activePlayer.getPieces()[0];
        engine.movePiece(state, piece);
        engine.advanceToNextPlayer(state);

        // Verify event order: TurnStart → DiceRolled → PieceMove → TurnEnd
        assertEquals(4, publishedEvents.size());
        assertInstanceOf(TurnStartEvent.class, publishedEvents.get(0));
        assertInstanceOf(DiceRolledEvent.class, publishedEvents.get(1));
        assertInstanceOf(PieceMoveEvent.class, publishedEvents.get(2));
        assertInstanceOf(TurnEndEvent.class, publishedEvents.get(3));

        // Verify event payloads reference the correct player
        TurnStartEvent startEvent = (TurnStartEvent) publishedEvents.get(0);
        assertEquals(PlayerColor.RED, startEvent.getPlayerColor());

        DiceRolledEvent diceEvent = (DiceRolledEvent) publishedEvents.get(1);
        assertEquals(PlayerColor.RED, diceEvent.getPlayerColor());
        assertEquals(6, diceEvent.getResult());

        PieceMoveEvent moveEvent = (PieceMoveEvent) publishedEvents.get(2);
        assertEquals(PlayerColor.RED, moveEvent.getPlayerColor());
        assertEquals(LocationType.STARTING_AREA, moveEvent.getFrom().getType());
        assertEquals(LocationType.SHARED_PATH, moveEvent.getTo().getType());

        TurnEndEvent endEvent = (TurnEndEvent) publishedEvents.get(3);
        assertEquals(PlayerColor.RED, endEvent.getPlayerColor());
    }

    @Test
    void completeTurnWithCapture_publishesCaptureEventBetweenMoveAndTurnEnd() {
        // Set up: Red piece on shared path, Yellow piece on same non-safe cell
        // Red rolls dice to land on Yellow's cell → capture occurs
        GameEngine engine = new GameEngine(new FixedDiceRoller(3), moveValidator, eventBus);
        GameState state = engine.initializeSession(2);

        // Place Red piece at cell 2 on shared path
        Player redPlayer = state.getPlayers().get(0);
        Piece redPiece = redPlayer.getPieces()[0];
        redPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 2));

        // Place Yellow piece at cell 5 (non-safe cell, Red rolls 3: 2+3=5)
        Player yellowPlayer = state.getPlayers().get(1);
        Piece yellowPiece = yellowPlayer.getPieces()[0];
        yellowPiece.setLocation(new PieceLocation(LocationType.SHARED_PATH, 5));

        // Execute turn with capture
        engine.beginTurn(state);
        engine.rollDice(state);
        engine.movePiece(state, redPiece);

        // Check capture and execute
        CaptureResult captureResult = engine.checkCapture(state, redPiece);
        assertTrue(captureResult.isCaptureOccurred());
        engine.executeCapture(state, captureResult);
        engine.advanceToNextPlayer(state);

        // Verify event order: TurnStart → DiceRolled → PieceMove → Capture → TurnEnd
        assertEquals(5, publishedEvents.size());
        assertInstanceOf(TurnStartEvent.class, publishedEvents.get(0));
        assertInstanceOf(DiceRolledEvent.class, publishedEvents.get(1));
        assertInstanceOf(PieceMoveEvent.class, publishedEvents.get(2));
        assertInstanceOf(CaptureEvent.class, publishedEvents.get(3));
        assertInstanceOf(TurnEndEvent.class, publishedEvents.get(4));

        // Verify capture event details
        CaptureEvent captureEvent = (CaptureEvent) publishedEvents.get(3);
        assertEquals(PlayerColor.RED, captureEvent.getCaptor());
        assertEquals(PlayerColor.YELLOW, captureEvent.getCaptured());
    }

    @Test
    void bonusTurn_publishesTwoTurnStartEvents() {
        // Roll 6 to get bonus turn, then roll 3 on bonus turn
        GameEngine engine = new GameEngine(new FixedDiceRoller(6, 3), moveValidator, eventBus);
        GameState state = engine.initializeSession(2);

        // First turn: roll 6, move piece from starting area
        engine.beginTurn(state);
        engine.rollDice(state);

        Player redPlayer = state.getPlayers().get(0);
        Piece piece = redPlayer.getPieces()[0];
        engine.movePiece(state, piece);

        // Check bonus turn condition (rolled 6)
        CaptureResult noCap = CaptureResult.noCapture();
        assertTrue(engine.shouldGrantBonusTurn(state.getCurrentTurn(), noCap));

        // Begin bonus turn (same player)
        TurnState bonusTurn = engine.beginBonusTurn(state);
        engine.rollDice(state);
        engine.movePiece(state, piece);
        engine.advanceToNextPlayer(state);

        // Verify: TurnStart(1st) → Dice → Move → TurnStart(bonus) → Dice → Move → TurnEnd
        assertEquals(7, publishedEvents.size());
        assertInstanceOf(TurnStartEvent.class, publishedEvents.get(0));
        assertInstanceOf(DiceRolledEvent.class, publishedEvents.get(1));
        assertInstanceOf(PieceMoveEvent.class, publishedEvents.get(2));
        assertInstanceOf(TurnStartEvent.class, publishedEvents.get(3));
        assertInstanceOf(DiceRolledEvent.class, publishedEvents.get(4));
        assertInstanceOf(PieceMoveEvent.class, publishedEvents.get(5));
        assertInstanceOf(TurnEndEvent.class, publishedEvents.get(6));

        // Both TurnStart events are for RED (bonus turn = same player)
        assertEquals(PlayerColor.RED, ((TurnStartEvent) publishedEvents.get(0)).getPlayerColor());
        assertEquals(PlayerColor.RED, ((TurnStartEvent) publishedEvents.get(3)).getPlayerColor());
    }
}
