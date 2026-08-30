package com.hiddenpower.ludo.power;

import com.badlogic.gdx.files.FileHandle;
import com.hiddenpower.ludo.model.PowerCategory;
import com.hiddenpower.ludo.model.TimingWindow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link PowerLoader}.
 *
 * Tests cover:
 * - Valid file loading
 * - Missing file handling
 * - Malformed JSON handling
 * - Invalid field validation
 * - Mixed valid/invalid definitions in same file
 */
class PowerLoaderTest {

    private PowerLoader loader;

    @BeforeEach
    void setUp() {
        loader = new PowerLoader();
    }

    @Test
    void loadFromFile_validSingleDefinition_returnsDefinition() {
        String json = """
                [
                  {
                    "name": "Teleport",
                    "category": "MOVEMENT",
                    "timing_window": "instead_of_move",
                    "target_rules": {
                      "target_type": "OWN_PIECE",
                      "filter": {
                        "type": "PIECE_ON_LOCATION",
                        "location": "SHARED_PATH"
                      }
                    },
                    "eligibility_rules": {
                      "operator": "AND",
                      "conditions": [
                        { "type": "PLAYER_HAS_PIECE", "location": "SHARED_PATH", "exclude": "HOME_LANE" },
                        { "type": "NOT_LAST_REMAINING_PIECE" }
                      ]
                    },
                    "effect": {
                      "actions": [
                        {
                          "type": "MOVE_TO",
                          "target": "SELF",
                          "destination": "ANY_UNOCCUPIED_SAFE_CELL"
                        }
                      ]
                    },
                    "duration": 0,
                    "usage_limit": 1,
                    "reveal_behavior": {
                      "show_name": true,
                      "show_icon": true,
                      "animation_duration_seconds": 3.0
                    }
                  }
                ]
                """;

        FileHandle fileHandle = mockFileHandle(json, true);
        LoadResult result = loader.loadFromFile(fileHandle);

        assertFalse(result.isFileError());
        assertEquals(1, result.getValidDefinitions().size());
        assertTrue(result.getErrors().isEmpty());

        PowerDefinition def = result.getValidDefinitions().get(0);
        assertEquals("Teleport", def.getName());
        assertEquals(PowerCategory.MOVEMENT, def.getCategory());
        assertEquals(TimingWindow.INSTEAD_OF_MOVE, def.getTimingWindow());
        assertEquals(0, def.getDuration());
        assertEquals(1, def.getUsageLimit());
        assertTrue(def.getRevealBehavior().isShowName());
        assertTrue(def.getRevealBehavior().isShowIcon());
        assertEquals(3.0f, def.getRevealBehavior().getAnimationDurationSeconds(), 0.01f);
    }

    @Test
    void loadFromFile_missingFile_returnsFileError() {
        FileHandle fileHandle = Mockito.mock(FileHandle.class);
        when(fileHandle.exists()).thenReturn(false);
        when(fileHandle.path()).thenReturn("assets/powers.json");

        LoadResult result = loader.loadFromFile(fileHandle);

        assertTrue(result.isFileError());
        assertNotNull(result.getFileErrorMessage());
        assertTrue(result.getFileErrorMessage().contains("not found"));
        assertTrue(result.getFileErrorMessage().contains("assets/powers.json"));
        assertTrue(result.getValidDefinitions().isEmpty());
    }

    @Test
    void loadFromFile_nullFileHandle_returnsFileError() {
        LoadResult result = loader.loadFromFile(null);

        assertTrue(result.isFileError());
        assertNotNull(result.getFileErrorMessage());
        assertTrue(result.getFileErrorMessage().contains("null"));
    }

    @Test
    void loadFromFile_malformedJson_returnsParseError() {
        String malformed = "{ this is not valid json [[[";
        FileHandle fileHandle = mockFileHandle(malformed, true);

        LoadResult result = loader.loadFromFile(fileHandle);

        assertTrue(result.isFileError());
        assertNotNull(result.getFileErrorMessage());
        assertTrue(result.getFileErrorMessage().contains("Malformed JSON"));
    }

    @Test
    void loadFromFile_emptyFile_returnsFileError() {
        FileHandle fileHandle = mockFileHandle("", true);

        LoadResult result = loader.loadFromFile(fileHandle);

        assertTrue(result.isFileError());
        assertNotNull(result.getFileErrorMessage());
        assertTrue(result.getFileErrorMessage().contains("empty"));
    }

    @Test
    void loadFromFile_invalidCategory_returnsFieldError() {
        String json = """
                [
                  {
                    "name": "BadPower",
                    "category": "INVALID_CATEGORY",
                    "timing_window": "before_roll",
                    "target_rules": { "target_type": "OWN_PIECE" },
                    "eligibility_rules": { "type": "PLAYER_HAS_PIECE", "location": "SHARED_PATH" },
                    "effect": { "actions": [{ "type": "PROTECT", "target": "SELF" }] },
                    "duration": 0,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 3.0 }
                  }
                ]
                """;

        FileHandle fileHandle = mockFileHandle(json, true);
        LoadResult result = loader.loadFromFile(fileHandle);

        assertFalse(result.isFileError());
        assertTrue(result.getValidDefinitions().isEmpty());
        assertEquals(1, result.getErrors().size());
        assertTrue(result.getErrors().get(0).contains("BadPower"));
        assertTrue(result.getErrors().get(0).contains("category"));
    }

    @Test
    void loadFromFile_invalidTimingWindow_returnsFieldError() {
        String json = """
                [
                  {
                    "name": "BadTiming",
                    "category": "ATTACK",
                    "timing_window": "during_movement",
                    "target_rules": { "target_type": "OPPONENT_PIECE" },
                    "eligibility_rules": { "type": "OPPONENT_HAS_PIECE", "location": "SHARED_PATH" },
                    "effect": { "actions": [{ "type": "SEND_HOME", "target": "OPPONENT" }] },
                    "duration": 0,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 2.0 }
                  }
                ]
                """;

        FileHandle fileHandle = mockFileHandle(json, true);
        LoadResult result = loader.loadFromFile(fileHandle);

        assertFalse(result.isFileError());
        assertTrue(result.getValidDefinitions().isEmpty());
        assertEquals(1, result.getErrors().size());
        assertTrue(result.getErrors().get(0).contains("BadTiming"));
        assertTrue(result.getErrors().get(0).contains("timing_window"));
    }

    @Test
    void loadFromFile_missingRequiredName_returnsValidationError() {
        String json = """
                [
                  {
                    "category": "DEFENSE",
                    "timing_window": "before_roll",
                    "target_rules": { "target_type": "OWN_PIECE" },
                    "eligibility_rules": { "type": "PLAYER_HAS_PIECE", "location": "SHARED_PATH" },
                    "effect": { "actions": [{ "type": "PROTECT", "target": "SELF" }] },
                    "duration": 2,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 2.5 }
                  }
                ]
                """;

        FileHandle fileHandle = mockFileHandle(json, true);
        LoadResult result = loader.loadFromFile(fileHandle);

        assertFalse(result.isFileError());
        assertTrue(result.getValidDefinitions().isEmpty());
        assertEquals(1, result.getErrors().size());
        assertTrue(result.getErrors().get(0).contains("name"));
    }

    @Test
    void loadFromFile_negativeUsageLimit_returnsValidationError() {
        String json = """
                [
                  {
                    "name": "NegativeLimit",
                    "category": "ATTACK",
                    "timing_window": "after_roll",
                    "target_rules": { "target_type": "OPPONENT_PIECE" },
                    "eligibility_rules": { "type": "OPPONENT_HAS_PIECE", "location": "SHARED_PATH" },
                    "effect": { "actions": [{ "type": "SEND_HOME", "target": "OPPONENT" }] },
                    "duration": 0,
                    "usage_limit": -1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 2.0 }
                  }
                ]
                """;

        FileHandle fileHandle = mockFileHandle(json, true);
        LoadResult result = loader.loadFromFile(fileHandle);

        assertFalse(result.isFileError());
        assertTrue(result.getValidDefinitions().isEmpty());
        assertEquals(1, result.getErrors().size());
        assertTrue(result.getErrors().get(0).contains("usage_limit"));
    }

    @Test
    void loadFromFile_negativeDuration_returnsValidationError() {
        String json = """
                [
                  {
                    "name": "NegativeDuration",
                    "category": "DEFENSE",
                    "timing_window": "before_roll",
                    "target_rules": { "target_type": "OWN_PIECE" },
                    "eligibility_rules": { "type": "PLAYER_HAS_PIECE", "location": "SHARED_PATH" },
                    "effect": { "actions": [{ "type": "PROTECT", "target": "SELF" }] },
                    "duration": -3,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 2.0 }
                  }
                ]
                """;

        FileHandle fileHandle = mockFileHandle(json, true);
        LoadResult result = loader.loadFromFile(fileHandle);

        assertFalse(result.isFileError());
        assertTrue(result.getValidDefinitions().isEmpty());
        assertEquals(1, result.getErrors().size());
        assertTrue(result.getErrors().get(0).contains("duration"));
    }

    @Test
    void loadFromFile_mixedValidAndInvalid_loadsValidRejectsInvalid() {
        String json = """
                [
                  {
                    "name": "ValidPower",
                    "category": "DEFENSE",
                    "timing_window": "before_roll",
                    "target_rules": { "target_type": "OWN_PIECE" },
                    "eligibility_rules": { "type": "PLAYER_HAS_PIECE", "location": "SHARED_PATH" },
                    "effect": { "actions": [{ "type": "PROTECT", "target": "SELF" }] },
                    "duration": 2,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 2.5 }
                  },
                  {
                    "name": "InvalidPower",
                    "category": "BOGUS",
                    "timing_window": "before_roll",
                    "target_rules": { "target_type": "OWN_PIECE" },
                    "eligibility_rules": { "type": "PLAYER_HAS_PIECE", "location": "SHARED_PATH" },
                    "effect": { "actions": [{ "type": "PROTECT", "target": "SELF" }] },
                    "duration": 0,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 2.0 }
                  }
                ]
                """;

        FileHandle fileHandle = mockFileHandle(json, true);
        LoadResult result = loader.loadFromFile(fileHandle);

        assertFalse(result.isFileError());
        assertEquals(1, result.getValidDefinitions().size());
        assertEquals("ValidPower", result.getValidDefinitions().get(0).getName());
        assertEquals(1, result.getErrors().size());
        assertTrue(result.getErrors().get(0).contains("InvalidPower"));
    }

    @Test
    void loadFromFile_compoundEligibilityRules_parsedCorrectly() {
        String json = """
                [
                  {
                    "name": "CompoundPower",
                    "category": "MOVEMENT",
                    "timing_window": "instead_of_move",
                    "target_rules": { "target_type": "OWN_PIECE" },
                    "eligibility_rules": {
                      "operator": "AND",
                      "conditions": [
                        { "type": "PLAYER_HAS_PIECE", "location": "SHARED_PATH", "exclude": "HOME_LANE" },
                        { "type": "NOT_LAST_REMAINING_PIECE" }
                      ]
                    },
                    "effect": { "actions": [{ "type": "MOVE_TO", "target": "SELF", "destination": "ANY_UNOCCUPIED_SAFE_CELL" }] },
                    "duration": 0,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 3.0 }
                  }
                ]
                """;

        FileHandle fileHandle = mockFileHandle(json, true);
        LoadResult result = loader.loadFromFile(fileHandle);

        assertFalse(result.isFileError());
        assertEquals(1, result.getValidDefinitions().size());
        PowerDefinition def = result.getValidDefinitions().get(0);
        assertNotNull(def.getEligibilityRules());
        assertNotNull(def.getEligibilityRules().getRoot());
        assertInstanceOf(CompoundCondition.class, def.getEligibilityRules().getRoot());

        CompoundCondition compound = (CompoundCondition) def.getEligibilityRules().getRoot();
        assertEquals(com.hiddenpower.ludo.model.LogicalOperator.AND, compound.getOperator());
        assertEquals(2, compound.getChildren().size());
    }

    @Test
    void loadFromFile_multipleActions_parsedCorrectly() {
        String json = """
                [
                  {
                    "name": "MultiAction",
                    "category": "ATTACK",
                    "timing_window": "after_roll",
                    "target_rules": { "target_type": "OPPONENT_PIECE" },
                    "eligibility_rules": { "type": "OPPONENT_HAS_PIECE", "location": "SHARED_PATH" },
                    "effect": {
                      "actions": [
                        { "type": "PULL", "target": "OPPONENT", "value": 3 },
                        { "type": "SEND_HOME", "target": "OPPONENT" }
                      ]
                    },
                    "duration": 0,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": false, "animation_duration_seconds": 2.0 }
                  }
                ]
                """;

        FileHandle fileHandle = mockFileHandle(json, true);
        LoadResult result = loader.loadFromFile(fileHandle);

        assertFalse(result.isFileError());
        assertEquals(1, result.getValidDefinitions().size());
        PowerDefinition def = result.getValidDefinitions().get(0);
        assertEquals(2, def.getEffect().getActions().size());
        assertEquals("PULL", def.getEffect().getActions().get(0).getType());
        assertEquals("SEND_HOME", def.getEffect().getActions().get(1).getType());
    }

    @Test
    void loadFromFile_missingEffect_returnsValidationError() {
        String json = """
                [
                  {
                    "name": "NoEffect",
                    "category": "UTILITY",
                    "timing_window": "after_roll",
                    "target_rules": { "target_type": "NONE" },
                    "eligibility_rules": { "type": "DICE_ROLLED" },
                    "duration": 0,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 2.0 }
                  }
                ]
                """;

        FileHandle fileHandle = mockFileHandle(json, true);
        LoadResult result = loader.loadFromFile(fileHandle);

        assertFalse(result.isFileError());
        assertTrue(result.getValidDefinitions().isEmpty());
        assertEquals(1, result.getErrors().size());
        assertTrue(result.getErrors().get(0).contains("effect"));
    }

    // ========== Helper ==========

    private FileHandle mockFileHandle(String content, boolean exists) {
        FileHandle fileHandle = Mockito.mock(FileHandle.class);
        when(fileHandle.exists()).thenReturn(exists);
        when(fileHandle.readString()).thenReturn(content);
        when(fileHandle.path()).thenReturn("test/powers.json");
        return fileHandle;
    }
}
