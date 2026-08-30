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
import java.util.Map;

/**
 * Handler for PUSH_BACK effect action.
 * Pushes an opponent piece backward (counter-clockwise) by N cells on the shared path.
 * <p>
 * Params:
 * - cells: int number of cells to push back (default 1)
 */
public class PushBackHandler implements IEffectActionHandler {

    @Override
    public EffectResult execute(EffectAction action, GameState state, Player activator, Piece target) {
        if (target == null) {
            return EffectResult.failure("PUSH_BACK requires a target piece");
        }

        if (target.getLocation().getType() != LocationType.SHARED_PATH) {
            return EffectResult.failure("PUSH_BACK target must be on the shared path");
        }

        Map<String, Object> params = action.getParams();
        int cells = getIntParam(params, "cells", 1);

        if (cells <= 0) {
            return EffectResult.failure("PUSH_BACK cells must be positive");
        }

        int currentCell = target.getLocation().getCellIndex();
        int newCell = (currentCell - cells + 52) % 52;

        target.setLocation(new PieceLocation(LocationType.SHARED_PATH, newCell));
        return EffectResult.success(Collections.singletonList(target));
    }

    private int getIntParam(Map<String, Object> params, String key, int defaultValue) {
        Object value = params.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return defaultValue;
    }
}
