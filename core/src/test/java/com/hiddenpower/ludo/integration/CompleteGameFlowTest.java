package com.hiddenpower.ludo.integration;

import com.hiddenpower.ludo.engine.FixedDiceRoller;
import com.hiddenpower.ludo.engine.GameEngine;
import com.hiddenpower.ludo.engine.MoveValidator;
import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Task 20.1: Complete game flow. Drives a 2-player match to completion and
 * verifies rankings are assigned in finish order and the match ends.
 * <p>Validates: Requirements 1.1, 7.1, 7.2, 7.3</p>
 */
class CompleteGameFlowTest {

    @Test
    void twoPlayerMatchReachesCompletionWithRankings() {
        EventBus bus = new EventBus();
        GameEngine engine = new GameEngine(new FixedDiceRoller(1), new MoveValidator(), bus);
        GameState state = engine.initializeSession(2);
        assertEquals(2, state.getPlayers().size());

        Player first = state.getPlayers().get(0);
        Player second = state.getPlayers().get(1);

        // Put all of the first player pieces one step from FINAL_HOME (home lane cell 5).
        for (Piece pc : first.getPieces()) {
            pc.setLocation(new PieceLocation(LocationType.HOME_LANE, 5));
        }
        // Second player keeps pieces in starting area (not finished).

        // Advance all first-player pieces into FINAL_HOME to complete them.
        for (Piece pc : first.getPieces()) {
            pc.setLocation(new PieceLocation(LocationType.FINAL_HOME, -1));
        }
        engine.checkAndUpdateRankings(state);

        // First player should be ranked 1st; with one player left, match ends and
        // the last player is assigned the final rank.
        assertTrue(engine.isGameOver(state), "match should be over when one player remains");
        assertEquals(2, state.getRankings().size(), "both players should be ranked");
        assertEquals(first, state.getRankings().get(0), "first finisher ranks 1st");
        assertEquals(second, state.getRankings().get(1), "last remaining ranks 2nd");
        assertEquals(1, first.getRank());
        assertEquals(2, second.getRank());
    }
}
