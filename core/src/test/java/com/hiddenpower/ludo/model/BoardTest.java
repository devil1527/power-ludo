package com.hiddenpower.ludo.model;

import com.hiddenpower.ludo.config.GameConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BoardTest {

    private Board board;

    @BeforeEach
    void setUp() {
        board = new Board();
    }

    @Nested
    @DisplayName("Board Structure")
    class Structure {

        @Test
        @DisplayName("shared path has exactly 52 cells")
        void sharedPathHas52Cells() {
            assertEquals(52, board.getSharedPath().length);
        }

        @Test
        @DisplayName("each shared path cell has correct index and type")
        void sharedPathCellsHaveCorrectProperties() {
            for (int i = 0; i < 52; i++) {
                Cell cell = board.getSharedCell(i);
                assertEquals(i, cell.getIndex());
                assertEquals(CellType.SHARED_PATH, cell.getType());
            }
        }

        @Test
        @DisplayName("safe cells configured correctly")
        void safeCellsConfigured() {
            Set<Integer> expectedSafe = Set.of(0, 8, 13, 21, 26, 34, 39, 47);
            assertEquals(expectedSafe, board.getSafeCellIndices());

            for (int i = 0; i < 52; i++) {
                Cell cell = board.getSharedCell(i);
                if (expectedSafe.contains(i)) {
                    assertTrue(cell.isSafe(), "Cell " + i + " should be safe");
                } else {
                    assertFalse(cell.isSafe(), "Cell " + i + " should not be safe");
                }
            }
        }

        @Test
        @DisplayName("each color has a home lane of 6 cells")
        void homeLanesHave6Cells() {
            for (PlayerColor color : PlayerColor.values()) {
                Cell[] lane = board.getHomeLane(color);
                assertEquals(6, lane.length);
                for (int i = 0; i < 6; i++) {
                    assertEquals(i, lane[i].getIndex());
                    assertEquals(CellType.HOME_LANE, lane[i].getType());
                    assertTrue(lane[i].isSafe(), "Home lane cells should be safe");
                }
            }
        }

        @Test
        @DisplayName("each color has a final home")
        void finalHomesExist() {
            for (PlayerColor color : PlayerColor.values()) {
                Cell finalHome = board.getFinalHome(color);
                assertNotNull(finalHome);
                assertEquals(CellType.FINAL_HOME, finalHome.getType());
            }
        }

        @Test
        @DisplayName("each color has a starting area")
        void startingAreasExist() {
            for (PlayerColor color : PlayerColor.values()) {
                Cell startingArea = board.getStartingArea(color);
                assertNotNull(startingArea);
                assertEquals(CellType.STARTING_AREA, startingArea.getType());
            }
        }

        @Test
        @DisplayName("entry positions match GameConfig")
        void entryPositions() {
            assertEquals(0, board.getEntryPosition(PlayerColor.RED));
            assertEquals(13, board.getEntryPosition(PlayerColor.BLUE));
            assertEquals(26, board.getEntryPosition(PlayerColor.GREEN));
            assertEquals(39, board.getEntryPosition(PlayerColor.YELLOW));
        }

        @Test
        @DisplayName("home lane entries match GameConfig")
        void homeLaneEntries() {
            assertEquals(50, board.getHomeLaneEntry(PlayerColor.RED));
            assertEquals(11, board.getHomeLaneEntry(PlayerColor.BLUE));
            assertEquals(24, board.getHomeLaneEntry(PlayerColor.GREEN));
            assertEquals(37, board.getHomeLaneEntry(PlayerColor.YELLOW));
        }
    }

    @Nested
    @DisplayName("Path-Distance API")
    class PathDistance {

        @Test
        @DisplayName("distance from entry is 0 at entry cell")
        void distanceZeroAtEntry() {
            assertEquals(0, board.getDistanceFromPlayerEntry(PlayerColor.RED, 0));
            assertEquals(0, board.getDistanceFromPlayerEntry(PlayerColor.BLUE, 13));
            assertEquals(0, board.getDistanceFromPlayerEntry(PlayerColor.GREEN, 26));
            assertEquals(0, board.getDistanceFromPlayerEntry(PlayerColor.YELLOW, 39));
        }

        @Test
        @DisplayName("distance calculation wraps correctly")
        void distanceWraps() {
            // Red enters at 0; cell 51 is distance 51
            assertEquals(51, board.getDistanceFromPlayerEntry(PlayerColor.RED, 51));
            // Blue enters at 13; cell 12 is distance 51 (wrapping: 12 - 13 + 52 = 51)
            assertEquals(51, board.getDistanceFromPlayerEntry(PlayerColor.BLUE, 12));
            // Green enters at 26; cell 25 is distance 51
            assertEquals(51, board.getDistanceFromPlayerEntry(PlayerColor.GREEN, 25));
            // Yellow enters at 39; cell 38 is distance 51
            assertEquals(51, board.getDistanceFromPlayerEntry(PlayerColor.YELLOW, 38));
        }

        @Test
        @DisplayName("distance at specific cells for Red")
        void distanceRedExamples() {
            // Red enters at 0
            assertEquals(5, board.getDistanceFromPlayerEntry(PlayerColor.RED, 5));
            assertEquals(13, board.getDistanceFromPlayerEntry(PlayerColor.RED, 13));
            assertEquals(50, board.getDistanceFromPlayerEntry(PlayerColor.RED, 50));
        }

        @Test
        @DisplayName("distance at specific cells for Blue")
        void distanceBlueExamples() {
            // Blue enters at 13
            assertEquals(5, board.getDistanceFromPlayerEntry(PlayerColor.BLUE, 18));
            assertEquals(39, board.getDistanceFromPlayerEntry(PlayerColor.BLUE, 0)); // 0 - 13 + 52 = 39
            assertEquals(50, board.getDistanceFromPlayerEntry(PlayerColor.BLUE, 11)); // home lane entry cell
        }

        @Test
        @DisplayName("getSharedCellAtDistance returns correct cell index")
        void sharedCellAtDistance() {
            // Red at distance 5 → cell 5
            assertEquals(5, board.getSharedCellAtDistance(PlayerColor.RED, 5));
            // Red at distance 50 → cell 50 (home lane entry)
            assertEquals(50, board.getSharedCellAtDistance(PlayerColor.RED, 50));
            // Blue at distance 0 → cell 13
            assertEquals(13, board.getSharedCellAtDistance(PlayerColor.BLUE, 0));
            // Blue at distance 50 → cell 11 (home lane entry)
            assertEquals(11, board.getSharedCellAtDistance(PlayerColor.BLUE, 50));
            // Green at distance 50 → cell 24 (home lane entry)
            assertEquals(24, board.getSharedCellAtDistance(PlayerColor.GREEN, 50));
            // Yellow at distance 50 → cell 37 (home lane entry)
            assertEquals(37, board.getSharedCellAtDistance(PlayerColor.YELLOW, 50));
        }

        @Test
        @DisplayName("getSharedCellAtDistance wraps around")
        void sharedCellAtDistanceWraps() {
            // Yellow enters at 39; distance 20 → cell (39 + 20) % 52 = 7
            assertEquals(7, board.getSharedCellAtDistance(PlayerColor.YELLOW, 20));
        }

        @Test
        @DisplayName("entersHomeLane returns true when move crosses entry point")
        void entersHomeLane() {
            // Red at cell 50 (distance 50, the home lane entry), dice 1 → distance 51 > 50 → enters
            assertTrue(board.entersHomeLane(PlayerColor.RED, 50, 1));
            // Red at cell 48, dice 3 → distance 48+3=51 > 50 → enters
            assertTrue(board.entersHomeLane(PlayerColor.RED, 48, 3));
            // Blue at cell 11 (distance 50 from entry 13), dice 1 → enters
            assertTrue(board.entersHomeLane(PlayerColor.BLUE, 11, 1));
        }

        @Test
        @DisplayName("entersHomeLane returns false when move stays on shared path")
        void doesNotEnterHomeLane() {
            // Red at cell 0 (distance 0), dice 6 → distance 6 ≤ 50 → no entry
            assertFalse(board.entersHomeLane(PlayerColor.RED, 0, 6));
            // Red at cell 49 (distance 49), dice 1 → distance 50 ≤ 50 → no entry (lands on last shared cell)
            assertFalse(board.entersHomeLane(PlayerColor.RED, 49, 1));
            // Blue at cell 10 (distance 49 from entry 13: 10-13+52=49), dice 1 → distance 50 → no entry
            assertFalse(board.entersHomeLane(PlayerColor.BLUE, 10, 1));
        }

        @Test
        @DisplayName("cellsUntilHomeLaneEntry from entry point is 50")
        void cellsUntilFromEntry() {
            // From entry cell (distance 0), need to travel 50 cells to reach home lane entry cell
            assertEquals(50, board.cellsUntilHomeLaneEntry(PlayerColor.RED, 0));
            assertEquals(50, board.cellsUntilHomeLaneEntry(PlayerColor.BLUE, 13));
            assertEquals(50, board.cellsUntilHomeLaneEntry(PlayerColor.GREEN, 26));
            assertEquals(50, board.cellsUntilHomeLaneEntry(PlayerColor.YELLOW, 39));
        }

        @Test
        @DisplayName("cellsUntilHomeLaneEntry at home lane entry cell is 0")
        void cellsUntilFromHomeLaneEntryCell() {
            // At distance 50 (the home lane entry cell), already there
            // Red at cell 50 → distance 50 → remaining = 0
            assertEquals(0, board.cellsUntilHomeLaneEntry(PlayerColor.RED, 50));
            // Blue at cell 11 → distance 50 → remaining = 0
            assertEquals(0, board.cellsUntilHomeLaneEntry(PlayerColor.BLUE, 11));
        }

        @Test
        @DisplayName("cellsUntilHomeLaneEntry at one before home lane entry")
        void cellsUntilFromOneBeforeEntry() {
            // Red at cell 49 → distance 49 → remaining = 50 - 49 = 1
            assertEquals(1, board.cellsUntilHomeLaneEntry(PlayerColor.RED, 49));
        }

        @Test
        @DisplayName("getDistanceFromPlayerEntry and getSharedCellAtDistance are inverses")
        void distanceAndCellAreInverses() {
            for (PlayerColor color : PlayerColor.values()) {
                for (int distance = 0; distance < 52; distance++) {
                    int cell = board.getSharedCellAtDistance(color, distance);
                    int computedDistance = board.getDistanceFromPlayerEntry(color, cell);
                    assertEquals(distance, computedDistance,
                            color + ": distance " + distance + " → cell " + cell + " → distance " + computedDistance);
                }
            }
        }
    }

    @Nested
    @DisplayName("Cell")
    class CellTests {

        @Test
        @DisplayName("cell starts with no occupants")
        void cellStartsEmpty() {
            Cell cell = new Cell(0, CellType.SHARED_PATH, false);
            assertFalse(cell.isOccupied());
            assertTrue(cell.getOccupants().isEmpty());
        }

        @Test
        @DisplayName("can add and remove occupants")
        void addRemoveOccupants() {
            Cell cell = new Cell(5, CellType.SHARED_PATH, false);
            Piece piece = new Piece(PlayerColor.RED, 0);

            cell.addOccupant(piece);
            assertTrue(cell.isOccupied());
            assertEquals(1, cell.getOccupants().size());
            assertSame(piece, cell.getOccupants().get(0));

            cell.removeOccupant(piece);
            assertFalse(cell.isOccupied());
        }

        @Test
        @DisplayName("occupants list is unmodifiable")
        void occupantsUnmodifiable() {
            Cell cell = new Cell(0, CellType.SHARED_PATH, true);
            assertThrows(UnsupportedOperationException.class,
                    () -> cell.getOccupants().add(new Piece(PlayerColor.RED, 0)));
        }
    }
}
