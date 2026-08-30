package com.hiddenpower.ludo.power;

import com.badlogic.gdx.files.FileHandle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link PowerStartupValidator}.
 *
 * <p>Tests cover:
 * <ul>
 *   <li>File missing → startup blocked</li>
 *   <li>File unreadable → startup blocked</li>
 *   <li>No valid definitions → startup blocked</li>
 *   <li>Valid definitions present → startup allowed</li>
 *   <li>Partial-file loading: invalid definitions rejected with field name, valid continue</li>
 * </ul>
 */
class PowerStartupValidatorTest {

    private PowerStartupValidator startupValidator;
    private PowerLoader loader;

    @BeforeEach
    void setUp() {
        startupValidator = new PowerStartupValidator();
        loader = new PowerLoader();
    }

    // ========== Task 6.5: Startup Validation ==========

    @Test
    void validate_fileMissing_throwsStartupException() {
        FileHandle fileHandle = Mockito.mock(FileHandle.class);
        when(fileHandle.exists()).thenReturn(false);
        when(fileHandle.path()).thenReturn("assets/powers.json");

        LoadResult result = loader.loadFromFile(fileHandle);

        PowerStartupException ex = assertThrows(PowerStartupException.class,
                () -> startupValidator.validate(result));
        assertTrue(ex.getMessage().contains("Cannot start game"));
        assertTrue(ex.getMessage().contains("not found"));
    }

    @Test
    void validate_fileUnreadable_throwsStartupException() {
        FileHandle fileHandle = Mockito.mock(FileHandle.class);
        when(fileHandle.exists()).thenReturn(true);
        when(fileHandle.readString()).thenThrow(new RuntimeException("Permission denied"));
        when(fileHandle.path()).thenReturn("assets/powers.json");

        LoadResult result = loader.loadFromFile(fileHandle);

        PowerStartupException ex = assertThrows(PowerStartupException.class,
                () -> startupValidator.validate(result));
        assertTrue(ex.getMessage().contains("Cannot start game"));
    }

    @Test
    void validate_noValidDefinitions_throwsStartupException() {
        // All definitions are invalid
        String json = """
                [
                  {
                    "name": "BadPower1",
                    "category": "INVALID",
                    "timing_window": "before_roll",
                    "target_rules": { "target_type": "OWN_PIECE" },
                    "eligibility_rules": { "type": "PLAYER_HAS_PIECE", "location": "SHARED_PATH" },
                    "effect": { "actions": [{ "type": "PROTECT", "target": "SELF" }] },
                    "duration": 0,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 2.0 }
                  },
                  {
                    "name": "BadPower2",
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

        FileHandle fileHandle = mockFileHandle(json);
        LoadResult result = loader.loadFromFile(fileHandle);

        PowerStartupException ex = assertThrows(PowerStartupException.class,
                () -> startupValidator.validate(result));
        assertTrue(ex.getMessage().contains("Cannot start game"));
        assertTrue(ex.getMessage().contains("no valid power definitions"));
    }

    @Test
    void validate_validDefinitionsPresent_doesNotThrow() {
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
                  }
                ]
                """;

        FileHandle fileHandle = mockFileHandle(json);
        LoadResult result = loader.loadFromFile(fileHandle);

        assertDoesNotThrow(() -> startupValidator.validate(result));
    }

    @Test
    void validate_nullResult_throwsStartupException() {
        PowerStartupException ex = assertThrows(PowerStartupException.class,
                () -> startupValidator.validate(null));
        assertNotNull(ex.getMessage());
    }

    // ========== Task 6.4: Partial-file loading ==========

    @Test
    void partialLoading_invalidDefinitionsRejected_withFieldNameAndReason() {
        // Mix of valid and multiple invalid definitions with different issues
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
                    "name": "MissingCategory",
                    "timing_window": "after_roll",
                    "target_rules": { "target_type": "OPPONENT_PIECE" },
                    "eligibility_rules": { "type": "OPPONENT_HAS_PIECE", "location": "SHARED_PATH" },
                    "effect": { "actions": [{ "type": "SEND_HOME", "target": "OPPONENT" }] },
                    "duration": 0,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 2.0 }
                  },
                  {
                    "name": "NegativeDuration",
                    "category": "ATTACK",
                    "timing_window": "after_roll",
                    "target_rules": { "target_type": "OPPONENT_PIECE" },
                    "eligibility_rules": { "type": "OPPONENT_HAS_PIECE", "location": "SHARED_PATH" },
                    "effect": { "actions": [{ "type": "SEND_HOME", "target": "OPPONENT" }] },
                    "duration": -5,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 2.0 }
                  },
                  {
                    "name": "ValidPower2",
                    "category": "MOVEMENT",
                    "timing_window": "instead_of_move",
                    "target_rules": { "target_type": "OWN_PIECE" },
                    "eligibility_rules": { "type": "PLAYER_HAS_PIECE", "location": "SHARED_PATH" },
                    "effect": { "actions": [{ "type": "MOVE_TO", "target": "SELF", "destination": "ANY_UNOCCUPIED_SAFE_CELL" }] },
                    "duration": 0,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 3.0 }
                  }
                ]
                """;

        FileHandle fileHandle = mockFileHandle(json);
        LoadResult result = loader.loadFromFile(fileHandle);

        // Valid definitions continue loading
        assertFalse(result.isFileError());
        assertEquals(2, result.getValidDefinitions().size());
        assertEquals("ValidPower", result.getValidDefinitions().get(0).getName());
        assertEquals("ValidPower2", result.getValidDefinitions().get(1).getName());

        // Invalid definitions rejected with field name and reason
        assertEquals(2, result.getErrors().size());

        // First error: missing category field
        String error1 = result.getErrors().get(0);
        assertTrue(error1.contains("MissingCategory"), "Error should mention power name");
        assertTrue(error1.contains("category"), "Error should mention field name 'category'");

        // Second error: negative duration
        String error2 = result.getErrors().get(1);
        assertTrue(error2.contains("NegativeDuration"), "Error should mention power name");
        assertTrue(error2.contains("duration"), "Error should mention field name 'duration'");
    }

    @Test
    void partialLoading_validDefinitionsContinueLoading_afterInvalidOne() {
        String json = """
                [
                  {
                    "name": "InvalidFirst",
                    "category": "WRONG",
                    "timing_window": "before_roll",
                    "target_rules": { "target_type": "OWN_PIECE" },
                    "eligibility_rules": { "type": "PLAYER_HAS_PIECE", "location": "SHARED_PATH" },
                    "effect": { "actions": [{ "type": "PROTECT", "target": "SELF" }] },
                    "duration": 0,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 2.0 }
                  },
                  {
                    "name": "ValidAfter",
                    "category": "UTILITY",
                    "timing_window": "after_roll",
                    "target_rules": { "target_type": "NONE" },
                    "eligibility_rules": { "type": "DICE_ROLLED" },
                    "effect": { "actions": [{ "type": "REROLL", "target": "NONE" }] },
                    "duration": 0,
                    "usage_limit": 1,
                    "reveal_behavior": { "show_name": true, "show_icon": true, "animation_duration_seconds": 2.0 }
                  }
                ]
                """;

        FileHandle fileHandle = mockFileHandle(json);
        LoadResult result = loader.loadFromFile(fileHandle);

        assertFalse(result.isFileError());
        assertEquals(1, result.getValidDefinitions().size());
        assertEquals("ValidAfter", result.getValidDefinitions().get(0).getName());
        assertEquals(1, result.getErrors().size());
        assertTrue(result.getErrors().get(0).contains("InvalidFirst"));
    }

    // ========== Helper ==========

    private FileHandle mockFileHandle(String content) {
        FileHandle fileHandle = Mockito.mock(FileHandle.class);
        when(fileHandle.exists()).thenReturn(true);
        when(fileHandle.readString()).thenReturn(content);
        when(fileHandle.path()).thenReturn("test/powers.json");
        return fileHandle;
    }
}
