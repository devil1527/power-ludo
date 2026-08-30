package com.hiddenpower.ludo.power.handlers;

import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.power.EffectAction;
import com.hiddenpower.ludo.power.EffectResult;
import com.hiddenpower.ludo.power.IEffectActionHandler;

import java.util.Collections;
import java.util.Map;

/**
 * Handler for PROTECT effect action.
 * Applies shield or ghost effect with a duration to the target piece.
 * <p>
 * Params:
 * - effect_type: "SHIELD" or "GHOST"
 * - duration: int number of turns (will be tracked by DurationTracker)
 */
public class ProtectHandler implements IEffectActionHandler {

    @Override
    public EffectResult execute(EffectAction action, GameState state, Player activator, Piece target) {
        if (target == null) {
            return EffectResult.failure("PROTECT requires a target piece");
        }

        Map<String, Object> params = action.getParams();
        String effectType = (String) params.get("effect_type");

        if (effectType == null) {
            effectType = "SHIELD"; // default
        }

        switch (effectType) {
            case "SHIELD" -> {
                target.setShielded(true);
                int duration = getIntParam(params, "duration", 2);
                target.setShieldTurnsRemaining(duration);
            }
            case "GHOST" -> {
                target.setGhosted(true);
                int duration = getIntParam(params, "duration", 3);
                target.setGhostTurnsRemaining(duration);
            }
            default -> {
                return EffectResult.failure("Unknown PROTECT effect_type: " + effectType);
            }
        }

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
