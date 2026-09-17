package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.config.GameConfig;
import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates piece movements and calculates destinations according to standard Ludo rules.
 * <p>
 * Uses the Board's path-distance API for all movement calculations.
 * Does not contain any rendering logic.
 * <p>
 * Distance model (relative to player's entry point):
 * <ul>
 *   <li>Distance 0–50: on shared path</li>
 *   <li>Distance 51–56: home lane cells 0–5</li>
 *   <li>Distance 57: Final_Home</li>
 * </ul>
 */
public class MoveValidator implements IMoveValidator {

    /** Distance at which a piece enters the home lane (first home lane cell). */
    private static final int HOME_LANE_START_DISTANCE = 51;

    /** Distance representing Final_Home (one past the last home lane cell). */
    private static final int FINAL_HOME_DISTANCE = HOME_LANE_START_DISTANCE + GameConfig.HOME_LANE_SIZE;

    @Override
    public boolean isValidMove(GameState state, Piece piece, int diceValue) {
        Board board = state.getBoard();
        PieceLocation destination = calculateDestination(board, piece, diceValue);
        if (destination == null) {
            return false;
        }
        // Self-occupation blocks the move: two of the same player's pieces
        // cannot occupy the same cell on shared path or home lane
        if (isSelfOccupied(state, piece, destination)) {
            return false;
        }
        return true;
    }

    @Override
    public List<Piece> getMovablePieces(GameState state, Player player, int diceValue) {
        List<Piece> movable = new ArrayList<>();
        for (Piece piece : player.getPieces()) {
            if (isValidMove(state, piece, diceValue)) {
                movable.add(piece);
            }
        }
        return movable;
    }

    @Override
    public PieceLocation calculateDestination(Board board, Piece piece, int diceValue) {
        PieceLocation current = piece.getLocation();
        LocationType locType = current.getType();

        switch (locType) {
            case STARTING_AREA:
                return calculateFromStartingArea(board, piece, diceValue);
            case SHARED_PATH:
                return calculateFromSharedPath(board, piece, diceValue);
            case HOME_LANE:
                return calculateFromHomeLane(piece, diceValue);
            case FINAL_HOME:
                // Pieces in Final_Home cannot move
                return null;
            default:
                return null;
        }
    }

    /**
     * A piece in STARTING_AREA can only move out on a roll of 6.
     * It enters the board at the player's entry cell according to the board topology.
     */
    private PieceLocation calculateFromStartingArea(Board board, Piece piece, int diceValue) {
        if (diceValue != 6) {
            return null;
        }
        // Piece moves to player's entry cell on the shared path
        PlayerColor color = piece.getOwner();
        int entryCell = (board != null) ? board.getEntryPosition(color) : getEntryPosition(color);
        return new PieceLocation(LocationType.SHARED_PATH, entryCell);
    }

    /**
     * A piece on SHARED_PATH moves forward by diceValue cells.
     * If the total distance from the player's entry exceeds 50, the piece enters home lane.
     */
    private PieceLocation calculateFromSharedPath(Board board, Piece piece, int diceValue) {
        PlayerColor color = piece.getOwner();
        int currentCell = piece.getLocation().getCellIndex();
        int currentDistance = board.getDistanceFromPlayerEntry(color, currentCell);
        int newDistance = currentDistance + diceValue;

        if (newDistance <= 50) {
            // Still on shared path
            int newCell = board.getSharedCellAtDistance(color, newDistance);
            return new PieceLocation(LocationType.SHARED_PATH, newCell);
        } else if (newDistance >= HOME_LANE_START_DISTANCE && newDistance <= HOME_LANE_START_DISTANCE + GameConfig.HOME_LANE_SIZE - 1) {
            // Enters home lane: home lane cell index = newDistance - 51
            int homeLaneIndex = newDistance - HOME_LANE_START_DISTANCE;
            return new PieceLocation(LocationType.HOME_LANE, homeLaneIndex);
        } else if (newDistance == FINAL_HOME_DISTANCE) {
            // Reaches Final_Home exactly
            return new PieceLocation(LocationType.FINAL_HOME, -1);
        } else {
            // Overshooting Final_Home — invalid
            return null;
        }
    }

    /**
     * A piece in HOME_LANE at index H:
     * - If H + dice < HOME_LANE_SIZE (6): moves to cell H + dice
     * - If H + dice == HOME_LANE_SIZE (6): reaches Final_Home
     * - If H + dice > HOME_LANE_SIZE (6): invalid (overshooting)
     */
    private PieceLocation calculateFromHomeLane(Piece piece, int diceValue) {
        int currentIndex = piece.getLocation().getCellIndex();
        int newIndex = currentIndex + diceValue;

        if (newIndex < GameConfig.HOME_LANE_SIZE) {
            // Move forward within home lane
            return new PieceLocation(LocationType.HOME_LANE, newIndex);
        } else if (newIndex == GameConfig.HOME_LANE_SIZE) {
            // Exactly reach Final_Home
            return new PieceLocation(LocationType.FINAL_HOME, -1);
        } else {
            // Overshooting Final_Home — invalid
            return null;
        }
    }

    private boolean isSelfOccupied(GameState state, Piece movingPiece, PieceLocation destination) {
        // Multiple pieces may share FINAL_HOME; never block there.
        if (destination.getType() == LocationType.FINAL_HOME) {
            return false;
        }
        // Exiting starting yard on a roll of 6 is never blocked by friendly pieces on the entry cell
        if (movingPiece.getLocation().getType() == LocationType.STARTING_AREA) {
            return false;
        }

        PlayerColor owner = movingPiece.getOwner();

        // Find the player who owns this piece
        Player player = findPlayer(state, owner);
        if (player == null) {
            return false;
        }

        for (Piece otherPiece : player.getPieces()) {
            if (otherPiece == movingPiece) {
                continue;
            }
            // Pieces already in FINAL_HOME never block any cell
            if (otherPiece.getLocation().getType() == LocationType.FINAL_HOME) {
                continue;
            }
            if (otherPiece.getLocation().equals(destination)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Finds the player with the given color in the game state.
     */
    private Player findPlayer(GameState state, PlayerColor color) {
        for (Player player : state.getPlayers()) {
            if (player.getColor() == color) {
                return player;
            }
        }
        return null;
    }

    /**
     * Returns the entry position on the shared path for the given player color.
     */
    private int getEntryPosition(PlayerColor color) {
        switch (color) {
            case RED: return GameConfig.RED_ENTRY;
            case BLUE: return GameConfig.BLUE_ENTRY;
            case GREEN: return GameConfig.GREEN_ENTRY;
            case YELLOW: return GameConfig.YELLOW_ENTRY;
            default: throw new IllegalArgumentException("Unknown color: " + color);
        }
    }
}
