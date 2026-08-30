package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.event.DiceRolledEvent;
import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.event.GameEvent;
import com.hiddenpower.ludo.event.PieceMoveEvent;
import com.hiddenpower.ludo.event.TurnStartEvent;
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

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameEngineTest {

    private EventBus eventBus;
    private List<GameEvent> publishedEvents;
    private MoveValidator moveValidator;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        publishedEvents = new ArrayList<>();
        moveValidator = new MoveValidator();

        // Capture all events
        eventBus.subscribe(TurnStartEvent.class, publishedEvents::add);
        eventBus.subscribe(DiceRolledEvent.class, publishedEvents::add);
        eventBus.subscribe(PieceMoveEvent.class, publishedEvents::add);
    }

    // ========== initializeSession tests ==========

    @Test
    void initializeSession_with2Players_assignsRedAndGreenOppositeCorners() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(2);

        assertEquals(2, state.getPlayers().size());
        assertEquals(PlayerColor.RED, state.getPlayers().get(0).getColor());
        assertEquals(PlayerColor.GREEN, state.getPlayers().get(1).getColor());
    }

    @Test
    void initializeSession_with3Players_assignsRedBlueYellow() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(3);

        assertEquals(3, state.getPlayers().size());
        assertEquals(PlayerColor.RED, state.getPlayers().get(0).getColor());
        assertEquals(PlayerColor.BLUE, state.getPlayers().get(1).getColor());
        assertEquals(PlayerColor.YELLOW, state.getPlayers().get(2).getColor());
    }

    @Test
    void initializeSession_with4Players_assignsAllFourColors() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(4);

        assertEquals(4, state.getPlayers().size());
        assertEquals(PlayerColor.RED, state.getPlayers().get(0).getColor());
        assertEquals(PlayerColor.BLUE, state.getPlayers().get(1).getColor());
        assertEquals(PlayerColor.GREEN, state.getPlayers().get(2).getColor());
        assertEquals(PlayerColor.YELLOW, state.getPlayers().get(3).getColor());
    }

    @Test
    void initializeSession_allPiecesInStartingArea() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(4);

        for (Player player : state.getPlayers()) {
            for (Piece piece : player.getPieces()) {
                assertEquals(LocationType.STARTING_AREA, piece.getLocation().getType());
            }
        }
    }

    @Test
    void initializeSession_rejectsInvalidPlayerCount() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));

        assertThrows(IllegalArgumentException.class, () -> engine.initializeSession(0));
        assertThrows(IllegalArgumentException.class, () -> engine.initializeSession(1));
        assertThrows(IllegalArgumentException.class, () -> engine.initializeSession(5));
        assertThrows(IllegalArgumentException.class, () -> engine.initializeSession(-1));
    }

    @Test
    void initializeSession_boardHas52SharedCells() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(2);

        assertEquals(52, state.getBoard().getSharedPath().length);
    }

    // ========== beginTurn tests ==========

    @Test
    void beginTurn_createsTurnStateForActivePlayer() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(2);

        TurnState turn = engine.beginTurn(state);

        assertNotNull(turn);
        assertEquals(state.getActivePlayer(), turn.getActivePlayer());
        assertEquals(TurnPhase.BEFORE_ROLL, turn.getPhase());
        assertSame(turn, state.getCurrentTurn());
    }

    @Test
    void beginTurn_publishesTurnStartEvent() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(2);

        engine.beginTurn(state);

        assertEquals(1, publishedEvents.size());
        assertInstanceOf(TurnStartEvent.class, publishedEvents.get(0));
        TurnStartEvent event = (TurnStartEvent) publishedEvents.get(0);
        assertEquals(PlayerColor.RED, event.getPlayerColor());
    }

    // ========== rollDice tests ==========

    @Test
    void rollDice_setsResultAndAdvancesPhase() {
        GameEngine engine = createEngine(new FixedDiceRoller(4));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);
        publishedEvents.clear();

        GameState result = engine.rollDice(state);

        TurnState turn = result.getCurrentTurn();
        assertEquals(4, turn.getDiceResult());
        assertEquals(TurnPhase.AFTER_ROLL, turn.getPhase());
    }

    @Test
    void rollDice_publishesDiceRolledEvent() {
        GameEngine engine = createEngine(new FixedDiceRoller(3));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);
        publishedEvents.clear();

        engine.rollDice(state);

        assertEquals(1, publishedEvents.size());
        assertInstanceOf(DiceRolledEvent.class, publishedEvents.get(0));
        DiceRolledEvent event = (DiceRolledEvent) publishedEvents.get(0);
        assertEquals(3, event.getResult());
        assertEquals(PlayerColor.RED, event.getPlayerColor());
    }

    // ========== movePiece tests ==========

    @Test
    void movePiece_movesPieceToDestination() {
        GameEngine engine = createEngine(new FixedDiceRoller(6));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);
        engine.rollDice(state);

        Player activePlayer = state.getActivePlayer();
        Piece piece = activePlayer.getPieces()[0];
        publishedEvents.clear();

        engine.movePiece(state, piece);

        // A roll of 6 from starting area should move piece to entry cell
        assertEquals(LocationType.SHARED_PATH, piece.getLocation().getType());
        assertEquals(0, piece.getLocation().getCellIndex()); // Red entry is cell 0
    }

    @Test
    void movePiece_publishesPieceMoveEvent() {
        GameEngine engine = createEngine(new FixedDiceRoller(6));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);
        engine.rollDice(state);

        Player activePlayer = state.getActivePlayer();
        Piece piece = activePlayer.getPieces()[0];
        publishedEvents.clear();

        engine.movePiece(state, piece);

        assertEquals(1, publishedEvents.size());
        assertInstanceOf(PieceMoveEvent.class, publishedEvents.get(0));
        PieceMoveEvent event = (PieceMoveEvent) publishedEvents.get(0);
        assertEquals(PlayerColor.RED, event.getPlayerColor());
        assertEquals(0, event.getPieceId());
        assertEquals(LocationType.STARTING_AREA, event.getFrom().getType());
        assertEquals(LocationType.SHARED_PATH, event.getTo().getType());
    }

    @Test
    void movePiece_movesOnSharedPath() {
        GameEngine engine = createEngine(new FixedDiceRoller(6, 3));
        GameState state = engine.initializeSession(2);
        engine.beginTurn(state);
        engine.rollDice(state);

        Player activePlayer = state.getActivePlayer();
        Piece piece = activePlayer.getPieces()[0];
        engine.movePiece(state, piece);
        // Now piece is at cell 0 (Red entry)

        // Simulate a second roll of 3
        state.getCurrentTurn().setDiceResult(3);
        engine.movePiece(state, piece);

        // Piece should now be at cell 3
        assertEquals(LocationType.SHARED_PATH, piece.getLocation().getType());
        assertEquals(3, piece.getLocation().getCellIndex());
    }

    // ========== advancePhase tests ==========

    @Test
    void advancePhase_progressesThroughAllPhases() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        TurnState turnState = new TurnState();
        turnState.setPhase(TurnPhase.BEFORE_ROLL);

        engine.advancePhase(turnState);
        assertEquals(TurnPhase.DICE_ROLL, turnState.getPhase());

        engine.advancePhase(turnState);
        assertEquals(TurnPhase.AFTER_ROLL, turnState.getPhase());

        engine.advancePhase(turnState);
        assertEquals(TurnPhase.MOVEMENT, turnState.getPhase());

        engine.advancePhase(turnState);
        assertEquals(TurnPhase.MOVE_EXECUTION, turnState.getPhase());

        engine.advancePhase(turnState);
        assertEquals(TurnPhase.CAPTURE_CHECK, turnState.getPhase());

        engine.advancePhase(turnState);
        assertEquals(TurnPhase.TURN_END, turnState.getPhase());
    }

    @Test
    void advancePhase_staysAtTurnEnd() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        TurnState turnState = new TurnState();
        turnState.setPhase(TurnPhase.TURN_END);

        engine.advancePhase(turnState);
        assertEquals(TurnPhase.TURN_END, turnState.getPhase());
    }

    // ========== hasPlayerCompleted tests ==========

    @Test
    void hasPlayerCompleted_allPiecesInFinalHome_returnsTrue() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        Player player = new Player(PlayerColor.RED);

        // Place all 4 pieces in FINAL_HOME
        for (Piece piece : player.getPieces()) {
            piece.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        }

        assertTrue(engine.hasPlayerCompleted(player));
    }

    @Test
    void hasPlayerCompleted_somePiecesNotInFinalHome_returnsFalse() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        Player player = new Player(PlayerColor.RED);

        // Place 3 pieces in FINAL_HOME, 1 still on shared path
        player.getPieces()[0].setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        player.getPieces()[1].setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        player.getPieces()[2].setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        player.getPieces()[3].setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        assertFalse(engine.hasPlayerCompleted(player));
    }

    @Test
    void hasPlayerCompleted_allPiecesInStartingArea_returnsFalse() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        Player player = new Player(PlayerColor.RED);

        // Default: all pieces in STARTING_AREA
        assertFalse(engine.hasPlayerCompleted(player));
    }

    // ========== checkAndUpdateRankings tests ==========

    @Test
    void checkAndUpdateRankings_assignsRankingsInCompletionOrder() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(4);

        // Player 0 (Red) completes first
        for (Piece piece : state.getPlayers().get(0).getPieces()) {
            piece.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        }

        engine.checkAndUpdateRankings(state);

        assertEquals(1, state.getPlayers().get(0).getRank());
        assertTrue(state.getPlayers().get(0).isEliminated());
        assertEquals(1, state.getRankings().size());
        assertSame(state.getPlayers().get(0), state.getRankings().get(0));
        assertFalse(state.isMatchOver());

        // Player 1 (Blue) completes second
        for (Piece piece : state.getPlayers().get(1).getPieces()) {
            piece.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        }

        engine.checkAndUpdateRankings(state);

        assertEquals(2, state.getPlayers().get(1).getRank());
        assertTrue(state.getPlayers().get(1).isEliminated());
        assertEquals(2, state.getRankings().size());
        assertSame(state.getPlayers().get(1), state.getRankings().get(1));
        assertFalse(state.isMatchOver());

        // Player 2 (Green) completes third — only Player 3 (Yellow) remains
        for (Piece piece : state.getPlayers().get(2).getPieces()) {
            piece.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        }

        engine.checkAndUpdateRankings(state);

        // Green gets rank 3, Yellow automatically gets last place rank 4
        assertEquals(3, state.getPlayers().get(2).getRank());
        assertEquals(4, state.getPlayers().get(3).getRank());
        assertTrue(state.getPlayers().get(3).isEliminated());
        assertTrue(state.isMatchOver());
        assertEquals(4, state.getRankings().size());
    }

    @Test
    void checkAndUpdateRankings_lastRemainingPlayerGetsLastPlaceAutomatically() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(2);

        // Player 0 (Red) completes all pieces
        for (Piece piece : state.getPlayers().get(0).getPieces()) {
            piece.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        }

        engine.checkAndUpdateRankings(state);

        // Red gets rank 1, Yellow automatically gets rank 2 (last place)
        assertEquals(1, state.getPlayers().get(0).getRank());
        assertEquals(2, state.getPlayers().get(1).getRank());
        assertTrue(state.getPlayers().get(1).isEliminated());
        assertTrue(state.isMatchOver());
        assertEquals(2, state.getRankings().size());
    }

    @Test
    void checkAndUpdateRankings_matchOverWhenAllEliminatedForTwoPlayers() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(2);

        // Complete player 0
        for (Piece piece : state.getPlayers().get(0).getPieces()) {
            piece.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        }

        engine.checkAndUpdateRankings(state);

        assertTrue(state.isMatchOver());
    }

    // ========== isGameOver tests ==========

    @Test
    void isGameOver_returnsFalseWhenMatchNotOver() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(2);

        assertFalse(engine.isGameOver(state));
    }

    @Test
    void isGameOver_returnsTrueWhenMatchOver() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(2);
        state.setMatchOver(true);

        assertTrue(engine.isGameOver(state));
    }

    // ========== getRankings tests ==========

    @Test
    void getRankings_returnsEmptyListInitially() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(2);

        List<Player> rankings = engine.getRankings(state);
        assertNotNull(rankings);
        assertTrue(rankings.isEmpty());
    }

    @Test
    void getRankings_returnsPlayersInCompletionOrder() {
        GameEngine engine = createEngine(new FixedDiceRoller(1));
        GameState state = engine.initializeSession(3);

        // Complete player 1 (Blue) first
        for (Piece piece : state.getPlayers().get(1).getPieces()) {
            piece.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        }
        engine.checkAndUpdateRankings(state);

        // Complete player 0 (Red) second — player 2 (Yellow) gets last place
        for (Piece piece : state.getPlayers().get(0).getPieces()) {
            piece.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        }
        engine.checkAndUpdateRankings(state);

        List<Player> rankings = engine.getRankings(state);
        assertEquals(3, rankings.size());
        assertEquals(PlayerColor.BLUE, rankings.get(0).getColor());   // 1st
        assertEquals(PlayerColor.RED, rankings.get(1).getColor());    // 2nd
        assertEquals(PlayerColor.YELLOW, rankings.get(2).getColor()); // 3rd (last)
    }

    // ========== Helpers ==========

    private GameEngine createEngine(IDiceRoller diceRoller) {
        return new GameEngine(diceRoller, moveValidator, eventBus);
    }
}
