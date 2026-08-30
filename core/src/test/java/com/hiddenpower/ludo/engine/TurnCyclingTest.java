package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.event.GameEvent;
import com.hiddenpower.ludo.event.TurnEndEvent;
import com.hiddenpower.ludo.event.TurnStartEvent;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.TurnPhase;
import com.hiddenpower.ludo.model.TurnState;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TurnCyclingTest {

    private EventBus eventBus;
    private List<GameEvent> publishedEvents;
    private MoveValidator moveValidator;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        publishedEvents = new ArrayList<>();
        moveValidator = new MoveValidator();

        eventBus.subscribe(TurnStartEvent.class, publishedEvents::add);
        eventBus.subscribe(TurnEndEvent.class, publishedEvents::add);
    }

    // ========== advanceToNextPlayer tests ==========

    @Test
    void advanceToNextPlayer_cyclesThroughPlayersInOrder() {
        GameEngine engine = createEngine();
        GameState state = engine.initializeSession(4);

        // Start at player 0 (Red)
        assertEquals(0, state.getActivePlayerIndex());

        engine.advanceToNextPlayer(state);
        assertEquals(1, state.getActivePlayerIndex()); // Blue

        engine.advanceToNextPlayer(state);
        assertEquals(2, state.getActivePlayerIndex()); // Green

        engine.advanceToNextPlayer(state);
        assertEquals(3, state.getActivePlayerIndex()); // Yellow
    }

    @Test
    void advanceToNextPlayer_skipsEliminatedPlayers() {
        GameEngine engine = createEngine();
        GameState state = engine.initializeSession(4);

        // Eliminate player 1 (Blue) and player 2 (Green)
        state.getPlayers().get(1).setEliminated(true);
        state.getPlayers().get(2).setEliminated(true);

        // Start at player 0 (Red), should skip Blue and Green, go to Yellow (index 3)
        engine.advanceToNextPlayer(state);
        assertEquals(3, state.getActivePlayerIndex());
    }

    @Test
    void advanceToNextPlayer_wrapsAround() {
        GameEngine engine = createEngine();
        GameState state = engine.initializeSession(4);

        // Set active to last player (Yellow, index 3)
        state.setActivePlayerIndex(3);

        // Should wrap around to player 0 (Red)
        engine.advanceToNextPlayer(state);
        assertEquals(0, state.getActivePlayerIndex());
    }

    @Test
    void advanceToNextPlayer_wrapsAroundSkippingEliminated() {
        GameEngine engine = createEngine();
        GameState state = engine.initializeSession(4);

        // Set active to Green (index 2), eliminate Yellow (index 3) and Red (index 0)
        state.setActivePlayerIndex(2);
        state.getPlayers().get(3).setEliminated(true);
        state.getPlayers().get(0).setEliminated(true);

        // Should skip Yellow and Red, landing on Blue (index 1)
        engine.advanceToNextPlayer(state);
        assertEquals(1, state.getActivePlayerIndex());
    }

    @Test
    void advanceToNextPlayer_publishesTurnEndEvent() {
        GameEngine engine = createEngine();
        GameState state = engine.initializeSession(4);

        engine.advanceToNextPlayer(state);

        // Should publish TurnEndEvent for the old player (Red)
        assertEquals(1, publishedEvents.size());
        assertInstanceOf(TurnEndEvent.class, publishedEvents.get(0));
        TurnEndEvent event = (TurnEndEvent) publishedEvents.get(0);
        assertEquals(PlayerColor.RED, event.getPlayerColor());
    }

    @Test
    void advanceToNextPlayer_with2Players_alternates() {
        GameEngine engine = createEngine();
        GameState state = engine.initializeSession(2);

        // Player 0 (Red) -> Player 1 (Yellow)
        engine.advanceToNextPlayer(state);
        assertEquals(1, state.getActivePlayerIndex());

        // Player 1 (Yellow) -> Player 0 (Red)
        engine.advanceToNextPlayer(state);
        assertEquals(0, state.getActivePlayerIndex());
    }

    // ========== beginBonusTurn tests ==========

    @Test
    void beginBonusTurn_keepsSamePlayer() {
        GameEngine engine = createEngine();
        GameState state = engine.initializeSession(4);

        // Active player is Red (index 0)
        TurnState bonusTurn = engine.beginBonusTurn(state);

        assertEquals(0, state.getActivePlayerIndex());
        assertEquals(state.getPlayers().get(0), bonusTurn.getActivePlayer());
    }

    @Test
    void beginBonusTurn_resetsPowerUsedThisTurn() {
        GameEngine engine = createEngine();
        GameState state = engine.initializeSession(4);

        // Simulate that the player used a power in their previous turn
        TurnState firstTurn = engine.beginTurn(state);
        firstTurn.setPowerUsedThisTurn(true);

        publishedEvents.clear();

        // Begin bonus turn - powerUsedThisTurn should be false
        TurnState bonusTurn = engine.beginBonusTurn(state);

        assertFalse(bonusTurn.isPowerUsedThisTurn());
    }

    @Test
    void beginBonusTurn_preservesConsecutiveSixCount() {
        GameEngine engine = createEngine();
        GameState state = engine.initializeSession(4);

        // Set the player's consecutive six count to 2
        Player activePlayer = state.getActivePlayer();
        activePlayer.setConsecutiveSixCount(2);

        TurnState bonusTurn = engine.beginBonusTurn(state);

        // The bonus turn should preserve the player's consecutiveSixCount
        assertEquals(2, bonusTurn.getConsecutiveSixCount());
    }

    @Test
    void beginBonusTurn_setsPhaseToBeforeRoll() {
        GameEngine engine = createEngine();
        GameState state = engine.initializeSession(4);

        TurnState bonusTurn = engine.beginBonusTurn(state);

        assertEquals(TurnPhase.BEFORE_ROLL, bonusTurn.getPhase());
    }

    @Test
    void beginBonusTurn_setsCurrentTurnOnState() {
        GameEngine engine = createEngine();
        GameState state = engine.initializeSession(4);

        TurnState bonusTurn = engine.beginBonusTurn(state);

        assertSame(bonusTurn, state.getCurrentTurn());
    }

    @Test
    void beginBonusTurn_publishesTurnStartEvent() {
        GameEngine engine = createEngine();
        GameState state = engine.initializeSession(4);

        publishedEvents.clear();
        engine.beginBonusTurn(state);

        assertEquals(1, publishedEvents.size());
        assertInstanceOf(TurnStartEvent.class, publishedEvents.get(0));
        TurnStartEvent event = (TurnStartEvent) publishedEvents.get(0);
        assertEquals(PlayerColor.RED, event.getPlayerColor());
    }

    // ========== Helpers ==========

    private GameEngine createEngine() {
        return new GameEngine(new FixedDiceRoller(1), moveValidator, eventBus);
    }
}
