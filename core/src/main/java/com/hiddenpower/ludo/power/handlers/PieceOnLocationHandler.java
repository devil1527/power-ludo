package com.hiddenpower.ludo.power.handlers;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.power.ConditionHandler;
import com.hiddenpower.ludo.power.LeafCondition;

/**
 * Evaluates PIECE_ON_LOCATION condition.
 * <p>
 * Checks if the activating player has at least one piece at the specified location type.
 * <p>
 * Parameters:
 * <ul>
 *   <li>"location" (required): LocationType name (e.g., "SHARED_PATH", "HOME_LANE")</li>
 * </ul>
 */
public class PieceOnLocationHandler implements ConditionHandler {

    @Override
    public boolean evaluate(LeafCondition condition, GameState state, Player activator) {
        String locationParam = (String) condition.getParams().get("location");
        if (locationParam == null) {
            return false;
        }

        LocationType requiredLocation = LocationType.valueOf(locationParam);

        for (Piece piece : activator.getPieces()) {
            if (piece.getLocation().getType() == requiredLocation) {
                return true;
            }
        }
        return false;
    }
}
