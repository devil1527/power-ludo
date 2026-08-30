package com.hiddenpower.ludo.model;

/**
 * A single token belonging to a player. Each player owns exactly four pieces (ids 0-3).
 */
public class Piece {

    private final PlayerColor owner;
    private final int id; // 0-3 within player
    private PieceLocation location;
    private boolean isShielded;
    private int shieldTurnsRemaining;
    private boolean isGhosted;
    private int ghostTurnsRemaining;

    /**
     * Creates a new piece in the starting area.
     *
     * @param owner the color of the player who owns this piece
     * @param id    the piece index within the player (0-3)
     */
    public Piece(PlayerColor owner, int id) {
        if (owner == null) {
            throw new IllegalArgumentException("owner must not be null");
        }
        if (id < 0 || id > 3) {
            throw new IllegalArgumentException("id must be between 0 and 3, got: " + id);
        }
        this.owner = owner;
        this.id = id;
        this.location = new PieceLocation(LocationType.STARTING_AREA, -1);
        this.isShielded = false;
        this.shieldTurnsRemaining = 0;
        this.isGhosted = false;
        this.ghostTurnsRemaining = 0;
    }

    public PlayerColor getOwner() {
        return owner;
    }

    public int getId() {
        return id;
    }

    public PieceLocation getLocation() {
        return location;
    }

    public void setLocation(PieceLocation location) {
        this.location = location;
    }

    public boolean isShielded() {
        return isShielded;
    }

    public void setShielded(boolean shielded) {
        isShielded = shielded;
    }

    public int getShieldTurnsRemaining() {
        return shieldTurnsRemaining;
    }

    public void setShieldTurnsRemaining(int shieldTurnsRemaining) {
        this.shieldTurnsRemaining = shieldTurnsRemaining;
    }

    public boolean isGhosted() {
        return isGhosted;
    }

    public void setGhosted(boolean ghosted) {
        isGhosted = ghosted;
    }

    public int getGhostTurnsRemaining() {
        return ghostTurnsRemaining;
    }

    public void setGhostTurnsRemaining(int ghostTurnsRemaining) {
        this.ghostTurnsRemaining = ghostTurnsRemaining;
    }

    @Override
    public String toString() {
        return owner + "-Piece[" + id + "] @ " + location;
    }
}
