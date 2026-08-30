package com.hiddenpower.ludo.config;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

/**
 * Board constants and configuration values for Hidden Powers Ludo.
 */
public final class GameConfig {

    private GameConfig() {
        // Utility class — no instantiation
    }

    /** Number of cells on the shared board path. */
    public static final int SHARED_PATH_SIZE = 52;

    /** Number of cells in each player's home lane. */
    public static final int HOME_LANE_SIZE = 6;

    /** Number of pieces each player controls. */
    public static final int PIECES_PER_PLAYER = 4;

    /** Indices of safe cells on the shared path (captures cannot occur here). */
    public static final Set<Integer> SAFE_CELL_INDICES = Set.of(0, 8, 13, 21, 26, 34, 39, 47);

    /** Entry cell index on the shared path for each player color. */
    public static final int RED_ENTRY = 0;
    public static final int BLUE_ENTRY = 13;
    public static final int GREEN_ENTRY = 26;
    public static final int YELLOW_ENTRY = 39;

    /**
     * The shared-path cell index after which a player's piece enters
     * that player's home lane.
     */
    public static final int RED_HOME_LANE_ENTRY = 50;
    public static final int BLUE_HOME_LANE_ENTRY = 11;
    public static final int GREEN_HOME_LANE_ENTRY = 24;
    public static final int YELLOW_HOME_LANE_ENTRY = 37;
}
