package com.hiddenpower.ludo.power.handlers;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.power.EffectAction;
import com.hiddenpower.ludo.power.EffectResult;
import com.hiddenpower.ludo.power.IEffectActionHandler;

import java.util.Collections;

/**
 * Handler for SEND_HOME effect action.
 * Sends the target piece back to its owner's Starting_Area.
 * <p>
 * Respects shield/ghost protection: if the target is shielded or ghosted,
 * the send-home is rejected.
 */
public class SendHomeHandler implements IEffectActionHandler {

    @Override
    public EffectResult execute(EffectAction action, GameState state, Player activator, Piece target) {
        if (target == null) {
            return EffectResult.failure("SEND_HOME requires a target piece");
        }

        // Cannot send a piece that's already in starting area or final home
        LocationType currentLocationType = target.getLocation().getType();
        if (currentLocationType == LocationType.STARTING_AREA) {
            return EffectResult.failure("Target piece is already in Starting Area");
        }
        if (currentLocationType == LocationType.FINAL_HOME) {
            return EffectResult.failure("Cannot send a piece in Final Home back to start");
        }

        // Check for shield/ghost protection
        if (target.isShielded()) {
            return EffectResult.failure("Target piece is shielded and cannot be sent home");
        }
        if (target.isGhosted()) {
            return EffectResult.failure("Target piece is ghosted and cannot be sent home");
        }

        // Send the piece to its owner's Starting Area
        target.setLocation(new PieceLocation(LocationType.STARTING_AREA, -1));
        return EffectResult.success(Collections.singletonList(target));
    }
}
