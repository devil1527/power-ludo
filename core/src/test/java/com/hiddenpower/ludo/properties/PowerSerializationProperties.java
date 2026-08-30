package com.hiddenpower.ludo.properties;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.hiddenpower.ludo.model.LogicalOperator;
import com.hiddenpower.ludo.model.PowerCategory;
import com.hiddenpower.ludo.model.TargetType;
import com.hiddenpower.ludo.model.TimingWindow;
import com.hiddenpower.ludo.power.CompoundCondition;
import com.hiddenpower.ludo.power.ConditionNode;
import com.hiddenpower.ludo.power.EffectAction;
import com.hiddenpower.ludo.power.EffectDefinition;
import com.hiddenpower.ludo.power.EligibilityRules;
import com.hiddenpower.ludo.power.LeafCondition;
import com.hiddenpower.ludo.power.PowerDefinition;
import com.hiddenpower.ludo.power.RevealBehavior;
import com.hiddenpower.ludo.power.TargetRules;

import net.jqwik.api.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Property-based tests for PowerDefinition serialization round-trip.
 *
 * <p><b>Validates: Requirements 18.3</b></p>
 */
@Tag("Feature: hidden-powers-ludo, Property 1: PowerDefinition Serialization Round-Trip")
class PowerSerializationProperties {

    /**
     * Property 1: For any valid PowerDefinition object, serializing it to JSON and then
     * parsing the resulting JSON back into a PowerDefinition object SHALL produce an object
     * with field values identical to the original.
     *
     * <p><b>Validates: Requirements 18.3</b></p>
     */
    @Property(tries = 100)
    @Tag("Feature: hidden-powers-ludo, Property 1: PowerDefinition Serialization Round-Trip")
    void powerDefinitionRoundTrip(@ForAll("validPowerDefinitions") PowerDefinition original) {
        Json json = createConfiguredJson();

        // Serialize to JSON string
        String jsonString = json.toJson(original, PowerDefinition.class);

        // Deserialize back to PowerDefinition
        PowerDefinition deserialized = json.fromJson(PowerDefinition.class, jsonString);

        // Verify all top-level fields match
        assertEquals(original.getName(), deserialized.getName(),
                "name must survive round-trip");
        assertEquals(original.getCategory(), deserialized.getCategory(),
                "category must survive round-trip");
        assertEquals(original.getTimingWindow(), deserialized.getTimingWindow(),
                "timingWindow must survive round-trip");
        assertEquals(original.getDuration(), deserialized.getDuration(),
                "duration must survive round-trip");
        assertEquals(original.getUsageLimit(), deserialized.getUsageLimit(),
                "usageLimit must survive round-trip");

        // Verify RevealBehavior
        assertRevealBehaviorEquals(original.getRevealBehavior(), deserialized.getRevealBehavior());

        // Verify TargetRules
        assertTargetRulesEquals(original.getTargetRules(), deserialized.getTargetRules());

        // Verify EligibilityRules
        assertEligibilityRulesEquals(original.getEligibilityRules(), deserialized.getEligibilityRules());

        // Verify EffectDefinition
        assertEffectDefinitionEquals(original.getEffect(), deserialized.getEffect());
    }

    // ========== Providers ==========

    @Provide
    Arbitrary<PowerDefinition> validPowerDefinitions() {
        // jqwik Combinators.combine supports up to 8 params; split into two groups
        Arbitrary<PowerDefinition> base = Combinators.combine(
                powerNames(),
                Arbitraries.of(PowerCategory.values()),
                Arbitraries.of(TimingWindow.values()),
                targetRules(),
                eligibilityRules(),
                effectDefinitions(),
                Arbitraries.integers().between(0, 5),
                Arbitraries.integers().between(1, 3)
        ).as((name, category, timing, target, eligibility, effect, duration, usage) -> {
            PowerDefinition pd = new PowerDefinition();
            pd.setName(name);
            pd.setCategory(category);
            pd.setTimingWindow(timing);
            pd.setTargetRules(target);
            pd.setEligibilityRules(eligibility);
            pd.setEffect(effect);
            pd.setDuration(duration);
            pd.setUsageLimit(usage);
            return pd;
        });

        return Combinators.combine(base, revealBehaviors())
                .as((pd, reveal) -> {
                    pd.setRevealBehavior(reveal);
                    return pd;
                });
    }

    private Arbitrary<String> powerNames() {
        return Arbitraries.strings()
                .alpha()
                .ofMinLength(1)
                .ofMaxLength(20);
    }

    private Arbitrary<TargetRules> targetRules() {
        return Combinators.combine(
                Arbitraries.of(TargetType.values()),
                leafConditions()
        ).as((targetType, filter) -> new TargetRules(targetType, filter));
    }

    private Arbitrary<EligibilityRules> eligibilityRules() {
        return leafConditions().map(EligibilityRules::new);
    }

    private Arbitrary<LeafCondition> leafConditions() {
        return Combinators.combine(
                conditionTypes(),
                conditionParams()
        ).as(LeafCondition::new);
    }

    private Arbitrary<String> conditionTypes() {
        return Arbitraries.of(
                "PLAYER_HAS_PIECE",
                "OPPONENT_HAS_PIECE",
                "DICE_ROLLED",
                "PIECE_ON_LOCATION",
                "PIECE_NOT_ON_LOCATION",
                "PROXIMITY",
                "NOT_LAST_REMAINING_PIECE"
        );
    }

    private Arbitrary<Map<String, Object>> conditionParams() {
        return Arbitraries.of(
                Map.of("location", "SHARED_PATH"),
                Map.of("location", "HOME_LANE"),
                Map.of("location", "SHARED_PATH", "exclude", "HOME_LANE"),
                Map.of("withinCells", 5),
                Map.<String, Object>of()
        ).map(HashMap::new);
    }

    private Arbitrary<EffectDefinition> effectDefinitions() {
        return effectActions().list().ofMinSize(1).ofMaxSize(2)
                .map(actions -> new EffectDefinition(new ArrayList<>(actions)));
    }

    private Arbitrary<EffectAction> effectActions() {
        return Combinators.combine(
                actionTypes(),
                actionTargets(),
                actionParams()
        ).as(EffectAction::new);
    }

    private Arbitrary<String> actionTypes() {
        return Arbitraries.of(
                "MOVE_TO", "PROTECT", "PULL", "PUSH_BACK",
                "SEND_HOME", "REROLL"
        );
    }

    private Arbitrary<String> actionTargets() {
        return Arbitraries.of("SELF", "OPPONENT", "NONE");
    }

    private Arbitrary<Map<String, Object>> actionParams() {
        return Arbitraries.of(
                Map.of("destination", "ANY_UNOCCUPIED_SAFE_CELL"),
                Map.of("value", 3),
                Map.of("duration", 2),
                Map.<String, Object>of()
        ).map(HashMap::new);
    }

    private Arbitrary<RevealBehavior> revealBehaviors() {
        return Combinators.combine(
                Arbitraries.of(true, false),
                Arbitraries.of(true, false),
                Arbitraries.floats().between(2.0f, 4.0f)
        ).as(RevealBehavior::new);
    }

    // ========== JSON Configuration ==========

    /**
     * Creates a configured LibGDX Json instance with custom serializers for the
     * ConditionNode polymorphic hierarchy.
     */
    private Json createConfiguredJson() {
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
                                // Preserve integer values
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

    // ========== Assertion Helpers ==========

    private void assertRevealBehaviorEquals(RevealBehavior expected, RevealBehavior actual) {
        assertNotNull(actual, "RevealBehavior must not be null after round-trip");
        assertEquals(expected.isShowName(), actual.isShowName(),
                "showName must survive round-trip");
        assertEquals(expected.isShowIcon(), actual.isShowIcon(),
                "showIcon must survive round-trip");
        assertEquals(expected.getAnimationDurationSeconds(), actual.getAnimationDurationSeconds(), 0.001f,
                "animationDurationSeconds must survive round-trip");
    }

    private void assertTargetRulesEquals(TargetRules expected, TargetRules actual) {
        assertNotNull(actual, "TargetRules must not be null after round-trip");
        assertEquals(expected.getTargetType(), actual.getTargetType(),
                "targetType must survive round-trip");
        assertConditionNodeEquals(expected.getFilter(), actual.getFilter());
    }

    private void assertEligibilityRulesEquals(EligibilityRules expected, EligibilityRules actual) {
        assertNotNull(actual, "EligibilityRules must not be null after round-trip");
        assertConditionNodeEquals(expected.getRoot(), actual.getRoot());
    }

    private void assertConditionNodeEquals(ConditionNode expected, ConditionNode actual) {
        if (expected == null) {
            assertNull(actual, "ConditionNode should be null");
            return;
        }
        assertNotNull(actual, "ConditionNode must not be null after round-trip");

        if (expected instanceof LeafCondition expectedLeaf) {
            assertInstanceOf(LeafCondition.class, actual, "Expected LeafCondition after round-trip");
            LeafCondition actualLeaf = (LeafCondition) actual;
            assertEquals(expectedLeaf.getType(), actualLeaf.getType(),
                    "LeafCondition type must survive round-trip");
            // Compare params — values may be deserialized as different numeric types
            assertEquals(expectedLeaf.getParams().size(), actualLeaf.getParams().size(),
                    "LeafCondition params size must match");
            for (Map.Entry<String, Object> entry : expectedLeaf.getParams().entrySet()) {
                assertTrue(actualLeaf.getParams().containsKey(entry.getKey()),
                        "Param key '" + entry.getKey() + "' must survive round-trip");
                assertEquals(String.valueOf(entry.getValue()),
                        String.valueOf(actualLeaf.getParams().get(entry.getKey())),
                        "Param value for '" + entry.getKey() + "' must survive round-trip");
            }
        } else if (expected instanceof CompoundCondition expectedCompound) {
            assertInstanceOf(CompoundCondition.class, actual, "Expected CompoundCondition after round-trip");
            CompoundCondition actualCompound = (CompoundCondition) actual;
            assertEquals(expectedCompound.getOperator(), actualCompound.getOperator(),
                    "CompoundCondition operator must survive round-trip");
            assertEquals(expectedCompound.getChildren().size(), actualCompound.getChildren().size(),
                    "CompoundCondition children count must survive round-trip");
            for (int i = 0; i < expectedCompound.getChildren().size(); i++) {
                assertConditionNodeEquals(expectedCompound.getChildren().get(i),
                        actualCompound.getChildren().get(i));
            }
        }
    }

    private void assertEffectDefinitionEquals(EffectDefinition expected, EffectDefinition actual) {
        assertNotNull(actual, "EffectDefinition must not be null after round-trip");
        assertEquals(expected.getActions().size(), actual.getActions().size(),
                "EffectDefinition action count must survive round-trip");
        for (int i = 0; i < expected.getActions().size(); i++) {
            assertEffectActionEquals(expected.getActions().get(i), actual.getActions().get(i), i);
        }
    }

    private void assertEffectActionEquals(EffectAction expected, EffectAction actual, int index) {
        assertNotNull(actual, "EffectAction[" + index + "] must not be null after round-trip");
        assertEquals(expected.getType(), actual.getType(),
                "EffectAction[" + index + "] type must survive round-trip");
        assertEquals(expected.getTarget(), actual.getTarget(),
                "EffectAction[" + index + "] target must survive round-trip");
        // Compare params
        assertEquals(expected.getParams().size(), actual.getParams().size(),
                "EffectAction[" + index + "] params size must match");
        for (Map.Entry<String, Object> entry : expected.getParams().entrySet()) {
            assertTrue(actual.getParams().containsKey(entry.getKey()),
                    "EffectAction[" + index + "] param key '" + entry.getKey() + "' must survive round-trip");
            assertEquals(String.valueOf(entry.getValue()),
                    String.valueOf(actual.getParams().get(entry.getKey())),
                    "EffectAction[" + index + "] param value for '" + entry.getKey() + "' must survive round-trip");
        }
    }
}
