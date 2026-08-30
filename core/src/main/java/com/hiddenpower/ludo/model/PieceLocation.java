package com.hiddenpower.ludo.model;

import java.util.Objects;

/**
 * Value class representing where a piece is on the board.
 * <p>
 * cellIndex semantics:
 * <ul>
 *   <li>SHARED_PATH: 0–51 (position on the shared ring)</li>
 *   <li>HOME_LANE: 0–5 (position within the player's home lane)</li>
 *   <li>STARTING_AREA: -1 (not on the board)</li>
 *   <li>FINAL_HOME: -1 (reached the end)</li>
 * </ul>
 */
public final class PieceLocation {

    private final LocationType type;
    private final int cellIndex;

    public PieceLocation(LocationType type, int cellIndex) {
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.cellIndex = cellIndex;
    }

    public LocationType getType() {
        return type;
    }

    public int getCellIndex() {
        return cellIndex;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PieceLocation that)) return false;
        return cellIndex == that.cellIndex && type == that.type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, cellIndex);
    }

    @Override
    public String toString() {
        return type + "[" + cellIndex + "]";
    }
}
