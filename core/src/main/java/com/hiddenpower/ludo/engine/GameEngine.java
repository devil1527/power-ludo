package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.event.CaptureEvent;
import com.hiddenpower.ludo.event.DiceRolledEvent;
import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.event.PieceMoveEvent;
import com.hiddenpower.ludo.event.TurnEndEvent;
import com.hiddenpower.ludo.event.TurnStartEvent;
import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.TurnPhase;
import com.hiddenpower.ludo.model.TurnState;

import java.util.ArrayList;
import java.util.List;

/**
 * Core game engine managing session initialization, turn flow, dice rolling,
 * and piece movement for Hidden Powers Ludo.
 * <p>
 * Delegates movement validation to {@link IMoveValidator} and dice generation
 * to {@link IDiceRoller}. Publishes events through the {@link EventBus} at
 * each state transition.
 */
public class GameEngine {

    private final IDiceRoller diceRoller;
    private final IMoveValidator moveValidator;
    private final EventBus eventBus;

    public GameEngine(IDiceRoller diceRoller, IMoveValidator moveValidator, EventBus eventBus) {
        if (diceRoller == null) {
            throw new IllegalArgumentException("diceRoller must not be null");
        }
        if (moveValidator == null) {
            throw new IllegalArgumentException("moveValidator must not be null");
        }
        if (eventBus == null) {
            throw new IllegalArgumentException("eventBus must not be null");
        }
        this.diceRoller = diceRoller;
        this.moveValidator = moveValidator;
        this.eventBus = eventBus;
    }

    /**
     * Initializes a new game session with the given number of players.
     * <p>
     * Color assignments:
     * <ul>
     *   <li>2 players: Red, Yellow (opposite corners)</li>
     *   <li>3 players: Red, Blue, Yellow</li>
     *   <li>4 players: Red, Blue, Green, Yellow</li>
     * </ul>
     * All pieces start in their owner's Starting_Area.
     *
     * @param playerCount the number of players (must be 2, 3, or 4)
     * @return a new GameState ready for the first turn
     * @throws IllegalArgumentException if playerCount is not 2, 3, or 4
     */
    public GameState initializeSession(int playerCount) {
        if (playerCount < 2 || playerCount > 4) {
            throw new IllegalArgumentException(
                    "Player count must be 2, 3, or 4, got: " + playerCount);
        }

        Board board = new Board();
        List<Player> players = createPlayers(playerCount);

        return new GameState(board, players);
    }

    /**
     * Begins a new turn for the active player in the given game state.
     * <p>
     * Creates a TurnState, sets the phase to BEFORE_ROLL, attaches it to the
     * game state, and publishes a {@link TurnStartEvent}.
     *
     * @param state the current game state
     * @return the newly created TurnState
     */
    public TurnState beginTurn(GameState state) {
        Player activePlayer = state.getActivePlayer();
        TurnState turnState = new TurnState(activePlayer);
        turnState.setPhase(TurnPhase.BEFORE_ROLL);
        state.setCurrentTurn(turnState);

        captureTurnStartSnapshot(state);
        eventBus.publish(new TurnStartEvent(activePlayer.getColor(), 0));

        return turnState;
    }

    /**
     * Rolls the dice for the active player's current turn.
     * <p>
     * Uses the injected {@link IDiceRoller} to produce a result, stores it
     * in the turn state, advances the phase to AFTER_ROLL, and publishes
     * a {@link DiceRolledEvent}.
     * <p>
     * Also tracks the consecutive-six counter on both the Player and TurnState.
     * If the result is 6, the counter is incremented. If non-6, it resets to 0.
     *
     * @param state the current game state (must have a current turn)
     * @return the updated game state
     */
    public GameState rollDice(GameState state) {
        TurnState turnState = state.getCurrentTurn();
        int result = diceRoller.roll();
        turnState.setDiceResult(result);
        turnState.setPhase(TurnPhase.AFTER_ROLL);

        Player activePlayer = turnState.getActivePlayer();

        // Track consecutive-six count
        if (result == 6) {
            activePlayer.setConsecutiveSixCount(activePlayer.getConsecutiveSixCount() + 1);
        } else {
            activePlayer.setConsecutiveSixCount(0);
        }
        turnState.setConsecutiveSixCount(activePlayer.getConsecutiveSixCount());

        eventBus.publish(new DiceRolledEvent(activePlayer.getColor(), result));

        return state;
    }

    /**
     * Handles the third consecutive six rule.
     * <p>
     * When a player rolls three consecutive 6s:
     * <ul>
     *   <li>The ENTIRE turn is nullified: all pieces revert to their turn-start positions</li>
     *   <li>All movements from rolls 1 and 2 (including captures) are undone</li>
     *   <li>Piece positions are restored from the snapshot taken at beginTurn</li>
     *   <li>The player's consecutive-six counter is reset to 0</li>
     *   <li>The turn phase is set to TURN_END</li>
     *   <li>The player's consecutive-six counter is reset to 0</li>
     * </ul>
     *
     * @param state the current game state
     * @return the updated game state (with no movement performed for the third roll)
     */
    public GameState handleThirdConsecutiveSix(GameState state) {
        TurnState turnState = state.getCurrentTurn();
        Player activePlayer = turnState.getActivePlayer();

        turnState.setPhase(TurnPhase.TURN_END);
        // Full turn reversion: undo every piece movement made during this turn
        // sequence (including captures), returning all pieces to their turn-start
        // positions. The third six nullifies the entire turn.
        restoreTurnStartSnapshot(state);
        activePlayer.setConsecutiveSixCount(0);
        turnState.setConsecutiveSixCount(0);

        return state;
    }

    /**
     * Moves the specified piece according to the current dice result.
     * <p>
     * Calculates the destination using the {@link IMoveValidator}, updates the
     * piece's location, and publishes a {@link PieceMoveEvent}.
     * <p>
     * NOTE: This method does NOT check for captures â€” that is handled separately.
     *
     * @param state the current game state
     * @param piece the piece to move
     * @return the updated game state
     */
    public GameState movePiece(GameState state, Piece piece) {
        TurnState turnState = state.getCurrentTurn();
        int diceValue = turnState.getDiceResult();
        Board board = state.getBoard();

        PieceLocation from = piece.getLocation();
        PieceLocation destination = moveValidator.calculateDestination(board, piece, diceValue);

        piece.setLocation(destination);

        eventBus.publish(new PieceMoveEvent(piece.getOwner(), piece.getId(), from, destination));

        return state;
    }

    /**
     * Advances the turn state to the next phase in sequence.
     * <p>
     * Phase progression:
     * BEFORE_ROLL â†’ DICE_ROLL â†’ AFTER_ROLL â†’ MOVEMENT â†’ MOVE_EXECUTION â†’ CAPTURE_CHECK â†’ TURN_END
     *
     * @param turnState the current turn state
     * @return the updated turn state with the next phase set
     */
    /**
     * Captures the current locations of ALL pieces (all players) as the turn-start
     * snapshot. Called at beginTurn (the start of a turn sequence), NOT at beginBonusTurn,
     * so the snapshot spans the entire six-bonus sequence.
     */
    private void captureTurnStartSnapshot(GameState state) {
        java.util.Map<Piece, PieceLocation> snapshot = new java.util.HashMap<>();
        for (Player player : state.getPlayers()) {
            for (Piece piece : player.getPieces()) {
                snapshot.put(piece, piece.getLocation());
            }
        }
        state.setTurnStartSnapshot(snapshot);
    }

    /**
     * Restores all pieces to their turn-start snapshot positions, undoing every
     * move made during the turn sequence. Used to nullify a turn on a third six.
     */
    private void restoreTurnStartSnapshot(GameState state) {
        java.util.Map<Piece, PieceLocation> snapshot = state.getTurnStartSnapshot();
        if (snapshot == null) {
            return;
        }
        for (java.util.Map.Entry<Piece, PieceLocation> entry : snapshot.entrySet()) {
            entry.getKey().setLocation(entry.getValue());
        }
    }


    public TurnState advancePhase(TurnState turnState) {
        TurnPhase currentPhase = turnState.getPhase();
        TurnPhase nextPhase;

        switch (currentPhase) {
            case BEFORE_ROLL:
                nextPhase = TurnPhase.DICE_ROLL;
                break;
            case DICE_ROLL:
                nextPhase = TurnPhase.AFTER_ROLL;
                break;
            case AFTER_ROLL:
                nextPhase = TurnPhase.MOVEMENT;
                break;
            case MOVEMENT:
                nextPhase = TurnPhase.MOVE_EXECUTION;
                break;
            case MOVE_EXECUTION:
                nextPhase = TurnPhase.CAPTURE_CHECK;
                break;
            case CAPTURE_CHECK:
                nextPhase = TurnPhase.TURN_END;
                break;
            case TURN_END:
                // Already at the end â€” stay at TURN_END
                nextPhase = TurnPhase.TURN_END;
                break;
            default:
                nextPhase = TurnPhase.TURN_END;
                break;
        }

        turnState.setPhase(nextPhase);
        return turnState;
    }

    // ========== Capture Mechanics ==========

    /**
     * Checks if a capture should occur after the given piece has moved to its current location.
     * <p>
     * A capture occurs when:
     * <ul>
     *   <li>The piece is on the SHARED_PATH (not home lane, starting area, or final home)</li>
     *   <li>The cell is NOT a safe cell</li>
     *   <li>One or more opponent pieces occupy the same shared-path cell</li>
     *   <li>Those opponent pieces are not shielded or ghosted</li>
     * </ul>
     *
     * @param state      the current game state
     * @param movedPiece the piece that just moved
     * @return a CaptureResult describing whether capture occurred and which pieces were captured
     */
    public CaptureResult checkCapture(GameState state, Piece movedPiece) {
        PieceLocation location = movedPiece.getLocation();

        // Capture only happens on SHARED_PATH
        if (location.getType() != LocationType.SHARED_PATH) {
            return CaptureResult.noCapture();
        }

        int cellIndex = location.getCellIndex();
        Board board = state.getBoard();

        // No capture on safe cells
        if (board.getSafeCellIndices().contains(cellIndex)) {
            return CaptureResult.noCapture();
        }

        // Find all opponent pieces at the same shared-path cell
        PlayerColor captorColor = movedPiece.getOwner();
        List<Piece> vulnerableOpponents = new ArrayList<>();

        for (Player player : state.getPlayers()) {
            if (player.getColor() == captorColor) {
                continue; // Skip the captor's own pieces
            }
            for (Piece piece : player.getPieces()) {
                PieceLocation pieceLoc = piece.getLocation();
                if (pieceLoc.getType() == LocationType.SHARED_PATH
                        && pieceLoc.getCellIndex() == cellIndex) {
                    // Check if the piece is immune (shielded or ghosted)
                    if (!piece.isShielded() && !piece.isGhosted()) {
                        vulnerableOpponents.add(piece);
                    }
                }
            }
        }

        if (vulnerableOpponents.isEmpty()) {
            return CaptureResult.noCapture();
        }

        return CaptureResult.capture(vulnerableOpponents, movedPiece);
    }

    /**
     * Executes a capture: sends all captured pieces back to their owner's Starting_Area
     * and publishes a {@link CaptureEvent} for each captured piece.
     *
     * @param state         the current game state
     * @param captureResult the capture result from {@link #checkCapture(GameState, Piece)}
     * @return the updated game state
     */
    public GameState executeCapture(GameState state, CaptureResult captureResult) {
        if (!captureResult.isCaptureOccurred()) {
            return state;
        }

        Piece captor = captureResult.getCaptor();

        for (Piece captured : captureResult.getCapturedPieces()) {
            // Send captured piece back to Starting_Area
            captured.setLocation(new PieceLocation(LocationType.STARTING_AREA, -1));

            // Publish CaptureEvent
            eventBus.publish(new CaptureEvent(
                    captor.getOwner(),
                    captured.getOwner(),
                    captured.getId()
            ));
        }

        return state;
    }

    // ========== Bonus Turn Logic ==========

    /**
     * Determines whether a bonus turn should be granted.
     * <p>
     * A bonus turn is granted when:
     * <ul>
     *   <li>The dice result is 6 and it is NOT the third consecutive 6, OR</li>
     *   <li>A capture occurred</li>
     * </ul>
     * However, if it IS the third consecutive 6, no bonus is granted regardless
     * of capture (because the third roll is discarded entirely and the turn ends).
     *
     * @param turn          the current turn state
     * @param captureResult the result of the capture check
     * @return true if a bonus turn should be granted
     */
    public boolean shouldGrantBonusTurn(TurnState turn, CaptureResult captureResult) {
        return shouldGrantBonusTurn(turn, captureResult, null);
    }

    public boolean shouldGrantBonusTurn(TurnState turn, CaptureResult captureResult, Piece lastMovedPiece) {
        // Third consecutive 6 takes absolute precedence — no bonus regardless of capture
        if (isThirdConsecutiveSix(turn)) {
            return false;
        }
        // Reaching Final Home grants an extra chance
        if (lastMovedPiece != null && lastMovedPiece.getLocation().getType() == LocationType.FINAL_HOME) {
            return true;
        }
        if (captureResult != null && captureResult.isCaptureOccurred()) {
            return true;
        }
        if (turn != null && turn.getDiceResult() == 6) {
            return true;
        }
        return false;
    }

    /**
     * Returns true if the current roll is the third consecutive 6.
     * <p>
     * The consecutive-6 counter is tracked on TurnState and incremented each time
     * a 6 is rolled. When it reaches 3, this method returns true.
     *
     * @param turn the current turn state
     * @return true if the consecutive-6 counter has reached 3
     */
    public boolean isThirdConsecutiveSix(TurnState turn) {
        return turn.getConsecutiveSixCount() >= 3;
    }

    // ========== Ranking and Match Completion ==========

    /**
     * Checks if the given player has all four pieces in FINAL_HOME.
     *
     * @param player the player to check
     * @return true if all 4 pieces have LocationType.FINAL_HOME
     */
    public boolean hasPlayerCompleted(Player player) {
        for (Piece piece : player.getPieces()) {
            if (piece.getLocation().getType() != LocationType.FINAL_HOME) {
                return false;
            }
        }
        return true;
    }

    /**
     * Checks the game state after a move to see if any player has completed.
     * If so, assigns the next ranking and marks them as eliminated.
     * If only one active player remains, ends the match.
     */
    public void checkAndUpdateRankings(GameState state) {
        List<Player> rankings = state.getRankings();

        // Check each non-eliminated player for completion
        for (Player player : state.getPlayers()) {
            if (player.isEliminated()) {
                continue;
            }
            if (hasPlayerCompleted(player)) {
                int rank = rankings.size() + 1;
                player.setRank(rank);
                rankings.add(player);
                player.setEliminated(true);
            }
        }

        // If only 1 active player remains, end the match
        List<Player> activePlayers = new ArrayList<>();
        for (Player player : state.getPlayers()) {
            if (!player.isEliminated()) {
                activePlayers.add(player);
            }
        }

        if (activePlayers.size() <= 1) {
            if (activePlayers.size() == 1) {
                Player lastPlayer = activePlayers.get(0);
                int lastRank = rankings.size() + 1;
                lastPlayer.setRank(lastRank);
                rankings.add(lastPlayer);
                lastPlayer.setEliminated(true);
            }
            state.setMatchOver(true);
        }
    }

    /**
     * Returns true if the match is over (only one or zero active players remain).
     *
     * @param state the current game state
     * @return true if the match is over
     */
    public boolean isGameOver(GameState state) {
        if (!state.isMatchOver()) {
            checkAndUpdateRankings(state);
        }
        return state.isMatchOver();
    }

    /**
     * Returns the current rankings list (players in completion order).
     *
     * @param state the current game state
     * @return the list of ranked players in completion order
     */
    public List<Player> getRankings(GameState state) {
        return state.getRankings();
    }

    // ========== Turn Cycling ==========

    /**
     * Advances to the next active player in clockwise order, skipping eliminated players.
     * Updates the activePlayerIndex on the GameState and publishes a {@link TurnEndEvent}
     * for the old player.
     *
     * @param state the current game state
     */
    public void advanceToNextPlayer(GameState state) {
        int oldIndex = state.getActivePlayerIndex();
        Player oldPlayer = state.getPlayers().get(oldIndex);
        int playerCount = state.getPlayers().size();

        int nextIndex = (oldIndex + 1) % playerCount;
        while (state.getPlayers().get(nextIndex).isEliminated()) {
            nextIndex = (nextIndex + 1) % playerCount;
        }

        state.setActivePlayerIndex(nextIndex);

        eventBus.publish(new TurnEndEvent(oldPlayer.getColor(), 0));
    }

    /**
     * Begins a bonus turn for the same player.
     * <p>
     * Resets powerUsedThisTurn = false (each bonus turn gets a fresh power opportunity).
     * Does NOT reset consecutiveSixCount (it persists across the bonus sequence).
     *
     * @param state the current game state
     * @return the newly created TurnState for the bonus turn
     */
    public TurnState beginBonusTurn(GameState state) {
        Player activePlayer = state.getActivePlayer();

        TurnState turnState = new TurnState(activePlayer);
        turnState.setPhase(TurnPhase.BEFORE_ROLL);
        turnState.setPowerUsedThisTurn(false);
        turnState.setConsecutiveSixCount(activePlayer.getConsecutiveSixCount());

        state.setCurrentTurn(turnState);

        eventBus.publish(new TurnStartEvent(activePlayer.getColor(), 0));

        return turnState;
    }

    // ========== Private Helpers ==========

    /**
     * Creates players with the correct color assignments based on player count.
     */
    private List<Player> createPlayers(int playerCount) {
        List<Player> players = new ArrayList<>();

        switch (playerCount) {
            case 2:
                players.add(new Player(PlayerColor.RED));
                players.add(new Player(PlayerColor.GREEN));
                break;
            case 3:
                players.add(new Player(PlayerColor.RED));
                players.add(new Player(PlayerColor.BLUE));
                players.add(new Player(PlayerColor.YELLOW));
                break;
            case 4:
                players.add(new Player(PlayerColor.RED));
                players.add(new Player(PlayerColor.BLUE));
                players.add(new Player(PlayerColor.GREEN));
                players.add(new Player(PlayerColor.YELLOW));
                break;
            default:
                throw new IllegalArgumentException("Unexpected player count: " + playerCount);
        }

        return players;
    }
}
