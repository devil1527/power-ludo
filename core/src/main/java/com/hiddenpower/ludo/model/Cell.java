package com.hiddenpower.ludo.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A single cell on the board with position, type, safety status, and occupants.
 */
public class Cell {

    private final int index;
    private final CellType type;
    private final boolean isSafe;
    private final List<Piece> occupants;

    public Cell(int index, CellType type, boolean isSafe) {
        this.index = index;
        this.type = type;
        this.isSafe = isSafe;
        this.occupants = new ArrayList<>();
    }

    public int getIndex() {
        return index;
    }

    public CellType getType() {
        return type;
    }

    public boolean isSafe() {
        return isSafe;
    }

    /**
     * Returns an unmodifiable view of the occupants list.
     * Use {@link #addOccupant(Piece)} and {@link #removeOccupant(Piece)} to mutate.
     */
    public List<Piece> getOccupants() {
        return Collections.unmodifiableList(occupants);
    }

    public void addOccupant(Piece piece) {
        occupants.add(piece);
    }

    public boolean removeOccupant(Piece piece) {
        return occupants.remove(piece);
    }

    public boolean isOccupied() {
        return !occupants.isEmpty();
    }

    @Override
    public String toString() {
        return type + "[" + index + "]" + (isSafe ? " (safe)" : "");
    }
}
