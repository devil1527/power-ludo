package com.hiddenpower.ludo.power.handlers;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.power.ConditionHandler;
import com.hiddenpower.ludo.power.LeafCondition;

/**
 * Evaluates NOT_LAST_REMAINING_PIECE condition.
 * <p>
 * Returns true only if the activating player has more than one piece at the
 * relevant location (specified in params, defaults to SHARED_PATH). This prevents
 * players from using powers that would leave them with zero active board presence.
 * <p>
 * Parameters:
 * <ul>
 *   <li>"location" (optional): LocationType name to check (defaults to "SHARED_PATH")</li>
 * </ul>
 */
public class NotLastRemainingPieceHandler implements ConditionHandler {

    @Override
    public boolean evaluate(LeafCondition condition, GameState state, Player activator) {
        String locationParam = (String) condition.getParams().get("location");
        LocationType targetLocation = locationParam != null
                ? LocationType.valueOf(locationParam)
                : LocationType.SHARED_PATH;

        int count = 0;
        for (Piece piece : activator.getPieces()) {
            if (piece.getLocation().getType() == targetLocation) {
                count++;
                if (count > 1) {
                    return true;
                }
            }
        }
        return false;
    }
}
