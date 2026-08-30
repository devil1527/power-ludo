package com.hiddenpower.ludo.power.handlers;

import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.power.EffectAction;
import com.hiddenpower.ludo.power.EffectResult;
import com.hiddenpower.ludo.power.IEffectActionHandler;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

/**
 * Handler for MOVE_TO effect action.
 * Moves a piece to a specified destination type (e.g., ANY_UNOCCUPIED_SAFE_CELL).
 * <p>
 * Params:
 * - destination: String describing where to move (e.g., "ANY_UNOCCUPIED_SAFE_CELL", "FORWARD_BY_DICE")
 * - constraints: optional map with "exclude_home_lane": true, etc.
 */
public class MoveToHandler implements IEffectActionHandler {

    @Override
    public EffectResult execute(EffectAction action, GameState state, Player activator, Piece target) {
        if (target == null) {
            return EffectResult.failure("MOVE_TO requires a target piece");
        }

        Map<String, Object> params = action.getParams();
        String destination = (String) params.get("destination");

        if (destination == null) {
            return EffectResult.failure("MOVE_TO action missing 'destination' parameter");
        }

        return switch (destination) {
            case "ANY_UNOCCUPIED_SAFE_CELL" -> moveToUnoccupiedSafeCell(state, activator, target, params);
            case "FORWARD_BY_DICE" -> moveForwardByDice(state, activator, target);
            default -> EffectResult.failure("Unknown MOVE_TO destination: " + destination);
        };
    }

    private EffectResult moveToUnoccupiedSafeCell(GameState state, Player activator, Piece target,
                                                   Map<String, Object> params) {
        Board board = state.getBoard();
        Set<Integer> safeCells = board.getSafeCellIndices();
        boolean excludeHomeLane = Boolean.TRUE.equals(params.get("exclude_home_lane"));

        // Find an unoccupied safe cell
        for (int safeCellIndex : safeCells) {
            if (isCellUnoccupied(state, safeCellIndex)) {
                // Move the piece there
                target.setLocation(new PieceLocation(LocationType.SHARED_PATH, safeCellIndex));
                return EffectResult.success(Collections.singletonList(target));
            }
        }

        return EffectResult.failure("No unoccupied safe cell available");
    }

    private EffectResult moveForwardByDice(GameState state, Player activator, Piece target) {
        if (target.getLocation().getType() != LocationType.SHARED_PATH) {
            return EffectResult.failure("Piece not on shared path for FORWARD_BY_DICE");
        }

        int diceResult = state.getCurrentTurn() != null ? state.getCurrentTurn().getDiceResult() : 0;
        if (diceResult <= 0) {
            return EffectResult.failure("No valid dice result for FORWARD_BY_DICE");
        }

        Board board = state.getBoard();
        PlayerColor color = target.getOwner();
        int currentCell = target.getLocation().getCellIndex();

        // Check if enters home lane
        if (board.entersHomeLane(color, currentCell, diceResult)) {
            int remaining = board.cellsUntilHomeLaneEntry(color, currentCell);
            int homeLanePos = diceResult - remaining - 1;
            if (homeLanePos > 5) {
                return EffectResult.failure("Dice overshoots Final Home");
            }
            if (homeLanePos == 5) {
                target.setLocation(new PieceLocation(LocationType.FINAL_HOME, 0));
            } else {
                target.setLocation(new PieceLocation(LocationType.HOME_LANE, homeLanePos));
            }
        } else {
            int newIndex = (currentCell + diceResult) % 52;
            target.setLocation(new PieceLocation(LocationType.SHARED_PATH, newIndex));
        }

        return EffectResult.success(Collections.singletonList(target));
    }

    private boolean isCellUnoccupied(GameState state, int cellIndex) {
        for (Player p : state.getPlayers()) {
            for (Piece piece : p.getPieces()) {
                if (piece.getLocation().getType() == LocationType.SHARED_PATH
                        && piece.getLocation().getCellIndex() == cellIndex) {
                    return false;
                }
            }
        }
        return true;
    }
}
