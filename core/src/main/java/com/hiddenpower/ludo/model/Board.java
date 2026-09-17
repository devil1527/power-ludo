package com.hiddenpower.ludo.model;

import com.hiddenpower.ludo.config.BoardCornerConfig;
import com.hiddenpower.ludo.config.GameConfig;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Board topology for Hidden Powers Ludo.
 * <p>
 * The board consists of:
 * <ul>
 *   <li>52 shared-path cells numbered 0–51 in clockwise order</li>
 *   <li>4 starting areas (one per color, off-board, holds up to 4 pieces)</li>
 *   <li>4 home lanes of 6 cells each (color-exclusive, cells 0–5)</li>
 *   <li>4 final home positions (one per color, terminal)</li>
 * </ul>
 * <p>
 * Movement uses path-distance relative to each player's entry point,
 * not raw shared-path indices. A piece's conceptual journey is:
 * Entry → 51 shared cells → Home Lane (6 cells) → Final Home.
 */
public class Board {

    /**
     * The distance from the player's entry to the home-lane entry cell (the last shared cell
     * the piece visits before turning into the home lane). A piece enters home lane when
     * distance traveled exceeds this value.
     */
    private static final int HOME_LANE_ENTRY_DISTANCE = 50;

    private final Cell[] sharedPath;
    private final Map<PlayerColor, Cell[]> homeLanes;
    private final Map<PlayerColor, Cell> finalHomes;
    private final Map<PlayerColor, Cell> startingAreas;
    private final Set<Integer> safeCellIndices;

    // Entry cell indices per color on the shared path
    private final Map<PlayerColor, Integer> entryPositions;
    // The shared-path cell index after which a player enters their home lane
    private final Map<PlayerColor, Integer> homeLaneEntries;
    private BoardCornerConfig cornerConfig;

    public Board() {
        this(com.hiddenpower.ludo.config.BoardCornerConfig.createDefault());
    }

    public Board(BoardCornerConfig cornerConfig) {
        this.safeCellIndices = Collections.unmodifiableSet(new HashSet<>(GameConfig.SAFE_CELL_INDICES));
        this.entryPositions = new EnumMap<>(PlayerColor.class);
        this.homeLaneEntries = new EnumMap<>(PlayerColor.class);

        this.cornerConfig = cornerConfig != null ? cornerConfig : com.hiddenpower.ludo.config.BoardCornerConfig.createDefault();
        for (PlayerColor color : PlayerColor.values()) {
            entryPositions.put(color, this.cornerConfig.getEntryPosition(color));
            homeLaneEntries.put(color, this.cornerConfig.getHomeLaneEntry(color));
        }

        // Build shared path (52 cells)
        this.sharedPath = new Cell[GameConfig.SHARED_PATH_SIZE];
        for (int i = 0; i < GameConfig.SHARED_PATH_SIZE; i++) {
            boolean safe = safeCellIndices.contains(i);
            sharedPath[i] = new Cell(i, CellType.SHARED_PATH, safe);
        }

        // Build home lanes (6 cells per color)
        this.homeLanes = new EnumMap<>(PlayerColor.class);
        for (PlayerColor color : PlayerColor.values()) {
            Cell[] lane = new Cell[GameConfig.HOME_LANE_SIZE];
            for (int i = 0; i < GameConfig.HOME_LANE_SIZE; i++) {
                lane[i] = new Cell(i, CellType.HOME_LANE, true);
            }
            homeLanes.put(color, lane);
        }

        // Build final homes (one per color)
        this.finalHomes = new EnumMap<>(PlayerColor.class);
        for (PlayerColor color : PlayerColor.values()) {
            finalHomes.put(color, new Cell(0, CellType.FINAL_HOME, true));
        }

        // Build starting areas (one per color)
        this.startingAreas = new EnumMap<>(PlayerColor.class);
        for (PlayerColor color : PlayerColor.values()) {
            startingAreas.put(color, new Cell(0, CellType.STARTING_AREA, true));
        }
    }

    // ========== Accessors ==========

    public Cell[] getSharedPath() {
        return sharedPath;
    }

    public Cell getSharedCell(int index) {
        return sharedPath[index];
    }

    public Cell[] getHomeLane(PlayerColor color) {
        return homeLanes.get(color);
    }

    public Cell getHomeLaneCell(PlayerColor color, int index) {
        return homeLanes.get(color)[index];
    }

    public Cell getFinalHome(PlayerColor color) {
        return finalHomes.get(color);
    }

    public Cell getStartingArea(PlayerColor color) {
        return startingAreas.get(color);
    }

    public Set<Integer> getSafeCellIndices() {
        return safeCellIndices;
    }

    public int getEntryPosition(PlayerColor color) {
        return entryPositions.get(color);
    }

    public int getHomeLaneEntry(PlayerColor color) {
        return homeLaneEntries.get(color);
    }

    // ========== Path-Distance API ==========

    /**
     * Returns how many cells this piece has traveled from its player's entry point.
     * <p>
     * The distance is calculated as (sharedCellIndex - entryCell + 52) % 52.
     * A piece at its entry cell has distance 0; the maximum shared-path distance is 51.
     *
     * @param color           the player color
     * @param sharedCellIndex the current cell index on the shared path (0–51)
     * @return the path-distance from the player's entry point (0–51)
     */
    public int getDistanceFromPlayerEntry(PlayerColor color, int sharedCellIndex) {
        int entry = entryPositions.get(color);
        return (sharedCellIndex - entry + GameConfig.SHARED_PATH_SIZE) % GameConfig.SHARED_PATH_SIZE;
    }

    /**
     * Returns the shared-path cell index at a given distance from the player's entry.
     *
     * @param color    the player color
     * @param distance the distance from the player's entry point (0–51)
     * @return the shared-path cell index (0–51)
     */
    public int getSharedCellAtDistance(PlayerColor color, int distance) {
        int entry = entryPositions.get(color);
        return (entry + distance) % GameConfig.SHARED_PATH_SIZE;
    }

    /**
     * Returns true if moving 'dice' cells forward from 'currentCell' crosses this
     * player's home-lane entry point.
     * <p>
     * A piece enters the home lane when its total distance from entry exceeds 50
     * (the home-lane entry distance). The home-lane entry cell is at distance 50;
     * any movement beyond that enters the home lane.
     *
     * @param color       the player color
     * @param currentCell the piece's current shared-path cell index (0–51)
     * @param dice        the dice result (1–6)
     * @return true if the piece would enter the home lane
     */
    public boolean entersHomeLane(PlayerColor color, int currentCell, int dice) {
        int currentDistance = getDistanceFromPlayerEntry(color, currentCell);
        int newDistance = currentDistance + dice;
        // A piece enters home lane when distance traveled > 50 (past the home lane entry cell)
        return newDistance > HOME_LANE_ENTRY_DISTANCE;
    }

    /**
     * Returns how many cells remain on the shared path before the home-lane entry
     * for this player's piece.
     * <p>
     * The home-lane entry is at distance 50 from the player's entry. So remaining
     * cells until entering the home lane = 50 - currentDistance. If the piece is
     * already at or past that point (which shouldn't happen on the shared path), returns 0.
     *
     * @param color       the player color
     * @param currentCell the piece's current shared-path cell index (0–51)
     * @return the number of cells remaining before home-lane entry (0–50)
     */
    public int cellsUntilHomeLaneEntry(PlayerColor color, int currentCell) {
        int currentDistance = getDistanceFromPlayerEntry(color, currentCell);
        int remaining = HOME_LANE_ENTRY_DISTANCE - currentDistance;
        return Math.max(0, remaining);
    }

    public BoardCornerConfig getCornerConfig() {
        return cornerConfig;
    }

    public void setCornerConfig(BoardCornerConfig config) {
        if (config == null) return;
        this.cornerConfig = config;
        for (PlayerColor color : PlayerColor.values()) {
            entryPositions.put(color, this.cornerConfig.getEntryPosition(color));
            homeLaneEntries.put(color, this.cornerConfig.getHomeLaneEntry(color));
        }
    }
}
