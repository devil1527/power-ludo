package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.LogicalOperator;
import com.hiddenpower.ludo.model.PowerCategory;
import com.hiddenpower.ludo.model.TargetType;
import com.hiddenpower.ludo.model.TimingWindow;

import java.util.HashMap;
import java.util.Map;

/**
 * Provides bidirectional mapping between JSON string representations and Java enums
 * used in power definitions.
 *
 * <p>JSON uses lowercase/snake_case strings (e.g., "before_roll", "instead_of_move").
 * Java uses standard enum names (e.g., BEFORE_ROLL, INSTEAD_OF_MOVE).
 */
public final class PowerEnumMapper {

    private static final Map<String, TimingWindow> JSON_TO_TIMING_WINDOW = new HashMap<>();
    private static final Map<TimingWindow, String> TIMING_WINDOW_TO_JSON = new HashMap<>();

    private static final Map<String, PowerCategory> JSON_TO_CATEGORY = new HashMap<>();
    private static final Map<PowerCategory, String> CATEGORY_TO_JSON = new HashMap<>();

    private static final Map<String, LogicalOperator> JSON_TO_OPERATOR = new HashMap<>();
    private static final Map<LogicalOperator, String> OPERATOR_TO_JSON = new HashMap<>();

    private static final Map<String, TargetType> JSON_TO_TARGET_TYPE = new HashMap<>();
    private static final Map<TargetType, String> TARGET_TYPE_TO_JSON = new HashMap<>();

    static {
        // TimingWindow: JSON uses lowercase snake_case
        registerTimingWindow("before_roll", TimingWindow.BEFORE_ROLL);
        registerTimingWindow("after_roll", TimingWindow.AFTER_ROLL);
        registerTimingWindow("instead_of_move", TimingWindow.INSTEAD_OF_MOVE);

        // PowerCategory: JSON uses uppercase
        registerCategory("ATTACK", PowerCategory.ATTACK);
        registerCategory("DEFENSE", PowerCategory.DEFENSE);
        registerCategory("MOVEMENT", PowerCategory.MOVEMENT);
        registerCategory("CONTROL", PowerCategory.CONTROL);
        registerCategory("UTILITY", PowerCategory.UTILITY);

        // LogicalOperator: JSON uses uppercase
        registerOperator("AND", LogicalOperator.AND);
        registerOperator("OR", LogicalOperator.OR);
        registerOperator("NOT", LogicalOperator.NOT);

        // TargetType: JSON uses uppercase
        registerTargetType("OWN_PIECE", TargetType.OWN_PIECE);
        registerTargetType("OPPONENT_PIECE", TargetType.OPPONENT_PIECE);
        registerTargetType("NONE", TargetType.NONE);
    }

    private PowerEnumMapper() {
        // utility class
    }

    // ========== TimingWindow ==========

    /**
     * Converts a JSON string to a TimingWindow enum value.
     *
     * @param jsonValue the JSON string (e.g., "before_roll", "after_roll", "instead_of_move")
     * @return the corresponding TimingWindow, or null if not recognized
     */
    public static TimingWindow toTimingWindow(String jsonValue) {
        if (jsonValue == null) return null;
        return JSON_TO_TIMING_WINDOW.get(jsonValue.toLowerCase());
    }

    /**
     * Converts a TimingWindow enum value to its JSON string representation.
     *
     * @param timingWindow the TimingWindow enum value
     * @return the JSON string representation
     */
    public static String fromTimingWindow(TimingWindow timingWindow) {
        if (timingWindow == null) return null;
        return TIMING_WINDOW_TO_JSON.get(timingWindow);
    }

    /**
     * Checks whether the given string is a valid timing window JSON value.
     */
    public static boolean isValidTimingWindow(String jsonValue) {
        if (jsonValue == null) return false;
        return JSON_TO_TIMING_WINDOW.containsKey(jsonValue.toLowerCase());
    }

    // ========== PowerCategory ==========

    /**
     * Converts a JSON string to a PowerCategory enum value.
     *
     * @param jsonValue the JSON string (e.g., "ATTACK", "DEFENSE", "MOVEMENT", "CONTROL", "UTILITY")
     * @return the corresponding PowerCategory, or null if not recognized
     */
    public static PowerCategory toCategory(String jsonValue) {
        if (jsonValue == null) return null;
        return JSON_TO_CATEGORY.get(jsonValue.toUpperCase());
    }

    /**
     * Converts a PowerCategory enum value to its JSON string representation.
     *
     * @param category the PowerCategory enum value
     * @return the JSON string representation
     */
    public static String fromCategory(PowerCategory category) {
        if (category == null) return null;
        return CATEGORY_TO_JSON.get(category);
    }

    /**
     * Checks whether the given string is a valid category JSON value.
     */
    public static boolean isValidCategory(String jsonValue) {
        if (jsonValue == null) return false;
        return JSON_TO_CATEGORY.containsKey(jsonValue.toUpperCase());
    }

    // ========== LogicalOperator ==========

    /**
     * Converts a JSON string to a LogicalOperator enum value.
     *
     * @param jsonValue the JSON string (e.g., "AND", "OR", "NOT")
     * @return the corresponding LogicalOperator, or null if not recognized
     */
    public static LogicalOperator toOperator(String jsonValue) {
        if (jsonValue == null) return null;
        return JSON_TO_OPERATOR.get(jsonValue.toUpperCase());
    }

    /**
     * Converts a LogicalOperator enum value to its JSON string representation.
     *
     * @param operator the LogicalOperator enum value
     * @return the JSON string representation
     */
    public static String fromOperator(LogicalOperator operator) {
        if (operator == null) return null;
        return OPERATOR_TO_JSON.get(operator);
    }

    /**
     * Checks whether the given string is a valid operator JSON value.
     */
    public static boolean isValidOperator(String jsonValue) {
        if (jsonValue == null) return false;
        return JSON_TO_OPERATOR.containsKey(jsonValue.toUpperCase());
    }

    // ========== TargetType ==========

    /**
     * Converts a JSON string to a TargetType enum value.
     *
     * @param jsonValue the JSON string (e.g., "OWN_PIECE", "OPPONENT_PIECE", "NONE")
     * @return the corresponding TargetType, or null if not recognized
     */
    public static TargetType toTargetType(String jsonValue) {
        if (jsonValue == null) return null;
        return JSON_TO_TARGET_TYPE.get(jsonValue.toUpperCase());
    }

    /**
     * Converts a TargetType enum value to its JSON string representation.
     *
     * @param targetType the TargetType enum value
     * @return the JSON string representation
     */
    public static String fromTargetType(TargetType targetType) {
        if (targetType == null) return null;
        return TARGET_TYPE_TO_JSON.get(targetType);
    }

    /**
     * Checks whether the given string is a valid target type JSON value.
     */
    public static boolean isValidTargetType(String jsonValue) {
        if (jsonValue == null) return false;
        return JSON_TO_TARGET_TYPE.containsKey(jsonValue.toUpperCase());
    }

    // ========== Registration Helpers ==========

    private static void registerTimingWindow(String jsonValue, TimingWindow enumValue) {
        JSON_TO_TIMING_WINDOW.put(jsonValue, enumValue);
        TIMING_WINDOW_TO_JSON.put(enumValue, jsonValue);
    }

    private static void registerCategory(String jsonValue, PowerCategory enumValue) {
        JSON_TO_CATEGORY.put(jsonValue, enumValue);
        CATEGORY_TO_JSON.put(enumValue, jsonValue);
    }

    private static void registerOperator(String jsonValue, LogicalOperator enumValue) {
        JSON_TO_OPERATOR.put(jsonValue, enumValue);
        OPERATOR_TO_JSON.put(enumValue, jsonValue);
    }

    private static void registerTargetType(String jsonValue, TargetType enumValue) {
        JSON_TO_TARGET_TYPE.put(jsonValue, enumValue);
        TARGET_TYPE_TO_JSON.put(enumValue, jsonValue);
    }
}
