package com.hiddenpower.ludo.engine;

import com.hiddenpower.ludo.config.BoardCornerConfig;
import com.hiddenpower.ludo.config.GameConfig;
import com.hiddenpower.ludo.config.GamePreferences;
import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.model.Board;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Validates the commercial gameplay upgrade requirements:
 * 1. Color -> Board start position mapping (Fix wrong start location for colors)
 * 2. 2-Player mode strictly opposite board positions
 * 3. Consecutive six behavior: Piece B from home can be chosen on second 6
 * 4. Stale piece cleanup on bonus turns
 * 5. 3D Animation sprite sheet assets & soft music audio files
 */
class CommercialGameplayUpgradeTest {

    private EventBus eventBus;
    private MoveValidator moveValidator;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        moveValidator = new MoveValidator();
    }

    // =========================================================================
    // 1. Color -> Board Start Position Mapping
    // =========================================================================

    @Test
    void testColorToStartingPositionMapping() {
        // Test with different player color combinations
        List<Player> players = new ArrayList<>();
        players.add(new Player(PlayerColor.BLUE));
        players.add(new Player(PlayerColor.RED));

        BoardCornerConfig cornerConfig = BoardCornerConfig.createForPlayers(players);
        Board board = new Board(cornerConfig);

        Player bluePlayer = players.get(0);
        Piece bluePieceInYard = bluePlayer.getPieces()[0];
        assertEquals(LocationType.STARTING_AREA, bluePieceInYard.getLocation().getType());

        // When rolling a 6 from yard, piece destination MUST match the board's entry position for that color
        PieceLocation dest = moveValidator.calculateDestination(board, bluePieceInYard, 6);
        assertNotNull(dest);
        assertEquals(LocationType.SHARED_PATH, dest.getType());
        assertEquals(board.getEntryPosition(PlayerColor.BLUE), dest.getCellIndex(),
                "Blue piece must enter board at Blue's board entry position!");

        Player redPlayer = players.get(1);
        Piece redPieceInYard = redPlayer.getPieces()[0];
        PieceLocation redDest = moveValidator.calculateDestination(board, redPieceInYard, 6);
        assertNotNull(redDest);
        assertEquals(LocationType.SHARED_PATH, redDest.getType());
        assertEquals(board.getEntryPosition(PlayerColor.RED), redDest.getCellIndex(),
                "Red piece must enter board at Red's board entry position!");
    }

    // =========================================================================
    // 2. Two-Player Mode Must Use Strictly Opposite Board Positions
    // =========================================================================

    @Test
    void testTwoPlayerAlwaysOppositeCorners() {
        PlayerColor[] colors = PlayerColor.values();

        for (PlayerColor c1 : colors) {
            for (PlayerColor c2 : colors) {
                if (c1 == c2) continue;

                List<Player> twoPlayers = new ArrayList<>();
                twoPlayers.add(new Player(c1));
                twoPlayers.add(new Player(c2));

                BoardCornerConfig cfg = BoardCornerConfig.createForPlayers(twoPlayers);
                int corner1 = cfg.getCornerForColor(c1);
                int corner2 = cfg.getCornerForColor(c2);

                // Corner 0 (Bottom-Left) is opposite Corner 2 (Top-Right)
                // Corner 1 (Top-Left) is opposite Corner 3 (Bottom-Right)
                assertEquals((corner1 + 2) % 4, corner2,
                        "In 2-player mode, " + c1 + " (Corner " + corner1 + ") and " + c2 + " (Corner " + corner2 + ") must be opposite!");
            }
        }
    }

    // =========================================================================
    // 3. Consecutive Six: Player Can Choose Piece B From Home
    // =========================================================================

    @Test
    void testConsecutiveSixAllowsChoosingAnotherPieceFromHome() {
        GameEngine engine = new GameEngine(new FixedDiceRoller(6, 6), moveValidator, eventBus);
        List<Player> players = new ArrayList<>();
        players.add(new Player(PlayerColor.RED));
        players.add(new Player(PlayerColor.GREEN));

        BoardCornerConfig cornerConfig = BoardCornerConfig.createForPlayers(players);
        Board board = new Board(cornerConfig);
        GameState state = new GameState(board, players);
        engine.beginTurn(state);

        Player player = state.getActivePlayer();
        Piece pieceA = player.getPieces()[0];
        Piece pieceB = player.getPieces()[1];

        // Turn 1: Roll 6, move Piece A out of yard onto entry
        engine.rollDice(state);
        engine.movePiece(state, pieceA);
        assertEquals(LocationType.SHARED_PATH, pieceA.getLocation().getType());
        assertEquals(board.getEntryPosition(PlayerColor.RED), pieceA.getLocation().getCellIndex());

        // Piece A advances forward along the board (e.g., active on board at cell 10)
        pieceA.setLocation(new PieceLocation(LocationType.SHARED_PATH, 10));

        // Turn 2: Roll 6 again (consecutive six)
        engine.beginBonusTurn(state);
        engine.rollDice(state);

        // Regenerate legal moves after second six
        List<Piece> movable = moveValidator.getMovablePieces(state, player, 6);

        // BOTH Piece A (on shared path) AND Piece B (in Home) must be legal moves!
        assertTrue(movable.contains(pieceA), "Piece A should be movable forward by 6!");
        assertTrue(movable.contains(pieceB), "Piece B in Home should be legal to leave Home onto entryCell!");
        assertEquals(4, movable.size(), "All 3 yard pieces and 1 active piece should be legal to choose!");
    }

    // =========================================================================
    // 4. Turn Timer Config Defaults & Updates
    // =========================================================================

    @Test
    void testTurnTimerPreferences() {
        GamePreferences prefs = GamePreferences.getInstance();
        assertEquals(30, prefs.getTurnTimerDuration());

        prefs.setTurnTimerDuration(45);
        assertEquals(45, prefs.getTurnTimerDuration());

        prefs.setTurnTimerDuration(30); // restore default
        assertEquals(30, prefs.getTurnTimerDuration());
    }

    // =========================================================================
    // 5. 3D Animation Sprite Sheets & Audio Assets Verification
    // =========================================================================

    @Test
    void testAnimationSpriteSheetsAndAudioExist() {
        String baseDir = "src/main/resources/";
        // Check Gemini AI video files and embedded voices
        File lionVideo = new File(baseDir + "assets/videos/lion.mp4");
        File elephantVideo = new File(baseDir + "assets/videos/elephant.mp4");
        File eagleVideo = new File(baseDir + "assets/videos/eagle.mp4");
        File horseVideo = new File(baseDir + "assets/videos/horse.mp4");

        assertTrue(lionVideo.exists(), "lion.mp4 must exist");
        assertTrue(elephantVideo.exists(), "elephant.mp4 must exist");
        assertTrue(eagleVideo.exists(), "eagle.mp4 must exist");
        assertTrue(horseVideo.exists(), "horse.mp4 must exist");

        // Check embedded voice audio files
        assertTrue(new File(baseDir + "assets/videos/lion/voice.wav").exists());
        assertTrue(new File(baseDir + "assets/videos/elephant/voice.wav").exists());
        assertTrue(new File(baseDir + "assets/videos/eagle/voice.wav").exists());
        assertTrue(new File(baseDir + "assets/videos/horse/voice.wav").exists());

        // Check soundtrack and gameplay SFX
        assertTrue(new File(baseDir + "audio/music/menu_music.wav").exists());
        assertTrue(new File(baseDir + "audio/music/game_music.wav").exists());
        assertTrue(new File(baseDir + "audio/music/intro_music.wav").exists());
        assertTrue(new File(baseDir + "audio/sfx/dice_roll.wav").exists());
        assertTrue(new File(baseDir + "audio/sfx/button_click.wav").exists());
    }
}
