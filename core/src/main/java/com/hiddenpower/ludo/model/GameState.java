package com.hiddenpower.ludo.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Complete game snapshot representing the full state of a Hidden Powers Ludo match.
 * <p>
 * Holds the board, all players, the current turn state, any active duration-based effects,
 * player rankings (in finish order), and whether the match is over.
 */
public class GameState {

    private Board board;
    private List<Player> players;           // 2-4 players
    private int activePlayerIndex;
    private TurnState currentTurn;          // TurnState (same package, created in parallel)
    // TODO: Replace List<Object> with List<ActiveEffect> once ActiveEffect is implemented (Phase 5)
    private List<Object> activeEffects;
    private List<Player> rankings;          // Completed players in finish order
    private boolean matchOver;

    /** Snapshot of all piece locations at the start of the current turn sequence,
     * used to revert the entire turn on a third consecutive six. */
    private java.util.Map<Piece, PieceLocation> turnStartSnapshot;

    /**
     * Creates a new GameState with the given board and players.
     * <p>
     * Initializes activePlayerIndex to 0, activeEffects and rankings as empty lists,
     * matchOver as false, and currentTurn as null (to be set when the first turn begins).
     *
     * @param board   the game board
     * @param players the list of players (2-4)
     */
    public GameState(Board board, List<Player> players) {
        if (board == null) {
            throw new IllegalArgumentException("board must not be null");
        }
        if (players == null || players.size() < 2 || players.size() > 4) {
            throw new IllegalArgumentException("players must be a list of 2 to 4 players");
        }
        this.board = board;
        this.players = players;
        this.activePlayerIndex = 0;
        this.currentTurn = null;
        this.activeEffects = new ArrayList<>();
        this.rankings = new ArrayList<>();
        this.matchOver = false;
    }

    // ========== Getters and Setters ==========

    public Board getBoard() {
        return board;
    }

    public void setBoard(Board board) {
        this.board = board;
    }

    public List<Player> getPlayers() {
        return players;
    }

    public void setPlayers(List<Player> players) {
        this.players = players;
    }

    public int getActivePlayerIndex() {
        return activePlayerIndex;
    }

    public void setActivePlayerIndex(int activePlayerIndex) {
        this.activePlayerIndex = activePlayerIndex;
    }

    public TurnState getCurrentTurn() {
        return currentTurn;
    }

    public void setCurrentTurn(TurnState currentTurn) {
        this.currentTurn = currentTurn;
    }

    public List<Object> getActiveEffects() {
        return activeEffects;
    }

    public void setActiveEffects(List<Object> activeEffects) {
        this.activeEffects = activeEffects;
    }

    public List<Player> getRankings() {
        return rankings;
    }

    public void setRankings(List<Player> rankings) {
        this.rankings = rankings;
    }

    public boolean isMatchOver() {
        return matchOver;
    }

    public void setMatchOver(boolean matchOver) {
        this.matchOver = matchOver;
    }

    /**
     * Returns the currently active player based on activePlayerIndex.
     *
     * @return the active Player
     */
    /** Returns the snapshot of piece locations captured at the current turn sequence start. */
    public java.util.Map<Piece, PieceLocation> getTurnStartSnapshot() {
        return turnStartSnapshot;
    }

    /** Sets the snapshot of piece locations for the current turn sequence. */
    public void setTurnStartSnapshot(java.util.Map<Piece, PieceLocation> snapshot) {
        this.turnStartSnapshot = snapshot;
    }

    public Player getActivePlayer() {
        return players.get(activePlayerIndex);
    }

    @Override
    public String toString() {
        return "GameState[players=" + players.size()
                + ", activePlayerIndex=" + activePlayerIndex
                + ", matchOver=" + matchOver
                + ", rankings=" + rankings.size()
                + "]";
    }
}
