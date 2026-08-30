package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Screen;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.power.PowerDefinition;
import com.hiddenpower.ludo.power.PowerInstance;
import com.hiddenpower.ludo.power.PowerSelectionLogic;

import java.util.List;

/**
 * LibGDX Screen for the power selection phase.
 * <p>
 * Implements pass-and-play flow:
 * <ol>
 *   <li>Show handoff screen identifying next player by color</li>
 *   <li>Player confirms readiness</li>
 *   <li>Player selects 2 powers from different categories</li>
 *   <li>Player confirms selection</li>
 *   <li>Repeat for all players</li>
 *   <li>After all players confirm, store PowerInstances and begin first turn</li>
 * </ol>
 * <p>
 * Rendering will be implemented in Phase 14. This class currently holds
 * the selection logic and pass-and-play state management.
 */
public class PowerSelectionScreen implements Screen {

    /** Phases of the selection screen flow. */
    public enum SelectionPhase {
        /** Showing handoff screen — identifies next player by color. */
        HANDOFF,
        /** Player is actively selecting powers. */
        SELECTING,
        /** All players have confirmed — ready to transition to gameplay. */
        COMPLETE
    }

    private final List<PowerDefinition> availablePowers;
    private final List<Player> players;
    private int currentPlayerIndex;
    private SelectionPhase phase;
    private PowerSelectionLogic selectionLogic;
    private boolean allPlayersConfirmed;

    /**
     * Callback interface to notify when all selections are complete.
     */
    public interface SelectionCompleteListener {
        void onAllPlayersSelected(List<Player> players);
    }

    private SelectionCompleteListener listener;

    /**
     * Creates a new PowerSelectionScreen.
     *
     * @param availablePowers the full pool of powers available for selection
     * @param players         the list of players who need to select powers
     */
    public PowerSelectionScreen(List<PowerDefinition> availablePowers, List<Player> players) {
        if (availablePowers == null || availablePowers.isEmpty()) {
            throw new IllegalArgumentException("availablePowers must not be null or empty");
        }
        if (players == null || players.isEmpty()) {
            throw new IllegalArgumentException("players must not be null or empty");
        }
        this.availablePowers = availablePowers;
        this.players = players;
        this.currentPlayerIndex = 0;
        this.phase = SelectionPhase.HANDOFF;
        this.selectionLogic = new PowerSelectionLogic(availablePowers);
        this.allPlayersConfirmed = false;
    }

    /**
     * Sets the listener to be notified when all players complete selection.
     *
     * @param listener the completion listener
     */
    public void setSelectionCompleteListener(SelectionCompleteListener listener) {
        this.listener = listener;
    }

    /**
     * Called when the current player confirms readiness (dismisses handoff screen).
     * Transitions from HANDOFF to SELECTING phase.
     */
    public void confirmReady() {
        if (phase == SelectionPhase.HANDOFF) {
            phase = SelectionPhase.SELECTING;
            selectionLogic = new PowerSelectionLogic(availablePowers);
        }
    }

    /**
     * Called when the current player confirms their power selection.
     * Stores the PowerInstances on the player and advances to the next player.
     *
     * @return true if confirmation was successful, false if selection is not confirmable
     */
    public boolean confirmSelection() {
        if (phase != SelectionPhase.SELECTING) {
            return false;
        }
        if (!selectionLogic.isConfirmable()) {
            return false;
        }

        // Store powers on current player
        PowerInstance[] powers = selectionLogic.confirm();
        players.get(currentPlayerIndex).setPowers(powers);

        // Advance to next player or complete
        currentPlayerIndex++;
        if (currentPlayerIndex >= players.size()) {
            allPlayersConfirmed = true;
            phase = SelectionPhase.COMPLETE;
            if (listener != null) {
                listener.onAllPlayersSelected(players);
            }
        } else {
            phase = SelectionPhase.HANDOFF;
            selectionLogic = new PowerSelectionLogic(availablePowers);
        }
        return true;
    }

    /**
     * Returns the current selection phase.
     */
    public SelectionPhase getPhase() {
        return phase;
    }

    /**
     * Returns the index of the current player selecting.
     */
    public int getCurrentPlayerIndex() {
        return currentPlayerIndex;
    }

    /**
     * Returns the current player who is selecting powers.
     */
    public Player getCurrentPlayer() {
        if (currentPlayerIndex < players.size()) {
            return players.get(currentPlayerIndex);
        }
        return null;
    }

    /**
     * Returns true if all players have confirmed their selections.
     */
    public boolean isAllPlayersConfirmed() {
        return allPlayersConfirmed;
    }

    /**
     * Returns the current selection logic (for the active player).
     */
    public PowerSelectionLogic getSelectionLogic() {
        return selectionLogic;
    }

    /**
     * Returns the list of players.
     */
    public List<Player> getPlayers() {
        return players;
    }

    // ====== LibGDX Screen interface — rendering stubs (Phase 14) ======

    @Override
    public void show() {
        // Rendering will be implemented in Phase 14
    }

    @Override
    public void render(float delta) {
        // Rendering will be implemented in Phase 14
    }

    @Override
    public void resize(int width, int height) {
        // Rendering will be implemented in Phase 14
    }

    @Override
    public void pause() {
        // Rendering will be implemented in Phase 14
    }

    @Override
    public void resume() {
        // Rendering will be implemented in Phase 14
    }

    @Override
    public void hide() {
        // Rendering will be implemented in Phase 14
    }

    @Override
    public void dispose() {
        // Rendering will be implemented in Phase 14
    }
}
