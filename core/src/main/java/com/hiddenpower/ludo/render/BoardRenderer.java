package com.hiddenpower.ludo.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.hiddenpower.ludo.config.BoardCornerConfig;
import com.hiddenpower.ludo.config.GameConfig;
import com.hiddenpower.ludo.model.PlayerColor;

/**
 * Renders a visually rich Ludo board with warm wood tones, rounded cells,
 * gradient home lanes, decorative center diamond, and depth/shadow effects.
 * <p>
 * All positions are calculated relative to a responsive boardRect so the
 * layout adapts to different screen sizes.
 */
public class BoardRenderer {

    // Responsive layout
    private float boardX;
    private float boardY;
    private float boardSize;
    private float cellSize;

    private static final int GRID_CELLS = 15;

    // Corner configuration (decouples player colors from physical board corners)
    private BoardCornerConfig cornerConfig = BoardCornerConfig.createDefault();

    // Raw physical corner caches
    private final Vector2[][] rawCornerHomeLanes = new Vector2[4][6];
    private final Vector2[][] rawCornerStartingAreas = new Vector2[4][4];

    // Pre-calculated screen positions for the 52 shared path cells
    private final Vector2[] sharedPathPositions = new Vector2[52];
    // Home lane positions: 4 colors x 6 cells
    private final Vector2[][] homeLanePositions = new Vector2[4][6];
    // Starting area positions: 4 colors, each has 4 piece slots
    private final Vector2[][] startingAreaPositions = new Vector2[4][4];
    // Center of the board
    private Vector2 boardCenter;

    // Colors — dark indigo/slate premium theme
    private static final Color BOARD_DARK  = new Color(0.08f, 0.06f, 0.18f, 1f);
    private static final Color BOARD_MED   = new Color(0.11f, 0.09f, 0.22f, 1f);
    private static final Color BOARD_LIGHT = new Color(0.15f, 0.12f, 0.28f, 1f);
    private static final Color CREAM       = new Color(0.14f, 0.12f, 0.26f, 1f);
    private static final Color GOLD_ACCENT = new Color(1.00f, 0.84f, 0.22f, 1f);
    private static final Color SHADOW_COLOR= new Color(0f, 0f, 0f, 0.28f);
    private static final Color CELL_BORDER = new Color(0.30f, 0.28f, 0.45f, 0.50f);
    private static final Color CELL_NORMAL = new Color(0.18f, 0.16f, 0.32f, 1f);
    private static final Color CELL_SAFE   = new Color(0.22f, 0.20f, 0.42f, 1f);

    public BoardRenderer() {
        // Default 800x800 layout
        recalculateLayout(800, 800);
    }

    /**
     * Recalculates all positions based on screen dimensions.
     */
    public void recalculateLayout(int screenWidth, int screenHeight) {
        boardSize = Math.min(screenWidth, screenHeight) * 0.78f;
        cellSize = boardSize / GRID_CELLS;
        boardX = (screenWidth - boardSize) / 2f;
        boardY = (screenHeight - boardSize) / 2f;

        boardCenter = new Vector2(boardX + boardSize / 2f, boardY + boardSize / 2f);
        calculateSharedPathPositions();
        calculateHomeLanePositions();
        calculateStartingAreaPositions();
    }

    public void recalculateLayout(int screenWidth, int screenHeight, BoardCornerConfig config) {
        this.cornerConfig = config != null ? config : BoardCornerConfig.createDefault();
        recalculateLayout(screenWidth, screenHeight);
    }

    public void setCornerConfig(BoardCornerConfig config) {
        this.cornerConfig = config != null ? config : BoardCornerConfig.createDefault();
        calculateHomeLanePositions();
        calculateStartingAreaPositions();
    }

    public BoardCornerConfig getCornerConfig() {
        return cornerConfig;
    }

    // ========== Public API (preserved) ==========

    /**
     * Returns the screen position of a shared path cell.
     */
    public Vector2 getSharedPathPosition(int cellIndex) {
        return sharedPathPositions[cellIndex];
    }

    /**
     * Returns the screen position of a home lane cell.
     */
    public Vector2 getHomeLanePosition(PlayerColor color, int cellIndex) {
        return homeLanePositions[color.ordinal()][cellIndex];
    }

    /**
     * Returns the screen position for a piece in the starting area.
     */
    public Vector2 getStartingAreaPosition(PlayerColor color, int pieceIndex) {
        return startingAreaPositions[color.ordinal()][pieceIndex];
    }

    /**
     * Returns the cell size for hit-testing.
     */
    public int getCellSize() {
        return (int) cellSize;
    }

    /**
     * Returns the center coordinate of the Final Home triangular destination for the given color.
     */
    public Vector2 getFinalHomeCenter(PlayerColor color) {
        if (boardCenter == null) return new Vector2(boardX + boardSize / 2f, boardY + boardSize / 2f);
        float cx = boardCenter.x;
        float cy = boardCenter.y;
        float halfSize = 1.5f * cellSize;
        int corner = cornerConfig != null ? cornerConfig.getCornerForColor(color) : color.ordinal();
        switch (corner) {
            case 0: return new Vector2(cx, cy - halfSize * 0.50f); // Bottom triangle
            case 1: return new Vector2(cx - halfSize * 0.50f, cy); // Left triangle
            case 2: return new Vector2(cx, cy + halfSize * 0.50f); // Top triangle
            case 3: return new Vector2(cx + halfSize * 0.50f, cy); // Right triangle
            default: return new Vector2(cx, cy);
        }
    }

    /**
     * Returns the board rectangle [x, y, width, height] for layout calculations.
     */
    public float[] getBoardRect() {
        return new float[]{boardX, boardY, boardSize, boardSize};
    }

    /**
     * Renders the complete board with rich visuals.
     */
    public void render(ShapeRenderer shapeRenderer) {
        // Wood grain background
        drawWoodBackground(shapeRenderer);

        // Board base with shadow
        drawBoardBase(shapeRenderer);

        // Starting areas (colored corners)
        drawStartingAreas(shapeRenderer);

        // Shared path cells
        drawSharedPath(shapeRenderer);

        // Home lanes with gradient
        drawHomeLanes(shapeRenderer);

        // Decorative center diamond/star
        drawCenter(shapeRenderer);

        // Safe cell star markers
        drawSafeCellMarkers(shapeRenderer);

        // Cell borders with depth
        drawCellBorders(shapeRenderer);
    }

    // ========== Drawing Methods ==========

    private void drawWoodBackground(ShapeRenderer shapeRenderer) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        // Base dark indigo background
        shapeRenderer.setColor(BOARD_MED);
        shapeRenderer.rect(0, 0, boardX * 2 + boardSize, boardY * 2 + boardSize);
        // Subtle shimmer stripes
        for (int i = 0; i < 30; i++) {
            float stripeY = i * 28f;
            shapeRenderer.setColor(new Color(0.18f, 0.15f, 0.35f, 0.20f));
            shapeRenderer.rect(0, stripeY, boardX * 2 + boardSize, 14f);
        }
        shapeRenderer.end();
    }

    private void drawBoardBase(ShapeRenderer shapeRenderer) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Shadow behind board
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.45f));
        drawRoundedRect(shapeRenderer, boardX + 5, boardY - 5, boardSize, boardSize, 10);

        // Board base (dark slate)
        shapeRenderer.setColor(CREAM);
        drawRoundedRect(shapeRenderer, boardX, boardY, boardSize, boardSize, 10);

        // Gold border accent
        shapeRenderer.end();
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(GOLD_ACCENT);
        shapeRenderer.rect(boardX + 2, boardY + 2, boardSize - 4, boardSize - 4);
        shapeRenderer.rect(boardX + 5, boardY + 5, boardSize - 10, boardSize - 10);
        shapeRenderer.end();
    }

    private void drawStartingAreas(ShapeRenderer shapeRenderer) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Each quadrant: colored area with inner pattern
        float quadSize = 6 * cellSize;

        // Corner 0: bottom-left
        drawQuadrant(shapeRenderer, boardX, boardY, quadSize, cornerConfig.getColorForCorner(0));
        // Corner 3: bottom-right
        drawQuadrant(shapeRenderer, boardX + 9 * cellSize, boardY, quadSize, cornerConfig.getColorForCorner(3));
        // Corner 2: top-right
        drawQuadrant(shapeRenderer, boardX + 9 * cellSize, boardY + 9 * cellSize, quadSize, cornerConfig.getColorForCorner(2));
        // Corner 1: top-left
        drawQuadrant(shapeRenderer, boardX, boardY + 9 * cellSize, quadSize, cornerConfig.getColorForCorner(1));

        shapeRenderer.end();

        // Draw piece home slots (white circles with shadow) only for active corners
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (int c = 0; c < 4; c++) {
            if (!cornerConfig.isCornerActive(c)) continue;
            for (int p = 0; p < 4; p++) {
                Vector2 pos = rawCornerStartingAreas[c][p];
                float cx = pos.x + cellSize / 2f;
                float cy = pos.y + cellSize / 2f;

                // Shadow
                shapeRenderer.setColor(SHADOW_COLOR);
                shapeRenderer.circle(cx + 2, cy - 2, cellSize * 0.32f);

                // White circle
                shapeRenderer.setColor(Color.WHITE);
                shapeRenderer.circle(cx, cy, cellSize * 0.30f);

                // Inner ring
                shapeRenderer.setColor(new Color(0.9f, 0.88f, 0.82f, 1f));
                shapeRenderer.circle(cx, cy, cellSize * 0.20f);
            }
        }
        shapeRenderer.end();
    }

    private void drawQuadrant(ShapeRenderer shapeRenderer, float x, float y, float size, PlayerColor color) {
        if (color == null) {
            // Inactive corner: subtle dark wood / slate styling
            shapeRenderer.setColor(new Color(0.08f, 0.06f, 0.16f, 0.65f));
            shapeRenderer.rect(x + 2, y + 2, size - 4, size - 4);
            shapeRenderer.setColor(new Color(0.12f, 0.10f, 0.22f, 0.40f));
            float inset = cellSize * 0.6f;
            shapeRenderer.rect(x + inset, y + inset, size - 2 * inset, size - 2 * inset);
            return;
        }

        Color baseColor = getPlayerColorLight(color);
        Color darkColor = getPlayerColor(color);

        // Outer fill
        shapeRenderer.setColor(baseColor);
        shapeRenderer.rect(x + 2, y + 2, size - 4, size - 4);

        // Inner darker border rectangle
        shapeRenderer.setColor(darkColor);
        float inset = cellSize * 0.6f;
        shapeRenderer.rect(x + inset, y + inset, size - 2 * inset, size - 2 * inset);

        // Inner light fill (the actual home area)
        shapeRenderer.setColor(new Color(baseColor.r * 0.95f, baseColor.g * 0.95f, baseColor.b * 0.95f, 1f));
        float inset2 = inset + cellSize * 0.15f;
        shapeRenderer.rect(x + inset2, y + inset2, size - 2 * inset2, size - 2 * inset2);

        // Subtle diagonal pattern inside
        shapeRenderer.setColor(new Color(darkColor.r, darkColor.g, darkColor.b, 0.08f));
        for (int i = 0; i < 6; i++) {
            float offset = i * cellSize * 0.5f;
            shapeRenderer.rect(x + inset2 + offset, y + inset2, cellSize * 0.15f, size - 2 * inset2);
        }
    }

    private void drawSharedPath(ShapeRenderer shapeRenderer) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        for (int i = 0; i < 52; i++) {
            Vector2 pos = sharedPathPositions[i];
            Color cellColor = getCellColor(i);

            // Cell shadow (depth effect)
            shapeRenderer.setColor(SHADOW_COLOR);
            drawRoundedRect(shapeRenderer, pos.x + 2, pos.y - 1, cellSize - 2, cellSize - 2, 3);

            // Cell body (slightly raised look)
            shapeRenderer.setColor(cellColor);
            drawRoundedRect(shapeRenderer, pos.x + 1, pos.y + 1, cellSize - 2, cellSize - 2, 3);

            // Light highlight on top edge
            shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.15f));
            shapeRenderer.rect(pos.x + 3, pos.y + cellSize - 4, cellSize - 6, 2);
        }

        shapeRenderer.end();
    }

    private void drawHomeLanes(ShapeRenderer shapeRenderer) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        for (int c = 0; c < 4; c++) {
            PlayerColor color = cornerConfig.getColorForCorner(c);
            if (color == null) continue; // Inactive corner: no home lane drawn

            Color laneColor = getPlayerColorMedium(color);
            Color laneLight = getPlayerColorLight(color);
            Vector2[] lane = rawCornerHomeLanes[c];

            for (int i = 0; i < 6; i++) {
                // Gradient fade toward center (deeper color as i increases)
                float t = i / 5f;
                Color gradColor = new Color(
                    laneLight.r + (laneColor.r - laneLight.r) * t,
                    laneLight.g + (laneColor.g - laneLight.g) * t,
                    laneLight.b + (laneColor.b - laneLight.b) * t,
                    1f
                );

                // Shadow
                shapeRenderer.setColor(SHADOW_COLOR);
                drawRoundedRect(shapeRenderer, lane[i].x + 2, lane[i].y - 1, cellSize - 2, cellSize - 2, 3);

                // Cell
                shapeRenderer.setColor(gradColor);
                drawRoundedRect(shapeRenderer, lane[i].x + 1, lane[i].y + 1, cellSize - 2, cellSize - 2, 3);

                // Highlight
                shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.2f));
                shapeRenderer.rect(lane[i].x + 3, lane[i].y + cellSize - 4, cellSize - 6, 2);
            }
        }

        shapeRenderer.end();
    }

    private void drawCenter(ShapeRenderer shapeRenderer) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        float cx = boardCenter.x;
        float cy = boardCenter.y;
        float halfSize = 1.5f * cellSize;

        // Shadow under center
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.2f));
        shapeRenderer.triangle(cx - halfSize + 2, cy - halfSize - 2, cx + halfSize + 2, cy - halfSize - 2, cx + 2, cy - 2);

        // Colored triangles pointing to center (Corner 0=Bottom-Left, Corner 3=Bottom-Right, Corner 2=Top-Right, Corner 1=Top-Left)
        PlayerColor c0 = cornerConfig.getColorForCorner(0);
        shapeRenderer.setColor(c0 != null ? getPlayerColor(c0) : new Color(0.10f, 0.08f, 0.20f, 0.6f));
        shapeRenderer.triangle(cx - halfSize, cy - halfSize, cx + halfSize, cy - halfSize, cx, cy);

        PlayerColor c3 = cornerConfig.getColorForCorner(3);
        shapeRenderer.setColor(c3 != null ? getPlayerColor(c3) : new Color(0.10f, 0.08f, 0.20f, 0.6f));
        shapeRenderer.triangle(cx + halfSize, cy - halfSize, cx + halfSize, cy + halfSize, cx, cy);

        PlayerColor c2 = cornerConfig.getColorForCorner(2);
        shapeRenderer.setColor(c2 != null ? getPlayerColor(c2) : new Color(0.10f, 0.08f, 0.20f, 0.6f));
        shapeRenderer.triangle(cx - halfSize, cy + halfSize, cx + halfSize, cy + halfSize, cx, cy);

        PlayerColor c1 = cornerConfig.getColorForCorner(1);
        shapeRenderer.setColor(c1 != null ? getPlayerColor(c1) : new Color(0.10f, 0.08f, 0.20f, 0.6f));
        shapeRenderer.triangle(cx - halfSize, cy - halfSize, cx - halfSize, cy + halfSize, cx, cy);

        // Decorative diamond/star in the very center
        float starSize = cellSize * 0.6f;
        shapeRenderer.setColor(GOLD_ACCENT);
        shapeRenderer.triangle(cx, cy + starSize, cx - starSize * 0.5f, cy, cx + starSize * 0.5f, cy);
        shapeRenderer.triangle(cx, cy - starSize, cx - starSize * 0.5f, cy, cx + starSize * 0.5f, cy);
        shapeRenderer.triangle(cx - starSize, cy, cx, cy - starSize * 0.5f, cx, cy + starSize * 0.5f);
        shapeRenderer.triangle(cx + starSize, cy, cx, cy - starSize * 0.5f, cx, cy + starSize * 0.5f);

        // Small white center dot
        shapeRenderer.setColor(Color.WHITE);
        shapeRenderer.circle(cx, cy, cellSize * 0.15f);

        shapeRenderer.end();

        // Gold outline around center
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(GOLD_ACCENT);
        // Diamond outline
        shapeRenderer.line(cx - halfSize, cy, cx, cy + halfSize);
        shapeRenderer.line(cx, cy + halfSize, cx + halfSize, cy);
        shapeRenderer.line(cx + halfSize, cy, cx, cy - halfSize);
        shapeRenderer.line(cx, cy - halfSize, cx - halfSize, cy);
        shapeRenderer.end();
    }

    private void drawSafeCellMarkers(ShapeRenderer shapeRenderer) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        for (int safeIndex : GameConfig.SAFE_CELL_INDICES) {
            Vector2 pos = sharedPathPositions[safeIndex];
            float cx = pos.x + cellSize / 2f;
            float cy = pos.y + cellSize / 2f;

            // White star on safe cells
            shapeRenderer.setColor(Color.WHITE);
            drawStar(shapeRenderer, cx, cy, cellSize * 0.22f, cellSize * 0.10f);

            // Gold outline star
            shapeRenderer.setColor(new Color(GOLD_ACCENT.r, GOLD_ACCENT.g, GOLD_ACCENT.b, 0.8f));
            drawStar(shapeRenderer, cx, cy, cellSize * 0.18f, cellSize * 0.08f);
        }

        shapeRenderer.end();
    }

    private void drawStar(ShapeRenderer shapeRenderer, float cx, float cy, float outerR, float innerR) {
        // 5-pointed star approximation with triangles
        int points = 5;
        for (int i = 0; i < points; i++) {
            float angle = (float) (i * 2 * Math.PI / points - Math.PI / 2);
            float nextAngle = (float) ((i + 1) * 2 * Math.PI / points - Math.PI / 2);
            float midAngle = (angle + nextAngle) / 2f;

            float x1 = cx + outerR * (float) Math.cos(angle);
            float y1 = cy + outerR * (float) Math.sin(angle);
            float x2 = cx + innerR * (float) Math.cos(midAngle);
            float y2 = cy + innerR * (float) Math.sin(midAngle);
            float x3 = cx + outerR * (float) Math.cos(nextAngle);
            float y3 = cy + outerR * (float) Math.sin(nextAngle);

            shapeRenderer.triangle(x1, y1, x2, y2, cx, cy);
            shapeRenderer.triangle(x2, y2, x3, y3, cx, cy);
        }
    }

    private void drawCellBorders(ShapeRenderer shapeRenderer) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(CELL_BORDER);

        for (int i = 0; i < 52; i++) {
            Vector2 pos = sharedPathPositions[i];
            shapeRenderer.rect(pos.x + 1, pos.y + 1, cellSize - 2, cellSize - 2);
        }

        for (int c = 0; c < 4; c++) {
            if (!cornerConfig.isCornerActive(c)) continue;
            for (int i = 0; i < 6; i++) {
                Vector2 pos = rawCornerHomeLanes[c][i];
                shapeRenderer.rect(pos.x + 1, pos.y + 1, cellSize - 2, cellSize - 2);
            }
        }

        shapeRenderer.end();
    }

    // ========== Helper Drawing ==========

    /**
     * Draws an approximated rounded rectangle using a rect + 4 corner circles.
     */
    private void drawRoundedRect(ShapeRenderer sr, float x, float y, float w, float h, float radius) {
        // Main body
        sr.rect(x + radius, y, w - 2 * radius, h);
        sr.rect(x, y + radius, w, h - 2 * radius);
        // Corners
        sr.circle(x + radius, y + radius, radius);
        sr.circle(x + w - radius, y + radius, radius);
        sr.circle(x + radius, y + h - radius, radius);
        sr.circle(x + w - radius, y + h - radius, radius);
    }

    // ========== Position Calculations ==========

    private void calculateSharedPathPositions() {
        // Standard Ludo 15x15 grid layout.
        // Entry cells are placed 1 cell inward from the board edge so they are
        // clearly visible and distinguishable from the board border.  Each arm
        // column/row has 5 path cells; corner transitions use 3 cells.
        // Total: 4 quadrants × 13 cells = 52 cells.

        // --- Quadrant 1: Red entry (cell 0) going UP then LEFT to Blue entry ---
        // Bottom arm left column going UP: col=6, rows 1-5
        setPos(0,  6, 1);   // Red entry
        setPos(1,  6, 2);
        setPos(2,  6, 3);
        setPos(3,  6, 4);
        setPos(4,  6, 5);
        // Turn into cross going LEFT: row=6
        setPos(5,  5, 6);
        setPos(6,  4, 6);
        setPos(7,  3, 6);
        setPos(8,  2, 6);
        setPos(9,  1, 6);
        // Left edge transition (3 cells): col=0
        setPos(10, 0, 6);
        setPos(11, 0, 7);
        setPos(12, 0, 8);

        // --- Quadrant 2: Blue entry (cell 13) going RIGHT then UP to Green entry ---
        // Cross going RIGHT: row=8, cols 1-5
        setPos(13, 1, 8);   // Blue entry
        setPos(14, 2, 8);
        setPos(15, 3, 8);
        setPos(16, 4, 8);
        setPos(17, 5, 8);
        // Turn into top arm going UP: col=6
        setPos(18, 6, 9);
        setPos(19, 6, 10);
        setPos(20, 6, 11);
        setPos(21, 6, 12);
        setPos(22, 6, 13);
        // Top edge transition (3 cells): row=14
        setPos(23, 6, 14);
        setPos(24, 7, 14);
        setPos(25, 8, 14);

        // --- Quadrant 3: Green entry (cell 26) going DOWN then RIGHT to Yellow entry ---
        // Top arm right column going DOWN: col=8, rows 13-9
        setPos(26, 8, 13);  // Green entry
        setPos(27, 8, 12);
        setPos(28, 8, 11);
        setPos(29, 8, 10);
        setPos(30, 8, 9);
        // Turn into cross going RIGHT: row=8
        setPos(31, 9, 8);
        setPos(32, 10, 8);
        setPos(33, 11, 8);
        setPos(34, 12, 8);
        setPos(35, 13, 8);
        // Right edge transition (3 cells): col=14
        setPos(36, 14, 8);
        setPos(37, 14, 7);
        setPos(38, 14, 6);

        // --- Quadrant 4: Yellow entry (cell 39) going LEFT then DOWN to Red entry ---
        // Cross going LEFT: row=6, cols 13-9
        setPos(39, 13, 6);  // Yellow entry
        setPos(40, 12, 6);
        setPos(41, 11, 6);
        setPos(42, 10, 6);
        setPos(43, 9, 6);
        // Turn into bottom arm going DOWN: col=8
        setPos(44, 8, 5);
        setPos(45, 8, 4);
        setPos(46, 8, 3);
        setPos(47, 8, 2);
        setPos(48, 8, 1);
        // Bottom edge transition (3 cells): row=0
        setPos(49, 8, 0);
        setPos(50, 7, 0);
        setPos(51, 6, 0);
    }

    private void setPos(int cellIndex, int gridCol, int gridRow) {
        float x = boardX + gridCol * cellSize;
        float y = boardY + gridRow * cellSize;
        sharedPathPositions[cellIndex] = new Vector2(x, y);
    }

    private void calculateHomeLanePositions() {
        // Corner 0 (bottom-left): col=7, rows 1..6 (going UP)
        for (int i = 0; i < 6; i++) {
            rawCornerHomeLanes[0][i] =
                new Vector2(boardX + 7 * cellSize, boardY + (i + 1) * cellSize);
        }

        // Corner 1 (top-left): row=7, cols 1..6 (going RIGHT)
        for (int i = 0; i < 6; i++) {
            rawCornerHomeLanes[1][i] =
                new Vector2(boardX + (i + 1) * cellSize, boardY + 7 * cellSize);
        }

        // Corner 2 (top-right): col=7, rows 13..8 (going DOWN)
        for (int i = 0; i < 6; i++) {
            rawCornerHomeLanes[2][i] =
                new Vector2(boardX + 7 * cellSize, boardY + (13 - i) * cellSize);
        }

        // Corner 3 (bottom-right): row=7, cols 13..8 (going LEFT)
        for (int i = 0; i < 6; i++) {
            rawCornerHomeLanes[3][i] =
                new Vector2(boardX + (13 - i) * cellSize, boardY + 7 * cellSize);
        }

        // Assign to player colors based on cornerConfig
        for (PlayerColor color : PlayerColor.values()) {
            int corner = cornerConfig.getCornerForColor(color);
            for (int i = 0; i < 6; i++) {
                homeLanePositions[color.ordinal()][i] = rawCornerHomeLanes[corner][i];
            }
        }
    }

    private void calculateStartingAreaPositions() {
        int[][] areaOffsets = {
            {1, 1},   // Corner 0: bottom-left
            {1, 10},  // Corner 1: top-left
            {10, 10}, // Corner 2: top-right
            {10, 1}   // Corner 3: bottom-right
        };

        int[][] slotOffsets = {{1, 1}, {3, 1}, {1, 3}, {3, 3}};

        for (int c = 0; c < 4; c++) {
            for (int p = 0; p < 4; p++) {
                float x = boardX + (areaOffsets[c][0] + slotOffsets[p][0]) * cellSize;
                float y = boardY + (areaOffsets[c][1] + slotOffsets[p][1]) * cellSize;
                rawCornerStartingAreas[c][p] = new Vector2(x, y);
            }
        }

        // Assign to player colors based on cornerConfig
        for (PlayerColor color : PlayerColor.values()) {
            int corner = cornerConfig.getCornerForColor(color);
            for (int p = 0; p < 4; p++) {
                startingAreaPositions[color.ordinal()][p] = rawCornerStartingAreas[corner][p];
            }
        }
    }

    // ========== Color Helpers ==========

    private Color getCellColor(int cellIndex) {
        if (cellIndex == GameConfig.RED_ENTRY) {
            PlayerColor c = cornerConfig.getColorForCorner(0);
            return c != null ? getPlayerColorLight(c) : CELL_NORMAL;
        }
        if (cellIndex == GameConfig.BLUE_ENTRY) {
            PlayerColor c = cornerConfig.getColorForCorner(1);
            return c != null ? getPlayerColorLight(c) : CELL_NORMAL;
        }
        if (cellIndex == GameConfig.GREEN_ENTRY) {
            PlayerColor c = cornerConfig.getColorForCorner(2);
            return c != null ? getPlayerColorLight(c) : CELL_NORMAL;
        }
        if (cellIndex == GameConfig.YELLOW_ENTRY) {
            PlayerColor c = cornerConfig.getColorForCorner(3);
            return c != null ? getPlayerColorLight(c) : CELL_NORMAL;
        }
        if (GameConfig.SAFE_CELL_INDICES.contains(cellIndex)) {
            return CELL_SAFE;
        }
        return CELL_NORMAL;
    }

    /**
     * Returns the full-strength color for a player (darker/richer/saturated).
     */
    public static Color getPlayerColor(PlayerColor color) {
        switch (color) {
            case RED: return new Color(0.75f, 0.10f, 0.10f, 1f);
            case BLUE: return new Color(0.10f, 0.25f, 0.75f, 1f);
            case GREEN: return new Color(0.10f, 0.55f, 0.15f, 1f);
            case YELLOW: return new Color(0.80f, 0.65f, 0.05f, 1f);
            default: return Color.WHITE;
        }
    }

    private Color getPlayerColorLight(PlayerColor color) {
        switch (color) {
            case RED: return new Color(0.95f, 0.60f, 0.60f, 1f);
            case BLUE: return new Color(0.60f, 0.68f, 0.95f, 1f);
            case GREEN: return new Color(0.60f, 0.92f, 0.65f, 1f);
            case YELLOW: return new Color(0.95f, 0.90f, 0.55f, 1f);
            default: return Color.WHITE;
        }
    }

    private Color getPlayerColorMedium(PlayerColor color) {
        switch (color) {
            case RED: return new Color(0.82f, 0.25f, 0.25f, 1f);
            case BLUE: return new Color(0.25f, 0.38f, 0.85f, 1f);
            case GREEN: return new Color(0.20f, 0.72f, 0.30f, 1f);
            case YELLOW: return new Color(0.85f, 0.75f, 0.20f, 1f);
            default: return Color.WHITE;
        }
    }
}
