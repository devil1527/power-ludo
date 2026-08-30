package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.Piece;

import java.util.Collections;
import java.util.List;

/**
 * Result of executing an effect action or a composite effect.
 * Contains success/failure status, an optional failure reason,
 * and the list of pieces affected by the effect.
 */
public class EffectResult {

    private final boolean success;
    private final String failureReason;
    private final List<Piece> affectedPieces;

    private EffectResult(boolean success, String failureReason, List<Piece> affectedPieces) {
        this.success = success;
        this.failureReason = failureReason;
        this.affectedPieces = affectedPieces != null ? affectedPieces : Collections.emptyList();
    }

    /**
     * Creates a successful result with the given affected pieces.
     */
    public static EffectResult success(List<Piece> affectedPieces) {
        return new EffectResult(true, null, affectedPieces);
    }

    /**
     * Creates a successful result with no affected pieces.
     */
    public static EffectResult success() {
        return new EffectResult(true, null, Collections.emptyList());
    }

    /**
     * Creates a failure result with the given reason.
     */
    public static EffectResult failure(String reason) {
        return new EffectResult(false, reason, Collections.emptyList());
    }

    public boolean isSuccess() {
        return success;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public List<Piece> getAffectedPieces() {
        return affectedPieces;
    }

    @Override
    public String toString() {
        if (success) {
            return "EffectResult{SUCCESS, affected=" + affectedPieces.size() + "}";
        }
        return "EffectResult{FAILURE: " + failureReason + "}";
    }
}
