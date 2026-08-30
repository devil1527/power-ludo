package com.hiddenpower.ludo.power;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.badlogic.gdx.utils.SerializationException;
import com.hiddenpower.ludo.model.LogicalOperator;
import com.hiddenpower.ludo.model.TargetType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads and validates power definitions from a JSON file using LibGDX's Json utility.
 *
 * <p>The loader handles:
 * <ul>
 *   <li>Missing or unreadable files → returns a file-level error</li>
 *   <li>Malformed JSON → returns a parse error with location information</li>
 *   <li>Invalid definitions → collects field-specific errors, continues loading valid ones</li>
 * </ul>
 *
 * <p>Uses {@link PowerEnumMapper} for JSON string ↔ Java enum conversion and
 * {@link PowerValidator} for field-level validation.
 *
 * @see LoadResult
 * @see PowerValidator
 * @see PowerEnumMapper
 */
public class PowerLoader {

    private final PowerValidator validator;

    public PowerLoader() {
        this.validator = new PowerValidator();
    }

    /**
     * Loads power definitions from a JSON file.
     *
     * @param fileHandle the LibGDX FileHandle to the powers.json
     * @return LoadResult containing valid definitions and any errors
     */
    public LoadResult loadFromFile(FileHandle fileHandle) {
        // Check if file exists/readable
        if (fileHandle == null) {
            return LoadResult.fileError("File handle is null");
        }
        if (!fileHandle.exists()) {
            return LoadResult.fileError("Power definition file not found: " + fileHandle.path());
        }

        // Read file content
        String content;
        try {
            content = fileHandle.readString();
        } catch (Exception e) {
            return LoadResult.fileError("Cannot read power definition file: " + fileHandle.path()
                    + " - " + e.getMessage());
        }

        if (content == null || content.trim().isEmpty()) {
            return LoadResult.fileError("Power definition file is empty: " + fileHandle.path());
        }

        // Parse JSON
        JsonValue root;
        try {
            root = new com.badlogic.gdx.utils.JsonReader().parse(content);
        } catch (SerializationException e) {
            return LoadResult.fileError("Malformed JSON in " + fileHandle.path()
                    + ": " + extractParseErrorMessage(e));
        } catch (Exception e) {
            return LoadResult.fileError("Malformed JSON in " + fileHandle.path()
                    + ": " + (e.getMessage() != null ? e.getMessage() : "parse error"));
        }

        if (root == null) {
            return LoadResult.fileError("Malformed JSON in " + fileHandle.path()
                    + ": parsed result is null");
        }

        // Parse and validate each power definition
        List<PowerDefinition> validDefinitions = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        if (root.isArray()) {
            int index = 0;
            for (JsonValue entry = root.child; entry != null; entry = entry.next) {
                parsePowerEntry(entry, index, validDefinitions, errors);
                index++;
            }
        } else if (root.isObject()) {
            // Single definition (treat as a one-element array)
            parsePowerEntry(root, 0, validDefinitions, errors);
        } else {
            return LoadResult.fileError("Malformed JSON in " + fileHandle.path()
                    + ": expected JSON array or object at root");
        }

        return LoadResult.success(validDefinitions, errors);
    }

    /**
     * Creates a configured LibGDX Json instance with custom serializers for
     * the ConditionNode polymorphic hierarchy and power enums.
     *
     * <p>This method is public so it can be reused by other components that need
     * to serialize/deserialize PowerDefinitions consistently.
     */
    public static Json createConfiguredJson() {
        Json json = new Json();
        json.setOutputType(JsonWriter.OutputType.json);
        json.setTypeName("class");

        // Register serializer for ConditionNode hierarchy to handle polymorphism
        json.setSerializer(ConditionNode.class, new Json.Serializer<ConditionNode>() {
            @Override
            @SuppressWarnings("rawtypes")
            public void write(Json json, ConditionNode node, Class knownType) {
                json.writeObjectStart();
                if (node instanceof LeafCondition leaf) {
                    json.writeValue("nodeType", "leaf");
                    json.writeValue("type", leaf.getType());
                    json.writeValue("params", leaf.getParams(), Map.class);
                } else if (node instanceof CompoundCondition compound) {
                    json.writeValue("nodeType", "compound");
                    json.writeValue("operator", compound.getOperator().name());
                    json.writeArrayStart("children");
                    for (ConditionNode child : compound.getChildren()) {
                        write(json, child, ConditionNode.class);
                    }
                    json.writeArrayEnd();
                }
                json.writeObjectEnd();
            }

            @Override
            @SuppressWarnings("rawtypes")
            public ConditionNode read(Json json, JsonValue jsonData, Class type) {
                String nodeType = jsonData.getString("nodeType");
                if ("leaf".equals(nodeType)) {
                    String condType = jsonData.getString("type");
                    Map<String, Object> params = new HashMap<>();
                    JsonValue paramsValue = jsonData.get("params");
                    if (paramsValue != null && paramsValue.isObject()) {
                        for (JsonValue entry = paramsValue.child; entry != null; entry = entry.next) {
                            if (entry.isNumber()) {
                                if (entry.asString().contains(".")) {
                                    params.put(entry.name, entry.asFloat());
                                } else {
                                    params.put(entry.name, entry.asInt());
                                }
                            } else {
                                params.put(entry.name, entry.asString());
                            }
                        }
                    }
                    return new LeafCondition(condType, params);
                } else if ("compound".equals(nodeType)) {
                    LogicalOperator operator = LogicalOperator.valueOf(jsonData.getString("operator"));
                    List<ConditionNode> children = new ArrayList<>();
                    JsonValue childrenValue = jsonData.get("children");
                    if (childrenValue != null) {
                        for (JsonValue child = childrenValue.child; child != null; child = child.next) {
                            children.add(read(json, child, ConditionNode.class));
                        }
                    }
                    return new CompoundCondition(operator, children);
                }
                return null;
            }
        });

        return json;
    }

    // ========== Internal Parsing ==========

    private void parsePowerEntry(JsonValue entry, int index,
                                 List<PowerDefinition> validDefinitions,
                                 List<String> errors) {
        try {
            PowerDefinition definition = parseDefinition(entry);
            String validationError = validator.validate(definition);
            if (validationError != null) {
                String name = entry.has("name") ? entry.getString("name") : "definition[" + index + "]";
                errors.add("Power '" + name + "': " + validationError);
            } else {
                validDefinitions.add(definition);
            }
        } catch (Exception e) {
            String name = "definition[" + index + "]";
            try {
                if (entry.has("name")) {
                    name = entry.getString("name");
                }
            } catch (Exception ignored) {
                // fall back to index-based name
            }
            errors.add("Power '" + name + "': parse error - " + e.getMessage());
        }
    }

    private PowerDefinition parseDefinition(JsonValue jsonValue) {
        PowerDefinition definition = new PowerDefinition();

        // name
        if (jsonValue.has("name")) {
            definition.setName(jsonValue.getString("name"));
        }

        // category (JSON string → enum)
        if (jsonValue.has("category")) {
            String categoryStr = jsonValue.getString("category");
            definition.setCategory(PowerEnumMapper.toCategory(categoryStr));
            if (definition.getCategory() == null) {
                throw new IllegalArgumentException(
                        "Invalid category '" + categoryStr
                                + "', must be one of: ATTACK, DEFENSE, MOVEMENT, CONTROL, UTILITY");
            }
        }

        // timing_window (JSON string → enum)
        if (jsonValue.has("timing_window")) {
            String timingStr = jsonValue.getString("timing_window");
            definition.setTimingWindow(PowerEnumMapper.toTimingWindow(timingStr));
            if (definition.getTimingWindow() == null) {
                throw new IllegalArgumentException(
                        "Invalid timing_window '" + timingStr
                                + "', must be one of: before_roll, after_roll, instead_of_move");
            }
        }

        // target_rules
        if (jsonValue.has("target_rules")) {
            definition.setTargetRules(parseTargetRules(jsonValue.get("target_rules")));
        }

        // eligibility_rules
        if (jsonValue.has("eligibility_rules")) {
            definition.setEligibilityRules(parseEligibilityRules(jsonValue.get("eligibility_rules")));
        }

        // effect
        if (jsonValue.has("effect")) {
            definition.setEffect(parseEffectDefinition(jsonValue.get("effect")));
        }

        // duration
        if (jsonValue.has("duration")) {
            definition.setDuration(jsonValue.getInt("duration"));
        }

        // usage_limit
        if (jsonValue.has("usage_limit")) {
            definition.setUsageLimit(jsonValue.getInt("usage_limit"));
        }

        // reveal_behavior
        if (jsonValue.has("reveal_behavior")) {
            definition.setRevealBehavior(parseRevealBehavior(jsonValue.get("reveal_behavior")));
        }

        return definition;
    }

    private TargetRules parseTargetRules(JsonValue jsonValue) {
        TargetRules rules = new TargetRules();

        if (jsonValue.has("target_type")) {
            String targetTypeStr = jsonValue.getString("target_type");
            TargetType targetType = PowerEnumMapper.toTargetType(targetTypeStr);
            if (targetType == null) {
                throw new IllegalArgumentException(
                        "Invalid target_type '" + targetTypeStr
                                + "', must be one of: OWN_PIECE, OPPONENT_PIECE, NONE");
            }
            rules.setTargetType(targetType);
        }

        if (jsonValue.has("filter")) {
            rules.setFilter(parseConditionNode(jsonValue.get("filter")));
        }

        return rules;
    }

    private EligibilityRules parseEligibilityRules(JsonValue jsonValue) {
        EligibilityRules rules = new EligibilityRules();

        // The eligibility_rules JSON can be either:
        // 1. A condition node directly (has "operator" or "type" field)
        // 2. An object with a "root" field containing the condition node
        if (jsonValue.has("root")) {
            rules.setRoot(parseConditionNode(jsonValue.get("root")));
        } else if (jsonValue.has("operator") || jsonValue.has("type")) {
            // Direct condition node
            rules.setRoot(parseConditionNode(jsonValue));
        }

        return rules;
    }

    private ConditionNode parseConditionNode(JsonValue jsonValue) {
        if (jsonValue == null || jsonValue.isNull()) {
            return null;
        }

        // Check if it's a compound condition (has "operator" field)
        if (jsonValue.has("operator")) {
            return parseCompoundCondition(jsonValue);
        }

        // Check if it has "nodeType" discriminator (serialized format)
        if (jsonValue.has("nodeType")) {
            String nodeType = jsonValue.getString("nodeType");
            if ("compound".equals(nodeType)) {
                return parseCompoundCondition(jsonValue);
            } else if ("leaf".equals(nodeType)) {
                return parseLeafCondition(jsonValue);
            }
        }

        // Otherwise, it's a leaf condition (has "type" field)
        if (jsonValue.has("type")) {
            return parseLeafCondition(jsonValue);
        }

        return null;
    }

    private CompoundCondition parseCompoundCondition(JsonValue jsonValue) {
        String operatorStr = jsonValue.getString("operator");
        LogicalOperator operator = PowerEnumMapper.toOperator(operatorStr);
        if (operator == null) {
            throw new IllegalArgumentException(
                    "Invalid operator '" + operatorStr + "', must be one of: AND, OR, NOT");
        }

        List<ConditionNode> children = new ArrayList<>();
        JsonValue conditionsArray = jsonValue.get("conditions");
        if (conditionsArray == null) {
            conditionsArray = jsonValue.get("children");
        }
        if (conditionsArray != null && conditionsArray.isArray()) {
            for (JsonValue child = conditionsArray.child; child != null; child = child.next) {
                ConditionNode childNode = parseConditionNode(child);
                if (childNode != null) {
                    children.add(childNode);
                }
            }
        }

        return new CompoundCondition(operator, children);
    }

    private LeafCondition parseLeafCondition(JsonValue jsonValue) {
        String type = jsonValue.getString("type");
        Map<String, Object> params = new HashMap<>();

        // Collect all fields except "type" and "nodeType" as params
        for (JsonValue field = jsonValue.child; field != null; field = field.next) {
            if ("type".equals(field.name) || "nodeType".equals(field.name)) {
                continue;
            }
            if ("params".equals(field.name) && field.isObject()) {
                // Nested params object
                for (JsonValue param = field.child; param != null; param = param.next) {
                    params.put(param.name, parseJsonPrimitive(param));
                }
            } else {
                params.put(field.name, parseJsonPrimitive(field));
            }
        }

        return new LeafCondition(type, params);
    }

    private EffectDefinition parseEffectDefinition(JsonValue jsonValue) {
        EffectDefinition effect = new EffectDefinition();
        List<EffectAction> actions = new ArrayList<>();

        JsonValue actionsArray = jsonValue.get("actions");
        if (actionsArray != null && actionsArray.isArray()) {
            for (JsonValue actionValue = actionsArray.child; actionValue != null; actionValue = actionValue.next) {
                actions.add(parseEffectAction(actionValue));
            }
        }

        effect.setActions(actions);
        return effect;
    }

    private EffectAction parseEffectAction(JsonValue jsonValue) {
        String type = jsonValue.has("type") ? jsonValue.getString("type") : null;
        String target = jsonValue.has("target") ? jsonValue.getString("target") : null;
        Map<String, Object> params = new HashMap<>();

        // Collect remaining fields as params (except type, target)
        for (JsonValue field = jsonValue.child; field != null; field = field.next) {
            if ("type".equals(field.name) || "target".equals(field.name)) {
                continue;
            }
            if (field.isObject()) {
                // Nested object (e.g., "constraints") — flatten into params with prefix
                Map<String, Object> nested = new HashMap<>();
                for (JsonValue sub = field.child; sub != null; sub = sub.next) {
                    nested.put(sub.name, parseJsonPrimitive(sub));
                }
                params.put(field.name, nested);
            } else {
                params.put(field.name, parseJsonPrimitive(field));
            }
        }

        return new EffectAction(type, target, params);
    }

    private RevealBehavior parseRevealBehavior(JsonValue jsonValue) {
        RevealBehavior behavior = new RevealBehavior();

        if (jsonValue.has("show_name")) {
            behavior.setShowName(jsonValue.getBoolean("show_name"));
        }
        if (jsonValue.has("show_icon")) {
            behavior.setShowIcon(jsonValue.getBoolean("show_icon"));
        }
        if (jsonValue.has("animation_duration_seconds")) {
            behavior.setAnimationDurationSeconds(jsonValue.getFloat("animation_duration_seconds"));
        }

        return behavior;
    }

    private Object parseJsonPrimitive(JsonValue value) {
        if (value.isBoolean()) {
            return value.asBoolean();
        } else if (value.isLong()) {
            return value.asInt();
        } else if (value.isDouble()) {
            return value.asFloat();
        } else if (value.isNumber()) {
            String s = value.asString();
            if (s.contains(".")) {
                return value.asFloat();
            }
            return value.asInt();
        } else if (value.isString()) {
            return value.asString();
        }
        return value.asString();
    }

    private String extractParseErrorMessage(SerializationException e) {
        String message = e.getMessage();
        if (message != null) {
            return message;
        }
        Throwable cause = e.getCause();
        if (cause != null && cause.getMessage() != null) {
            return cause.getMessage();
        }
        return "Unknown parse error";
    }
}
