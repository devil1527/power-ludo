package com.hiddenpower.ludo.config;

import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Manages board corner assignments and decouples player color preferences
 * from physical board positions.
 *
 * Board corners:
 * 0: Bottom-Left (Entry cell 0, Home entry cell 50)
 * 1: Top-Left    (Entry cell 13, Home entry cell 11)
 * 2: Top-Right   (Entry cell 26, Home entry cell 24)
 * 3: Bottom-Right (Entry cell 39, Home entry cell 37)
 *
 * Note: Corner 0 is directly opposite Corner 2. Corner 1 is directly opposite Corner 3.
 */
public class BoardCornerConfig {

    public static final int CORNER_BOTTOM_LEFT = 0;
    public static final int CORNER_TOP_LEFT = 1;
    public static final int CORNER_TOP_RIGHT = 2;
    public static final int CORNER_BOTTOM_RIGHT = 3;

    private final Map<PlayerColor, Integer> colorToCorner = new EnumMap<>(PlayerColor.class);
    private final PlayerColor[] cornerToColor = new PlayerColor[4];

    public static int getEntryCellForCorner(int corner) {
        switch (corner) {
            case 0: return GameConfig.RED_ENTRY;           // 0
            case 1: return GameConfig.BLUE_ENTRY;          // 13
            case 2: return GameConfig.GREEN_ENTRY;         // 26
            case 3: return GameConfig.YELLOW_ENTRY;        // 39
            default: return 0;
        }
    }

    public static int getHomeLaneEntryForCorner(int corner) {
        switch (corner) {
            case 0: return GameConfig.RED_HOME_LANE_ENTRY;       // 50
            case 1: return GameConfig.BLUE_HOME_LANE_ENTRY;      // 11
            case 2: return GameConfig.GREEN_HOME_LANE_ENTRY;     // 24
            case 3: return GameConfig.YELLOW_HOME_LANE_ENTRY;    // 37
            default: return 50;
        }
    }

    public static BoardCornerConfig createDefault() {
        BoardCornerConfig config = new BoardCornerConfig();
        config.assign(PlayerColor.RED, 0);
        config.assign(PlayerColor.BLUE, 1);
        config.assign(PlayerColor.GREEN, 2);
        config.assign(PlayerColor.YELLOW, 3);
        return config;
    }

    public static BoardCornerConfig createForPlayers(List<Player> players) {
        BoardCornerConfig config = new BoardCornerConfig();
        if (players == null || players.isEmpty()) {
            return createDefault();
        }

        // The primary player ("You" / local human player) is ALWAYS physically at the Bottom (Corner 0).
        // Find the primary player index: first non-AI human player, or index 0 if all are bots or all human.
        int primaryIndex = 0;
        for (int i = 0; i < players.size(); i++) {
            if (!players.get(i).isAi()) {
                primaryIndex = i;
                break;
            }
        }

        Player primary = players.get(primaryIndex);
        config.assign(primary.getColor(), CORNER_BOTTOM_LEFT);

        java.util.List<Player> others = new java.util.ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            if (i != primaryIndex) {
                others.add(players.get(i));
            }
        }

        if (players.size() == 2) {
            // In 2-player mode: ALWAYS place Player 0 and Player 1 in physically opposite positions: Top <-> Bottom.
            // Player color and physical board position are completely separate concepts.
            // Player 0 is physically at the Bottom (Corner 0); Player 1 is physically at the Top (Corner 2).
            config.assign(others.get(0).getColor(), CORNER_TOP_RIGHT);
        } else if (players.size() == 3) {
            config.assign(others.get(0).getColor(), CORNER_TOP_LEFT);
            config.assign(others.get(1).getColor(), CORNER_TOP_RIGHT);
        } else {
            config.assign(others.get(0).getColor(), CORNER_TOP_LEFT);
            config.assign(others.get(1).getColor(), CORNER_TOP_RIGHT);
            config.assign(others.get(2).getColor(), CORNER_BOTTOM_RIGHT);
        }
        return config;
    }

    public void assign(PlayerColor color, int corner) {
        if (corner < 0 || corner >= 4) return;
        colorToCorner.put(color, corner);
        cornerToColor[corner] = color;
    }

    public int getCornerForColor(PlayerColor color) {
        Integer c = colorToCorner.get(color);
        return c != null ? c : color.ordinal();
    }

    public PlayerColor getColorForCorner(int corner) {
        if (corner < 0 || corner >= 4) return null;
        return cornerToColor[corner];
    }

    public boolean isCornerActive(int corner) {
        return getColorForCorner(corner) != null;
    }

    public int getEntryPosition(PlayerColor color) {
        return getEntryCellForCorner(getCornerForColor(color));
    }

    public int getHomeLaneEntry(PlayerColor color) {
        return getHomeLaneEntryForCorner(getCornerForColor(color));
    }
}
