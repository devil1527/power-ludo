package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;

import java.util.List;

/**
 * Validates piece movements and calculates destinations according to Ludo rules.
 * <p>
 * Movement rules:
 * <ul>
 *   <li>A piece in STARTING_AREA can only move out on a roll of 6 → goes to player's entry cell</li>
 *   <li>A piece on SHARED_PATH moves forward by diceValue cells (clockwise)</li>
 *   <li>If entering home lane: remaining cells after crossing entry point are consumed in home lane</li>
 *   <li>A piece in HOME_LANE must roll exactly the right value to reach Final_Home</li>
 *   <li>A piece in FINAL_HOME cannot move</li>
 *   <li>Self-occupation at destination blocks the move</li>
 * </ul>
 */
public interface IMoveValidator {

    /**
     * Determines whether the given piece can legally move with the given dice value.
     *
     * @param state     the current game state
     * @param piece     the piece to check
     * @param diceValue the dice result (1-6)
     * @return true if the move is valid
     */
    boolean isValidMove(GameState state, Piece piece, int diceValue);

    /**
     * Returns all pieces belonging to the given player that can legally move with the dice value.
     *
     * @param state     the current game state
     * @param player    the player whose pieces to check
     * @param diceValue the dice result (1-6)
     * @return list of movable pieces (may be empty)
     */
    List<Piece> getMovablePieces(GameState state, Player player, int diceValue);

    /**
     * Calculates the destination location for a piece given a dice value.
     * Returns null if the move is invalid.
     *
     * @param board     the game board
     * @param piece     the piece to move
     * @param diceValue the dice result (1-6)
     * @return the destination PieceLocation, or null if the move is invalid
     */
    PieceLocation calculateDestination(Board board, Piece piece, int diceValue);
}
