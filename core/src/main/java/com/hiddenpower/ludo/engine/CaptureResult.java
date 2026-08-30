package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.model.Piece;

import java.util.Collections;
import java.util.List;

/**
 * Result of a capture check. Contains whether a capture occurred,
 * the list of captured opponent pieces, and the capturing piece.
 */
public class CaptureResult {

    private final boolean captureOccurred;
    private final List<Piece> capturedPieces;
    private final Piece captor;

    /**
     * Creates a CaptureResult indicating no capture occurred.
     */
    public static CaptureResult noCapture() {
        return new CaptureResult(false, Collections.emptyList(), null);
    }

    /**
     * Creates a CaptureResult indicating a capture occurred.
     *
     * @param capturedPieces the opponent pieces that were captured
     * @param captor         the piece that performed the capture
     */
    public static CaptureResult capture(List<Piece> capturedPieces, Piece captor) {
        return new CaptureResult(true, capturedPieces, captor);
    }

    private CaptureResult(boolean captureOccurred, List<Piece> capturedPieces, Piece captor) {
        this.captureOccurred = captureOccurred;
        this.capturedPieces = capturedPieces != null
                ? Collections.unmodifiableList(capturedPieces)
                : Collections.emptyList();
        this.captor = captor;
    }

    public boolean isCaptureOccurred() {
        return captureOccurred;
    }

    public List<Piece> getCapturedPieces() {
        return capturedPieces;
    }

    public Piece getCaptor() {
        return captor;
    }

    @Override
    public String toString() {
        if (!captureOccurred) {
            return "CaptureResult[noCapture]";
        }
        return "CaptureResult[captor=" + captor + ", captured=" + capturedPieces.size() + " pieces]";
    }
}
