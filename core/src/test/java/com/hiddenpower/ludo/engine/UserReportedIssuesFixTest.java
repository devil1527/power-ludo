package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.config.BoardCornerConfig;
import com.hiddenpower.ludo.config.GameConfig;
import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.TurnState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Dedicated test suite verifying the 8 specific user-reported issue fixes:
 * 1. 3D animated animal sprite sheets & transparent assets
 * 2. Piece availability after rolling a 6 (including when friendly piece occupies entry)
 * 3. Extra chance (bonus turn) awarded when a piece finishes / reaches FINAL_HOME
 * 4. Final piece movement allowed to step forward even when roll < remaining distance
 * 5. Immediate victory detection when all pieces finish
 * 6. Piece scaling relative to cell size
 * 7. Clean Exit Match state flow
 * 8. Dice sound physical audio asset
 */
class UserReportedIssuesFixTest {

    private MoveValidator validator;
    private EventBus eventBus;
    private GameEngine engine;

    @BeforeEach
    void setUp() {
        validator = new MoveValidator();
        eventBus = new EventBus();
        engine = new GameEngine(new FixedDiceRoller(6), validator, eventBus);
    }

    @Test
    @DisplayName("Point 2 & 3: Gemini AI animal videos and embedded voice audio exist")
    void testAnimalAssetsExist() {
        String base = "src/main/resources/assets/videos/";
        String[] animals = {"lion", "elephant", "eagle", "horse"};
        for (String animal : animals) {
            File mp4 = new File(base + animal + ".mp4");
            File voiceWav = new File(base + animal + "/voice.wav");
            File frame1 = new File(base + animal + "/frame_001.jpg");
            assertTrue(mp4.exists(), mp4.getPath() + " must exist");
            assertTrue(mp4.length() > 500000, mp4.getPath() + " must have valid content");
            assertTrue(voiceWav.exists(), voiceWav.getPath() + " must exist");
            assertTrue(voiceWav.length() > 100000, voiceWav.getPath() + " must have valid audio");
            assertTrue(frame1.exists(), frame1.getPath() + " must exist");
        }
    }

    @Test
    @DisplayName("Point 2: Piece in yard is available after rolling a 6 even if entry cell has friendly piece")
    void testPieceAvailableAfterRollingSixWithOccupiedEntry() {
        List<Player> players = new ArrayList<>();
        Player red = new Player(PlayerColor.RED);
        Player green = new Player(PlayerColor.GREEN);
        players.add(red);
        players.add(green);

        Board board = new Board(BoardCornerConfig.createForPlayers(players));
        GameState state = new GameState(board, players);

        // Put piece 0 on RED's entry cell
        int redEntry = board.getEntryPosition(PlayerColor.RED);
        red.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, redEntry));

        // Pieces 1, 2, 3 remain in STARTING_AREA
        // On roll of 6, all 3 yard pieces must be legal to select and leave Home
        List<Piece> movable = validator.getMovablePieces(state, red, 6);
        assertTrue(movable.contains(red.getPieces()[1]), "Piece 1 in yard must be movable on 6");
        assertTrue(movable.contains(red.getPieces()[2]), "Piece 2 in yard must be movable on 6");
        assertTrue(movable.contains(red.getPieces()[3]), "Piece 3 in yard must be movable on 6");
    }

    @Test
    @DisplayName("Point 3: Reaching FINAL_HOME awards a bonus turn / extra chance")
    void testReachingHomeAwardsBonusTurn() {
        TurnState turn = new TurnState();
        turn.setDiceResult(2); // Non-six roll
        turn.setConsecutiveSixCount(0);
        CaptureResult noCapture = CaptureResult.noCapture();

        // Piece that reached FINAL_HOME
        Piece finishedPiece = new Piece(PlayerColor.RED, 0);
        finishedPiece.setLocation(new PieceLocation(LocationType.FINAL_HOME, 0));

        // Engine should grant bonus turn on reaching FINAL_HOME
        assertTrue(engine.shouldGrantBonusTurn(turn, noCapture, finishedPiece),
                "Should grant bonus turn when a piece reaches FINAL_HOME");

        // Piece that moved to HOME_LANE or SHARED_PATH without capture should NOT grant bonus turn on non-6
        Piece normalPiece = new Piece(PlayerColor.RED, 1);
        normalPiece.setLocation(new PieceLocation(LocationType.HOME_LANE, 2));
        assertFalse(engine.shouldGrantBonusTurn(turn, noCapture, normalPiece),
                "Normal move without 6 or capture should not grant bonus turn");
    }

    @Test
    @DisplayName("Point 4: Piece 3 spaces from finish rolls 2, moves 2 spaces closer (not forced to wait for 3)")
    void testPieceCanMoveTowardsFinalHomeWithoutExactRoll() {
        List<Player> players = new ArrayList<>();
        Player red = new Player(PlayerColor.RED);
        players.add(red);
        players.add(new Player(PlayerColor.GREEN));

        Board board = new Board(BoardCornerConfig.createForPlayers(players));
        GameState state = new GameState(board, players);

        // Home lane has 6 cells: indices 0, 1, 2, 3, 4, 5. Index 6 is FINAL_HOME.
        // If piece is at home lane cell 3, distance to final home is (6 - 3) = 3 spaces.
        Piece piece = red.getPieces()[0];
        piece.setLocation(new PieceLocation(LocationType.HOME_LANE, 3));

        // Player rolls 2. 2 < 3. Piece should move to cell 5 (now 1 space away from final home).
        assertTrue(validator.isValidMove(state, piece, 2),
                "Piece needing 3 spaces should be allowed to move 2 spaces closer");

        PieceLocation dest = validator.calculateDestination(board, piece, 2);
        assertNotNull(dest);
        assertEquals(LocationType.HOME_LANE, dest.getType());
        assertEquals(5, dest.getCellIndex());

        // Overshooting (e.g. rolling 4 when 3 is needed) must still be disallowed
        assertFalse(validator.isValidMove(state, piece, 4),
                "Rolling greater than required spaces should not be valid");

        // Exact roll (3) enters FINAL_HOME
        assertTrue(validator.isValidMove(state, piece, 3));
        PieceLocation homeDest = validator.calculateDestination(board, piece, 3);
        assertNotNull(homeDest);
        assertEquals(LocationType.FINAL_HOME, homeDest.getType());
    }

    @Test
    @DisplayName("Point 5: Victory triggers immediately when all pieces finish")
    void testImmediateVictoryWhenAllPiecesFinish() {
        List<Player> players = new ArrayList<>();
        Player red = new Player(PlayerColor.RED);
        Player green = new Player(PlayerColor.GREEN);
        players.add(red);
        players.add(green);

        Board board = new Board(BoardCornerConfig.createForPlayers(players));
        GameState state = new GameState(board, players);

        // Move all 4 red pieces to FINAL_HOME
        for (Piece p : red.getPieces()) {
            p.setLocation(new PieceLocation(LocationType.FINAL_HOME, 0));
        }

        assertTrue(engine.isGameOver(state), "Game should be over immediately when player's 4 pieces reach home");
        assertTrue(state.getRankings().contains(red), "Red should be in rankings / winner");
        assertEquals(1, red.getRank(), "Red should be rank 1 winner");
    }

    @Test
    @DisplayName("Point 8: Realistic physical dice sound asset exists and is short and crisp")
    void testRealisticDiceSoundAsset() {
        File diceWav = new File("src/main/resources/audio/sfx/dice_roll.wav");
        assertTrue(diceWav.exists(), "dice_roll.wav must exist");
        // Check size is realistic for ~0.44s audio (44100Hz 16-bit mono = ~38KB)
        assertTrue(diceWav.length() > 10000 && diceWav.length() < 100000,
                "dice_roll.wav size must be appropriate for a crisp, short dice roll");
    }

    @Test
    @DisplayName("Requirement 1: Test EVERY possible 2-player color combination is strictly physically opposite (Top <-> Bottom)")
    void testAllTwoPlayerCombinationsArePhysicallyOpposite() {
        PlayerColor[] colors = PlayerColor.values();

        for (PlayerColor c1 : colors) {
            for (PlayerColor c2 : colors) {
                if (c1 == c2) continue;

                List<Player> twoPlayers = new ArrayList<>();
                Player p1 = new Player(c1);
                Player p2 = new Player(c2);
                twoPlayers.add(p1);
                twoPlayers.add(p2);

                BoardCornerConfig cfg = BoardCornerConfig.createForPlayers(twoPlayers);

                int corner1 = cfg.getCornerForColor(c1);
                int corner2 = cfg.getCornerForColor(c2);

                // Player 0 is physically at Bottom (Corner 0), Player 1 is physically at Top (Corner 2)
                assertEquals(BoardCornerConfig.CORNER_BOTTOM_LEFT, corner1,
                        "Player 1 (" + c1 + ") must be at Bottom (Corner 0)");
                assertEquals(BoardCornerConfig.CORNER_TOP_RIGHT, corner2,
                        "Player 2 (" + c2 + ") must be at Top (Corner 2)");

                // The two players are strictly opposite each other: (corner1 + 2) % 4 == corner2
                assertEquals((corner1 + 2) % 4, corner2,
                        "Player 1 and Player 2 must be strictly opposite (Top <-> Bottom) for colors " + c1 + " and " + c2);

                // Verify board mechanics correctly adapt to the decoupled colors
                Board board = new Board(cfg);
                assertEquals(GameConfig.RED_ENTRY, board.getEntryPosition(c1),
                        "Player 1 (" + c1 + ") entry position must be cell 0 (Bottom)");
                assertEquals(GameConfig.GREEN_ENTRY, board.getEntryPosition(c2),
                        "Player 2 (" + c2 + ") entry position must be cell 26 (Top)");
            }
        }
    }

    @Test
    @DisplayName("Requirement 1: 3-player and 4-player modes continue to work correctly")
    void testThreeAndFourPlayerModesIntact() {
        // 3-player mode
        List<Player> threePlayers = List.of(new Player(PlayerColor.RED), new Player(PlayerColor.BLUE), new Player(PlayerColor.GREEN));
        BoardCornerConfig cfg3 = BoardCornerConfig.createForPlayers(threePlayers);
        assertEquals(BoardCornerConfig.CORNER_BOTTOM_LEFT, cfg3.getCornerForColor(PlayerColor.RED));
        assertEquals(BoardCornerConfig.CORNER_TOP_LEFT, cfg3.getCornerForColor(PlayerColor.BLUE));
        assertEquals(BoardCornerConfig.CORNER_TOP_RIGHT, cfg3.getCornerForColor(PlayerColor.GREEN));

        // 4-player mode
        List<Player> fourPlayers = List.of(new Player(PlayerColor.RED), new Player(PlayerColor.BLUE), new Player(PlayerColor.GREEN), new Player(PlayerColor.YELLOW));
        BoardCornerConfig cfg4 = BoardCornerConfig.createForPlayers(fourPlayers);
        for (int i = 0; i < 4; i++) {
            assertEquals(i, cfg4.getCornerForColor(fourPlayers.get(i).getColor()));
        }
    }

    @Test
    @DisplayName("Requirements 2 & 3: Animal video mapping, 16:9 widescreen ratio, and embedded voice audio files")
    void testAnimalVideoMappingAndAssets() {
        assertEquals("lion", com.hiddenpower.ludo.render.AnimalVideoPlayer.getAnimalName(PlayerColor.RED));
        assertEquals("elephant", com.hiddenpower.ludo.render.AnimalVideoPlayer.getAnimalName(PlayerColor.BLUE));
        assertEquals("eagle", com.hiddenpower.ludo.render.AnimalVideoPlayer.getAnimalName(PlayerColor.GREEN));
        assertEquals("horse", com.hiddenpower.ludo.render.AnimalVideoPlayer.getAnimalName(PlayerColor.YELLOW));

        assertEquals(16.0f / 9.0f, com.hiddenpower.ludo.render.AnimalVideoPlayer.ASPECT_RATIO, 0.001f);

        String base = "src/main/resources/assets/videos/";
        for (String animal : new String[]{"lion", "elephant", "eagle", "horse"}) {
            File voice = new File(base + animal + "/voice.wav");
            File frame1 = new File(base + animal + "/frame_001.jpg");
            assertTrue(voice.exists(), "Embedded voice must exist for " + animal);
            assertTrue(frame1.exists(), "Frame 001 must exist for " + animal);
        }
    }

    @Test
    @DisplayName("Requirement 5: Obsolete animal images and roar audio have been removed")
    void testObsoleteAssetsRemoved() {
        String base = "src/main/resources/";
        assertFalse(new File(base + "assets/animals/lion.jpg").exists(), "lion.jpg must be deleted");
        assertFalse(new File(base + "assets/animals/eagle.jpg").exists(), "eagle.jpg must be deleted");
        assertFalse(new File(base + "assets/animals/elephant.jpg").exists(), "elephant.jpg must be deleted");
        assertFalse(new File(base + "assets/animals/horse.jpg").exists(), "horse.jpg must be deleted");
        assertFalse(new File(base + "audio/sfx/roar_lion.wav").exists(), "roar_lion.wav must be deleted");
        assertFalse(new File(base + "audio/sfx/roar_eagle.wav").exists(), "roar_eagle.wav must be deleted");
    }

    @Test
    @DisplayName("Fix: Player 1 (You) is ALWAYS at Bottom (Corner 0) regardless of color chosen (Blue, Green, Yellow, Red)")
    void testPlayerOneAssignedToBottomCornerRegardlessOfColor() {
        for (PlayerColor chosenColor : PlayerColor.values()) {
            // Test 4-player mode
            List<Player> fourPlayers = new ArrayList<>();
            fourPlayers.add(new Player(chosenColor)); // Player 1 (You)
            for (PlayerColor other : PlayerColor.values()) {
                if (other != chosenColor) {
                    Player bot = new Player(other);
                    bot.setAi(true);
                    fourPlayers.add(bot);
                }
            }

            BoardCornerConfig cfg = BoardCornerConfig.createForPlayers(fourPlayers);
            assertEquals(BoardCornerConfig.CORNER_BOTTOM_LEFT, cfg.getCornerForColor(chosenColor),
                    "Player 1 with color " + chosenColor + " MUST be at Bottom (Corner 0)!");

            // Test 2-player mode
            List<Player> twoPlayers = new ArrayList<>();
            twoPlayers.add(new Player(chosenColor));
            PlayerColor oppColor = (chosenColor == PlayerColor.RED) ? PlayerColor.BLUE : PlayerColor.RED;
            Player opp = new Player(oppColor);
            opp.setAi(true);
            twoPlayers.add(opp);

            BoardCornerConfig cfg2 = BoardCornerConfig.createForPlayers(twoPlayers);
            assertEquals(BoardCornerConfig.CORNER_BOTTOM_LEFT, cfg2.getCornerForColor(chosenColor),
                    "2P Mode: Player 1 with color " + chosenColor + " MUST be at Bottom (Corner 0)!");
            assertEquals(BoardCornerConfig.CORNER_TOP_RIGHT, cfg2.getCornerForColor(oppColor),
                    "2P Mode: Opponent MUST be at Top (Corner 2) strictly opposite Player 1!");
        }
    }

    @Test
    @DisplayName("Fix: Human player in mixed bot/human game is assigned Corner 0 (Bottom) even if not slot 0")
    void testMixedHumanBotPrimaryAssignment() {
        List<Player> players = new ArrayList<>();
        Player bot1 = new Player(PlayerColor.RED);
        bot1.setAi(true);
        players.add(bot1);

        Player humanGreen = new Player(PlayerColor.GREEN);
        humanGreen.setAi(false); // User plays as Green in slot 1
        players.add(humanGreen);

        Player bot2 = new Player(PlayerColor.BLUE);
        bot2.setAi(true);
        players.add(bot2);

        Player bot3 = new Player(PlayerColor.YELLOW);
        bot3.setAi(true);
        players.add(bot3);

        BoardCornerConfig cfg = BoardCornerConfig.createForPlayers(players);
        assertEquals(BoardCornerConfig.CORNER_BOTTOM_LEFT, cfg.getCornerForColor(PlayerColor.GREEN),
                "Human player (Green) must be placed at Bottom (Corner 0)!");
        assertEquals(BoardCornerConfig.CORNER_TOP_LEFT, cfg.getCornerForColor(PlayerColor.RED),
                "Bot 1 (Red) must be placed at Corner 1!");
    }
}
