package com.hiddenpower.ludo.power.handlers;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.power.ConditionHandler;
import com.hiddenpower.ludo.power.LeafCondition;

/**
 * Evaluates OPPONENT_HAS_PIECE condition.
 * <p>
 * Checks if any opponent has at least one piece at the specified location type.
 * Supports an optional "exclude" parameter to filter out pieces at a secondary location.
 * <p>
 * Parameters:
 * <ul>
 *   <li>"location" (required): LocationType name (e.g., "SHARED_PATH")</li>
 *   <li>"exclude" (optional): LocationType name to exclude (e.g., "HOME_LANE")</li>
 * </ul>
 */
public class OpponentHasPieceHandler implements ConditionHandler {

    @Override
    public boolean evaluate(LeafCondition condition, GameState state, Player activator) {
        String locationParam = (String) condition.getParams().get("location");
        String excludeParam = (String) condition.getParams().get("exclude");

        if (locationParam == null) {
            return false;
        }

        LocationType requiredLocation = LocationType.valueOf(locationParam);
        LocationType excludeLocation = excludeParam != null ? LocationType.valueOf(excludeParam) : null;

        for (Player player : state.getPlayers()) {
            if (player == activator) {
                continue;
            }
            for (Piece piece : player.getPieces()) {
                if (piece.getLocation().getType() == requiredLocation) {
                    if (excludeLocation == null || piece.getLocation().getType() != excludeLocation) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
