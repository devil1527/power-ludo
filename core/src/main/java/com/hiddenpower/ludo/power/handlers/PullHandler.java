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

/**
 * Handler for PULL effect action.
 * Pulls an opponent piece toward the activator's piece by N cells.
 * <p>
 * Params:
 * - cells: int number of cells to pull toward activator (default 1)
 */
public class PullHandler implements IEffectActionHandler {

    @Override
    public EffectResult execute(EffectAction action, GameState state, Player activator, Piece target) {
        if (target == null) {
            return EffectResult.failure("PULL requires a target piece");
        }

        if (target.getLocation().getType() != LocationType.SHARED_PATH) {
            return EffectResult.failure("PULL target must be on the shared path");
        }

        Map<String, Object> params = action.getParams();
        int cells = getIntParam(params, "cells", 1);

        if (cells <= 0) {
            return EffectResult.failure("PULL cells must be positive");
        }

        // Find activator's piece position on shared path to determine pull direction
        Piece activatorPiece = findActivatorPieceOnSharedPath(activator);
        if (activatorPiece == null) {
            return EffectResult.failure("Activator has no piece on shared path for PULL reference");
        }

        int targetCell = target.getLocation().getCellIndex();
        int activatorCell = activatorPiece.getLocation().getCellIndex();

        // Calculate the direction to pull (toward activator)
        int newCell = calculatePullDestination(targetCell, activatorCell, cells);

        target.setLocation(new PieceLocation(LocationType.SHARED_PATH, newCell));
        return EffectResult.success(Collections.singletonList(target));
    }

    /**
     * Calculates the destination cell when pulling a target toward the activator.
     * Movement is along the shortest clockwise/counter-clockwise path toward the activator.
     */
    private int calculatePullDestination(int targetCell, int activatorCell, int cells) {
        // Calculate clockwise distance from target to activator
        int clockwiseDistance = (activatorCell - targetCell + 52) % 52;
        // Calculate counter-clockwise distance
        int counterClockwiseDistance = (targetCell - activatorCell + 52) % 52;

        if (clockwiseDistance <= counterClockwiseDistance) {
            // Pull clockwise (forward)
            int pullAmount = Math.min(cells, clockwiseDistance);
            return (targetCell + pullAmount) % 52;
        } else {
            // Pull counter-clockwise (backward)
            int pullAmount = Math.min(cells, counterClockwiseDistance);
            return (targetCell - pullAmount + 52) % 52;
        }
    }

    private Piece findActivatorPieceOnSharedPath(Player activator) {
        for (Piece piece : activator.getPieces()) {
            if (piece.getLocation().getType() == LocationType.SHARED_PATH) {
                return piece;
            }
        }
        return null;
    }

    private int getIntParam(Map<String, Object> params, String key, int defaultValue) {
        Object value = params.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return defaultValue;
    }
}
