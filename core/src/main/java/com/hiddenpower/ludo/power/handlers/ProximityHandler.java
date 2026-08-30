package com.hiddenpower.ludo.power.handlers;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.power.ConditionHandler;
import com.hiddenpower.ludo.power.LeafCondition;

/**
 * Evaluates PROXIMITY condition.
 * <p>
 * Checks if any opponent piece on the shared path is within N cells (ahead or behind)
 * of any of the activating player's pieces on the shared path.
 * <p>
 * Parameters:
 * <ul>
 *   <li>"withinCells" (required): maximum distance (inclusive) for proximity check</li>
 * </ul>
 */
public class ProximityHandler implements ConditionHandler {

    private static final int SHARED_PATH_SIZE = 52;

    @Override
    public boolean evaluate(LeafCondition condition, GameState state, Player activator) {
        Object withinCellsParam = condition.getParams().get("withinCells");
        if (withinCellsParam == null) {
            return false;
        }

        int withinCells = toInt(withinCellsParam);

        for (Piece myPiece : activator.getPieces()) {
            if (myPiece.getLocation().getType() != LocationType.SHARED_PATH) {
                continue;
            }
            int myPos = myPiece.getLocation().getCellIndex();

            for (Player opponent : state.getPlayers()) {
                if (opponent == activator) {
                    continue;
                }
                for (Piece oppPiece : opponent.getPieces()) {
                    if (oppPiece.getLocation().getType() != LocationType.SHARED_PATH) {
                        continue;
                    }
                    int oppPos = oppPiece.getLocation().getCellIndex();
                    int distance = circularDistance(myPos, oppPos);
                    if (distance <= withinCells) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Calculates the minimum circular distance between two positions on the shared path.
     * Checks both directions (ahead and behind) and returns the smaller distance.
     */
    private int circularDistance(int pos1, int pos2) {
        int forward = (pos2 - pos1 + SHARED_PATH_SIZE) % SHARED_PATH_SIZE;
        int backward = (pos1 - pos2 + SHARED_PATH_SIZE) % SHARED_PATH_SIZE;
        return Math.min(forward, backward);
    }

    private int toInt(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return Integer.parseInt(value.toString());
    }
}
