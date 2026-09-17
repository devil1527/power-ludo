package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.config.GameConfig;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;

import java.util.List;

/**
 * Intelligent bot controller for automated AI players in Power Ludo.
 * Evaluates tactical decisions based on captures, safety, exiting yard, and advancing toward home.
 */
public class LudoBotController {

    private final IMoveValidator moveValidator;

    public LudoBotController(IMoveValidator moveValidator) {
        this.moveValidator = moveValidator;
    }

    /**
     * Chooses the tactically optimal piece from the list of movable pieces.
     */
    public Piece choosePiece(GameState state, Player bot, List<Piece> movablePieces, int diceValue) {
        if (movablePieces == null || movablePieces.isEmpty()) {
            return null;
        }
        if (movablePieces.size() == 1) {
            return movablePieces.get(0);
        }

        Piece bestPiece = movablePieces.get(0);
        int highestScore = Integer.MIN_VALUE;

        for (Piece piece : movablePieces) {
            int score = evaluateMove(state, bot, piece, diceValue);
            if (score > highestScore) {
                highestScore = score;
                bestPiece = piece;
            }
        }

        return bestPiece;
    }

    private int evaluateMove(GameState state, Player bot, Piece piece, int diceValue) {
        int score = 0;
        LocationType locType = piece.getLocation().getType();

        // 1. Bringing piece out of yard on rolling a 6
        if (locType == LocationType.STARTING_AREA && diceValue == 6) {
            score += 500;
            // Check if entry cell can capture an enemy
            int entryCell = state.getBoard() != null ? state.getBoard().getEntryPosition(bot.getColor()) : getStartingEntryCell(bot.getColor());
            if (hasOpponentOnSharedCell(state, bot.getColor(), entryCell)) {
                score += 800; // Capture right out of the yard!
            }
            return score;
        }

        // 2. Simulate target location on shared path or home lane
        if (locType == LocationType.SHARED_PATH) {
            int currentCell = piece.getLocation().getCellIndex();
            int homeEntry = state.getBoard() != null ? state.getBoard().getHomeLaneEntry(bot.getColor()) : getHomeLaneEntry(bot.getColor());
            int distToHomeEntry = distanceOnSharedPath(currentCell, homeEntry);

            if (diceValue > distToHomeEntry) {
                // Moving into home lane
                int targetLaneIndex = diceValue - distToHomeEntry - 1;
                if (targetLaneIndex == GameConfig.HOME_LANE_SIZE - 1) {
                    score += 400; // Entering final home!
                } else {
                    score += 250; // Entering safe home lane
                }
            } else {
                int targetCell = (currentCell + diceValue) % GameConfig.SHARED_PATH_SIZE;

                // Capturing an opponent
                if (isCaptureOpportunity(state, bot.getColor(), targetCell)) {
                    score += 1000;
                }

                // Landing on safe zone
                if (GameConfig.SAFE_CELL_INDICES.contains(targetCell)) {
                    score += 200;
                }

                // Evading danger (opponent behind us)
                if (isUnderThreat(state, bot.getColor(), currentCell) && !GameConfig.SAFE_CELL_INDICES.contains(currentCell)) {
                    score += 150;
                }

                // Progress along the board (favor moving pieces closer to home)
                int totalDist = 52 - distToHomeEntry;
                score += totalDist * 2;
            }
        } else if (locType == LocationType.HOME_LANE) {
            int laneIndex = piece.getLocation().getCellIndex();
            int targetIndex = laneIndex + diceValue;
            if (targetIndex == GameConfig.HOME_LANE_SIZE - 1) {
                score += 600; // Reach final home!
            } else {
                score += 100 + targetIndex * 20; // Advance inside home lane
            }
        }

        return score;
    }

    private boolean isCaptureOpportunity(GameState state, PlayerColor myColor, int cellIndex) {
        if (GameConfig.SAFE_CELL_INDICES.contains(cellIndex)) {
            return false;
        }
        return hasOpponentOnSharedCell(state, myColor, cellIndex);
    }

    private boolean hasOpponentOnSharedCell(GameState state, PlayerColor myColor, int cellIndex) {
        for (Player opp : state.getPlayers()) {
            if (opp.getColor() == myColor || opp.isEliminated()) continue;
            for (Piece p : opp.getPieces()) {
                if (p.getLocation().getType() == LocationType.SHARED_PATH &&
                    p.getLocation().getCellIndex() == cellIndex) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isUnderThreat(GameState state, PlayerColor myColor, int cellIndex) {
        for (Player opp : state.getPlayers()) {
            if (opp.getColor() == myColor || opp.isEliminated()) continue;
            for (Piece p : opp.getPieces()) {
                if (p.getLocation().getType() == LocationType.SHARED_PATH) {
                    int oppCell = p.getLocation().getCellIndex();
                    int dist = (cellIndex - oppCell + GameConfig.SHARED_PATH_SIZE) % GameConfig.SHARED_PATH_SIZE;
                    if (dist >= 1 && dist <= 6) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private int distanceOnSharedPath(int from, int to) {
        return (to - from + GameConfig.SHARED_PATH_SIZE) % GameConfig.SHARED_PATH_SIZE;
    }

    private int getStartingEntryCell(PlayerColor color) {
        switch (color) {
            case RED: return GameConfig.RED_ENTRY;
            case BLUE: return GameConfig.BLUE_ENTRY;
            case GREEN: return GameConfig.GREEN_ENTRY;
            case YELLOW: return GameConfig.YELLOW_ENTRY;
            default: return 0;
        }
    }

    private int getHomeLaneEntry(PlayerColor color) {
        switch (color) {
            case RED: return GameConfig.RED_HOME_LANE_ENTRY;
            case BLUE: return GameConfig.BLUE_HOME_LANE_ENTRY;
            case GREEN: return GameConfig.GREEN_HOME_LANE_ENTRY;
            case YELLOW: return GameConfig.YELLOW_HOME_LANE_ENTRY;
            default: return 50;
        }
    }
}
