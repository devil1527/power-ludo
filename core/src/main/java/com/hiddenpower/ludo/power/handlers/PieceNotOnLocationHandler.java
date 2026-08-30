package com.hiddenpower.ludo.power.handlers;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.power.ConditionHandler;
import com.hiddenpower.ludo.power.LeafCondition;

/**
 * Evaluates PIECE_NOT_ON_LOCATION condition.
 * <p>
 * Checks if the activating player has at least one piece that is NOT at the specified
 * location type. This is the inverse check — it looks for pieces outside the given location.
 * <p>
 * Parameters:
 * <ul>
 *   <li>"location" (required): LocationType name to check NOT being at (e.g., "FINAL_HOME")</li>
 * </ul>
 */
public class PieceNotOnLocationHandler implements ConditionHandler {

    @Override
    public boolean evaluate(LeafCondition condition, GameState state, Player activator) {
        String locationParam = (String) condition.getParams().get("location");
        if (locationParam == null) {
            return false;
        }

        LocationType excludeLocation = LocationType.valueOf(locationParam);

        for (Piece piece : activator.getPieces()) {
            if (piece.getLocation().getType() != excludeLocation) {
                return true;
            }
        }
        return false;
    }
}
