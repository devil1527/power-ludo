package com.hiddenpower.ludo.integration;

import com.badlogic.gdx.files.FileHandle;
import com.hiddenpower.ludo.model.*;
import com.hiddenpower.ludo.power.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Integration tests that load the actual powers.json file using PowerLoader
 * and verify that all 8 powers are correctly defined using ONLY the generic
 * condition/effect system — no power-specific Java classes exist.
 *
 * Validates: Requirements 13.1, 13.2, 13.3, 13.4, 13.5, 13.6, 13.7
 */
class PowerJsonIntegrationTest {

    private PowerLoader loader;
    private LoadResult loadResult;
    private List<PowerDefinition> powers;
    private EligibilityEvaluator evaluator;

    @BeforeEach
    void setUp() throws IOException {
        loader = new PowerLoader();
        evaluator = new EligibilityEvaluator();

        // Load the actual powers.json from resources
        Path resourcePath = Path.of("src/main/resources/powers.json");
        String content = Files.readString(resourcePath);

        FileHandle fileHandle = Mockito.mock(FileHandle.class);
        when(fileHandle.exists()).thenReturn(true);
        when(fileHandle.readString()).thenReturn(content);
        when(fileHandle.path()).thenReturn("src/main/resources/powers.json");

        loadResult = loader.loadFromFile(fileHandle);
        powers = loadResult.getValidDefinitions();
    }

    // ========== Task 12.5.1: Verify 8 powers loaded with 0 errors ==========

    @Test
    void loadPowersJson_loadsSuccessfully_noFileError() {
        assertFalse(loadResult.isFileError(),
                "powers.json should load without file errors, got: " + loadResult.getFileErrorMessage());
    }

    @Test
    void loadPowersJson_returns8ValidDefinitions() {
        assertEquals(8, powers.size(),
                "Expected exactly 8 valid power definitions");
    }

    @Test
    void loadPowersJson_producesZeroErrors() {
        assertTrue(loadResult.getErrors().isEmpty(),
                "Expected 0 validation errors, got: " + loadResult.getErrors());
    }

    // ========== Task 12.5.2: Verify each power has correct name, category, timing_window ==========

    @Test
    void teleport_hasCorrectMetadata() {
        PowerDefinition teleport = findPower("Teleport");
        assertEquals(PowerCategory.MOVEMENT, teleport.getCategory());
        assertEquals(TimingWindow.INSTEAD_OF_MOVE, teleport.getTimingWindow());
        assertEquals(0, teleport.getDuration());
        assertEquals(1, teleport.getUsageLimit());
        assertEquals(TargetType.OWN_PIECE, teleport.getTargetRules().getTargetType());
    }

    @Test
    void shield_hasCorrectMetadata() {
        PowerDefinition shield = findPower("Shield");
        assertEquals(PowerCategory.DEFENSE, shield.getCategory());
        assertEquals(TimingWindow.BEFORE_ROLL, shield.getTimingWindow());
        assertEquals(2, shield.getDuration());
        assertEquals(1, shield.getUsageLimit());
        assertEquals(TargetType.OWN_PIECE, shield.getTargetRules().getTargetType());
    }

    @Test
    void magnet_hasCorrectMetadata() {
        PowerDefinition magnet = findPower("Magnet");
        assertEquals(PowerCategory.ATTACK, magnet.getCategory());
        assertEquals(TimingWindow.AFTER_ROLL, magnet.getTimingWindow());
        assertEquals(0, magnet.getDuration());
        assertEquals(1, magnet.getUsageLimit());
        assertEquals(TargetType.OWN_PIECE, magnet.getTargetRules().getTargetType());
    }

    @Test
    void doubleMove_hasCorrectMetadata() {
        PowerDefinition doubleMove = findPower("Double_Move");
        assertEquals(PowerCategory.MOVEMENT, doubleMove.getCategory());
        assertEquals(TimingWindow.AFTER_ROLL, doubleMove.getTimingWindow());
        assertEquals(0, doubleMove.getDuration());
        assertEquals(1, doubleMove.getUsageLimit());
        assertEquals(TargetType.OWN_PIECE, doubleMove.getTargetRules().getTargetType());
    }

    @Test
    void blast_hasCorrectMetadata() {
        PowerDefinition blast = findPower("Blast");
        assertEquals(PowerCategory.ATTACK, blast.getCategory());
        assertEquals(TimingWindow.AFTER_ROLL, blast.getTimingWindow());
        assertEquals(0, blast.getDuration());
        assertEquals(1, blast.getUsageLimit());
        assertEquals(TargetType.OPPONENT_PIECE, blast.getTargetRules().getTargetType());
    }

    @Test
    void ghost_hasCorrectMetadata() {
        PowerDefinition ghost = findPower("Ghost");
        assertEquals(PowerCategory.DEFENSE, ghost.getCategory());
        assertEquals(TimingWindow.BEFORE_ROLL, ghost.getTimingWindow());
        assertEquals(3, ghost.getDuration());
        assertEquals(1, ghost.getUsageLimit());
        assertEquals(TargetType.OWN_PIECE, ghost.getTargetRules().getTargetType());
    }

    @Test
    void diceSwap_hasCorrectMetadata() {
        PowerDefinition diceSwap = findPower("Dice_Swap");
        assertEquals(PowerCategory.UTILITY, diceSwap.getCategory());
        assertEquals(TimingWindow.AFTER_ROLL, diceSwap.getTimingWindow());
        assertEquals(0, diceSwap.getDuration());
        assertEquals(1, diceSwap.getUsageLimit());
        assertEquals(TargetType.NONE, diceSwap.getTargetRules().getTargetType());
    }

    @Test
    void reverse_hasCorrectMetadata() {
        PowerDefinition reverse = findPower("Reverse");
        assertEquals(PowerCategory.CONTROL, reverse.getCategory());
        assertEquals(TimingWindow.INSTEAD_OF_MOVE, reverse.getTimingWindow());
        assertEquals(0, reverse.getDuration());
        assertEquals(1, reverse.getUsageLimit());
        assertEquals(TargetType.OPPONENT_PIECE, reverse.getTargetRules().getTargetType());
    }

    // ========== Task 12.5.3: Eligibility evaluation for Teleport ==========

    @Test
    void teleport_eligible_whenPlayerHasMultiplePiecesOnSharedPath() {
        PowerDefinition teleport = findPower("Teleport");
        GameState state = createGameStateWithPiecesOnSharedPath(2);

        assertTrue(evaluator.isEligible(teleport, state, state.getPlayers().get(0)),
                "Teleport should be eligible when player has 2+ pieces on shared path");
    }

    @Test
    void teleport_notEligible_whenPlayerHasOnlyOnePieceOnSharedPath() {
        PowerDefinition teleport = findPower("Teleport");
        GameState state = createGameStateWithPiecesOnSharedPath(1);

        assertFalse(evaluator.isEligible(teleport, state, state.getPlayers().get(0)),
                "Teleport should NOT be eligible when player has only 1 piece on shared path (NOT_LAST_REMAINING_PIECE)");
    }

    @Test
    void teleport_notEligible_whenAllPiecesInStartingArea() {
        PowerDefinition teleport = findPower("Teleport");
        GameState state = createDefaultGameState();

        assertFalse(evaluator.isEligible(teleport, state, state.getPlayers().get(0)),
                "Teleport should NOT be eligible when all pieces are in starting area");
    }

    // ========== Task 12.5.4: Eligibility evaluation for Blast ==========

    @Test
    void blast_eligible_whenOpponentHasPieceOnSharedPath() {
        PowerDefinition blast = findPower("Blast");
        GameState state = createGameStateWithOpponentOnSharedPath();

        assertTrue(evaluator.isEligible(blast, state, state.getPlayers().get(0)),
                "Blast should be eligible when opponent has piece on shared path");
    }

    @Test
    void blast_notEligible_whenNoOpponentPiecesOnSharedPath() {
        PowerDefinition blast = findPower("Blast");
        GameState state = createDefaultGameState();

        assertFalse(evaluator.isEligible(blast, state, state.getPlayers().get(0)),
                "Blast should NOT be eligible when no opponent pieces are on shared path");
    }

    // ========== Task 12.5.5: No power-specific Java class exists ==========

    @Test
    void noPowerSpecificJavaClassExists() {
        // Verify that no Java file exists named after any specific power
        String[] powerNames = {"Teleport", "Shield", "Magnet", "DoubleMove", "Blast",
                "Ghost", "DiceSwap", "Reverse"};

        Path sourceRoot = Path.of("src/main/java/com/hiddenpower/ludo");

        for (String name : powerNames) {
            // Check for files like TeleportEligibility.java, TeleportEffect.java, etc.
            String[] patterns = {
                    name + "Eligibility.java",
                    name + "Effect.java",
                    name + "Handler.java",
                    name + "Power.java",
                    name + "Condition.java"
            };

            for (String pattern : patterns) {
                File file = sourceRoot.resolve(pattern).toFile();
                assertFalse(file.exists(),
                        "Power-specific class should NOT exist: " + pattern +
                                ". All powers must be handled generically.");
            }
        }
    }

    @Test
    void allPowersHaveGenericEligibilityRules() {
        for (PowerDefinition power : powers) {
            assertNotNull(power.getEligibilityRules(),
                    power.getName() + " should have eligibility rules defined in JSON");
            assertNotNull(power.getEligibilityRules().getRoot(),
                    power.getName() + " should have a condition tree root");
        }
    }

    @Test
    void allPowersHaveGenericEffectDefinitions() {
        for (PowerDefinition power : powers) {
            assertNotNull(power.getEffect(),
                    power.getName() + " should have an effect defined in JSON");
            assertFalse(power.getEffect().getActions().isEmpty(),
                    power.getName() + " should have at least one effect action");
        }
    }

    @Test
    void allPowersHaveRevealBehavior() {
        for (PowerDefinition power : powers) {
            assertNotNull(power.getRevealBehavior(),
                    power.getName() + " should have reveal behavior");
            assertTrue(power.getRevealBehavior().getAnimationDurationSeconds() > 0,
                    power.getName() + " should have positive animation duration");
        }
    }

    // ========== Verify effect action types ==========

    @Test
    void teleport_effectActionIsMoveToWithSafeCell() {
        PowerDefinition teleport = findPower("Teleport");
        EffectAction action = teleport.getEffect().getActions().get(0);
        assertEquals("MOVE_TO", action.getType());
        assertEquals("SELF", action.getTarget());
        assertEquals("ANY_UNOCCUPIED_SAFE_CELL", action.getParams().get("destination"));
    }

    @Test
    void shield_effectActionIsProtectWithShield() {
        PowerDefinition shield = findPower("Shield");
        EffectAction action = shield.getEffect().getActions().get(0);
        assertEquals("PROTECT", action.getType());
        assertEquals("SELF", action.getTarget());
        assertEquals(true, action.getParams().get("shield"));
    }

    @Test
    void magnet_effectActionIsPullWith3Cells() {
        PowerDefinition magnet = findPower("Magnet");
        EffectAction action = magnet.getEffect().getActions().get(0);
        assertEquals("PULL", action.getType());
        assertEquals("OPPONENT", action.getTarget());
        assertEquals(3, action.getParams().get("cells"));
    }

    @Test
    void blast_effectActionIsSendHome() {
        PowerDefinition blast = findPower("Blast");
        EffectAction action = blast.getEffect().getActions().get(0);
        assertEquals("SEND_HOME", action.getType());
        assertEquals("OPPONENT", action.getTarget());
    }

    @Test
    void ghost_effectActionIsProtectWithGhost() {
        PowerDefinition ghost = findPower("Ghost");
        EffectAction action = ghost.getEffect().getActions().get(0);
        assertEquals("PROTECT", action.getType());
        assertEquals("SELF", action.getTarget());
        assertEquals(true, action.getParams().get("ghost"));
    }

    @Test
    void diceSwap_effectActionIsReroll() {
        PowerDefinition diceSwap = findPower("Dice_Swap");
        EffectAction action = diceSwap.getEffect().getActions().get(0);
        assertEquals("REROLL", action.getType());
        assertEquals("NONE", action.getTarget());
    }

    @Test
    void reverse_effectActionIsPushBackWith5Cells() {
        PowerDefinition reverse = findPower("Reverse");
        EffectAction action = reverse.getEffect().getActions().get(0);
        assertEquals("PUSH_BACK", action.getType());
        assertEquals("OPPONENT", action.getTarget());
        assertEquals(5, action.getParams().get("cells"));
    }

    @Test
    void doubleMove_effectActionIsMoveToForwardByDice() {
        PowerDefinition doubleMove = findPower("Double_Move");
        EffectAction action = doubleMove.getEffect().getActions().get(0);
        assertEquals("MOVE_TO", action.getType());
        assertEquals("SELF", action.getTarget());
        assertEquals("FORWARD_BY_DICE", action.getParams().get("destination"));
    }

    // ========== Helpers ==========

    private PowerDefinition findPower(String name) {
        return powers.stream()
                .filter(p -> name.equals(p.getName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Power '" + name + "' not found in loaded definitions"));
    }

    /**
     * Creates a default game state where all pieces are in the starting area.
     */
    private GameState createDefaultGameState() {
        Board board = new Board();
        Player red = new Player(PlayerColor.RED);
        Player blue = new Player(PlayerColor.BLUE);
        return new GameState(board, List.of(red, blue));
    }

    /**
     * Creates a game state where the first player (RED) has the specified number
     * of pieces on the shared path. Remaining pieces stay in starting area.
     */
    private GameState createGameStateWithPiecesOnSharedPath(int count) {
        Board board = new Board();
        Player red = new Player(PlayerColor.RED);
        Player blue = new Player(PlayerColor.BLUE);

        for (int i = 0; i < count && i < 4; i++) {
            red.getPieces()[i].setLocation(new PieceLocation(LocationType.SHARED_PATH, i * 5));
        }

        return new GameState(board, List.of(red, blue));
    }

    /**
     * Creates a game state where an opponent (BLUE) has a piece on the shared path.
     */
    private GameState createGameStateWithOpponentOnSharedPath() {
        Board board = new Board();
        Player red = new Player(PlayerColor.RED);
        Player blue = new Player(PlayerColor.BLUE);

        // Put an opponent piece on the shared path
        blue.getPieces()[0].setLocation(new PieceLocation(LocationType.SHARED_PATH, 20));

        return new GameState(board, List.of(red, blue));
    }
}
