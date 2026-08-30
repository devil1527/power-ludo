package com.hiddenpower.ludo.screen;

import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.PowerCategory;
import com.hiddenpower.ludo.power.PowerDefinition;
import com.hiddenpower.ludo.power.PowerInstance;
import com.hiddenpower.ludo.screen.PowerSelectionScreen.SelectionPhase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PowerSelectionScreen.
 *
 * Covers: tasks 13.5 (pass-and-play handoff), 13.6 (selection integration)
 */
class PowerSelectionScreenTest {

    private List<PowerDefinition> pool;
    private List<Player> players;
    private PowerSelectionScreen screen;

    @BeforeEach
    void setUp() {
        pool = new ArrayList<>();
        pool.add(makePower("Blast", PowerCategory.ATTACK));
        pool.add(makePower("Shield", PowerCategory.DEFENSE));
        pool.add(makePower("Teleport", PowerCategory.MOVEMENT));
        pool.add(makePower("Freeze", PowerCategory.CONTROL));
        pool.add(makePower("Utility1", PowerCategory.UTILITY));

        players = new ArrayList<>();
        players.add(new Player(PlayerColor.RED));
        players.add(new Player(PlayerColor.BLUE));

        screen = new PowerSelectionScreen(pool, players);
    }

    // ========== Construction ==========

    @Test
    void constructorRejectsNullPowers() {
        assertThrows(IllegalArgumentException.class,
                () -> new PowerSelectionScreen(null, players));
    }

    @Test
    void constructorRejectsEmptyPowers() {
        assertThrows(IllegalArgumentException.class,
                () -> new PowerSelectionScreen(List.of(), players));
    }

    @Test
    void constructorRejectsNullPlayers() {
        assertThrows(IllegalArgumentException.class,
                () -> new PowerSelectionScreen(pool, null));
    }

    @Test
    void constructorRejectsEmptyPlayers() {
        assertThrows(IllegalArgumentException.class,
                () -> new PowerSelectionScreen(pool, List.of()));
    }

    // ========== Initial state ==========

    @Test
    void initialPhaseIsHandoff() {
        assertEquals(SelectionPhase.HANDOFF, screen.getPhase());
    }

    @Test
    void initialPlayerIndexIsZero() {
        assertEquals(0, screen.getCurrentPlayerIndex());
    }

    @Test
    void initialPlayerIsFirstPlayer() {
        assertEquals(players.get(0), screen.getCurrentPlayer());
    }

    @Test
    void initiallyNotAllConfirmed() {
        assertFalse(screen.isAllPlayersConfirmed());
    }

    // ========== Handoff flow ==========

    @Test
    void confirmReadyTransitionsToSelecting() {
        screen.confirmReady();
        assertEquals(SelectionPhase.SELECTING, screen.getPhase());
    }

    @Test
    void confirmSelectionFailsInHandoffPhase() {
        // Should not be able to confirm without first being in SELECTING phase
        assertFalse(screen.confirmSelection());
    }

    // ========== Pass-and-play: Player 1 selects ==========

    @Test
    void player1CanSelectAndConfirm() {
        screen.confirmReady();

        // Player 1 selects powers
        screen.getSelectionLogic().selectFirst(pool.get(0)); // ATTACK
        screen.getSelectionLogic().selectSecond(pool.get(1)); // DEFENSE

        assertTrue(screen.confirmSelection());

        // After Player 1 confirms, moves to Player 2's handoff
        assertEquals(1, screen.getCurrentPlayerIndex());
        assertEquals(SelectionPhase.HANDOFF, screen.getPhase());
    }

    @Test
    void confirmSelectionFailsWhenNotConfirmable() {
        screen.confirmReady();
        // Only select one power
        screen.getSelectionLogic().selectFirst(pool.get(0));
        assertFalse(screen.confirmSelection());
    }

    // ========== Pass-and-play: Full flow for 2 players ==========

    @Test
    void fullTwoPlayerFlowStoresPowersOnBothPlayers() {
        // Player 1
        screen.confirmReady();
        screen.getSelectionLogic().selectFirst(pool.get(0)); // ATTACK
        screen.getSelectionLogic().selectSecond(pool.get(1)); // DEFENSE
        assertTrue(screen.confirmSelection());

        // Player 2
        screen.confirmReady();
        screen.getSelectionLogic().selectFirst(pool.get(2)); // MOVEMENT
        screen.getSelectionLogic().selectSecond(pool.get(3)); // CONTROL
        assertTrue(screen.confirmSelection());

        // Verify completion
        assertTrue(screen.isAllPlayersConfirmed());
        assertEquals(SelectionPhase.COMPLETE, screen.getPhase());

        // Verify powers stored on players
        PowerInstance[] p1Powers = players.get(0).getPowers();
        assertNotNull(p1Powers);
        assertEquals("Blast", p1Powers[0].getDefinition().getName());
        assertEquals("Shield", p1Powers[1].getDefinition().getName());

        PowerInstance[] p2Powers = players.get(1).getPowers();
        assertNotNull(p2Powers);
        assertEquals("Teleport", p2Powers[0].getDefinition().getName());
        assertEquals("Freeze", p2Powers[1].getDefinition().getName());
    }

    // ========== Pass-and-play: 3 players ==========

    @Test
    void threePlayerFlowCompletesCorrectly() {
        players.add(new Player(PlayerColor.GREEN));
        screen = new PowerSelectionScreen(pool, players);

        // Player 1
        screen.confirmReady();
        screen.getSelectionLogic().selectFirst(pool.get(0));
        screen.getSelectionLogic().selectSecond(pool.get(1));
        screen.confirmSelection();

        // Player 2
        screen.confirmReady();
        screen.getSelectionLogic().selectFirst(pool.get(2));
        screen.getSelectionLogic().selectSecond(pool.get(3));
        screen.confirmSelection();

        // Player 3
        assertFalse(screen.isAllPlayersConfirmed());
        assertEquals(2, screen.getCurrentPlayerIndex());
        screen.confirmReady();
        screen.getSelectionLogic().selectFirst(pool.get(4)); // UTILITY
        screen.getSelectionLogic().selectSecond(pool.get(0)); // ATTACK
        screen.confirmSelection();

        assertTrue(screen.isAllPlayersConfirmed());
        assertEquals(SelectionPhase.COMPLETE, screen.getPhase());

        // All three players have powers
        for (Player player : players) {
            PowerInstance[] powers = player.getPowers();
            assertNotNull(powers[0], player.getColor() + " should have power 1");
            assertNotNull(powers[1], player.getColor() + " should have power 2");
        }
    }

    // ========== Privacy: Each player gets fresh selection logic ==========

    @Test
    void eachPlayerGetsFreshSelectionLogic() {
        // Player 1 selects
        screen.confirmReady();
        screen.getSelectionLogic().selectFirst(pool.get(0));
        screen.getSelectionLogic().selectSecond(pool.get(1));
        screen.confirmSelection();

        // Player 2 should have fresh selection state
        screen.confirmReady();
        assertNull(screen.getSelectionLogic().getFirstSelection(),
                "New player should start with no first selection");
        assertNull(screen.getSelectionLogic().getSecondSelection(),
                "New player should start with no second selection");
    }

    // ========== Handoff screen shows current player ==========

    @Test
    void currentPlayerReflectsHandoffTarget() {
        assertEquals(PlayerColor.RED, screen.getCurrentPlayer().getColor());

        screen.confirmReady();
        screen.getSelectionLogic().selectFirst(pool.get(0));
        screen.getSelectionLogic().selectSecond(pool.get(1));
        screen.confirmSelection();

        assertEquals(PlayerColor.BLUE, screen.getCurrentPlayer().getColor());
    }

    // ========== All players select from same pool ==========

    @Test
    void allPlayersSelectFromSamePool() {
        // Player 1 selects ATTACK + DEFENSE
        screen.confirmReady();
        screen.getSelectionLogic().selectFirst(pool.get(0));
        screen.getSelectionLogic().selectSecond(pool.get(1));
        screen.confirmSelection();

        // Player 2 can also select ATTACK + DEFENSE (same pool, not restricted by P1's choice)
        screen.confirmReady();
        assertTrue(screen.getSelectionLogic().selectFirst(pool.get(0)),
                "Player 2 can select same power as Player 1");
        assertTrue(screen.getSelectionLogic().selectSecond(pool.get(1)),
                "Player 2 can select same power as Player 1");
    }

    // ========== Completion listener ==========

    @Test
    void completionListenerFiredWhenAllPlayersSelect() {
        AtomicBoolean listenerCalled = new AtomicBoolean(false);
        screen.setSelectionCompleteListener(p -> listenerCalled.set(true));

        // Player 1
        screen.confirmReady();
        screen.getSelectionLogic().selectFirst(pool.get(0));
        screen.getSelectionLogic().selectSecond(pool.get(1));
        screen.confirmSelection();
        assertFalse(listenerCalled.get());

        // Player 2
        screen.confirmReady();
        screen.getSelectionLogic().selectFirst(pool.get(2));
        screen.getSelectionLogic().selectSecond(pool.get(3));
        screen.confirmSelection();
        assertTrue(listenerCalled.get());
    }

    // ========== PowerInstances are correctly initialized ==========

    @Test
    void powerInstancesNotConsumedNotRevealed() {
        screen.confirmReady();
        screen.getSelectionLogic().selectFirst(pool.get(0));
        screen.getSelectionLogic().selectSecond(pool.get(1));
        screen.confirmSelection();

        PowerInstance[] powers = players.get(0).getPowers();
        for (PowerInstance pi : powers) {
            assertFalse(pi.isConsumed(), "Power should not be consumed");
            assertFalse(pi.isRevealed(), "Power should not be revealed");
            assertFalse(pi.isPermanentlyUnusable(), "Power should not be permanently unusable");
        }
    }

    // ========== getCurrentPlayer returns null after completion ==========

    @Test
    void getCurrentPlayerReturnsNullAfterCompletion() {
        screen.confirmReady();
        screen.getSelectionLogic().selectFirst(pool.get(0));
        screen.getSelectionLogic().selectSecond(pool.get(1));
        screen.confirmSelection();

        screen.confirmReady();
        screen.getSelectionLogic().selectFirst(pool.get(2));
        screen.getSelectionLogic().selectSecond(pool.get(3));
        screen.confirmSelection();

        assertNull(screen.getCurrentPlayer());
    }

    // ========== Helper ==========

    private static PowerDefinition makePower(String name, PowerCategory category) {
        PowerDefinition pd = new PowerDefinition();
        pd.setName(name);
        pd.setCategory(category);
        return pd;
    }
}
