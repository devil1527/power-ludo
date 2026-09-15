package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.model.PowerCategory;
import com.hiddenpower.ludo.model.TimingWindow;

/**
 * A self-contained, data-driven specification of a single superpower.
 * <p>
 * Loaded from external JSON at startup. The Power_Engine operates generically
 * on PowerDefinition instances — no engine code references any power by name.
 * </p>
 *
 * @see com.hiddenpower.ludo.model.PowerCategory
 * @see com.hiddenpower.ludo.model.TimingWindow
 */
public class PowerDefinition {

    private String name;
    private String description;
    private PowerCategory category;
    private TimingWindow timingWindow;
    private TargetRules targetRules;
    private EligibilityRules eligibilityRules;
    private EffectDefinition effect;
    private int duration;           // 0 = instant, >0 = lasts N turns
    private int usageLimit;         // 1 for initial powers
    private RevealBehavior revealBehavior;

    /** No-arg constructor for JSON deserialization. */
    public PowerDefinition() {
    }

    public PowerDefinition(String name, PowerCategory category, TimingWindow timingWindow,
                           TargetRules targetRules, EligibilityRules eligibilityRules,
                           EffectDefinition effect, int duration, int usageLimit,
                           RevealBehavior revealBehavior) {
        this.name = name;
        this.category = category;
        this.timingWindow = timingWindow;
        this.targetRules = targetRules;
        this.eligibilityRules = eligibilityRules;
        this.effect = effect;
        this.duration = duration;
        this.usageLimit = usageLimit;
        this.revealBehavior = revealBehavior;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description != null ? description : "";
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public PowerCategory getCategory() {
        return category;
    }

    public void setCategory(PowerCategory category) {
        this.category = category;
    }

    public TimingWindow getTimingWindow() {
        return timingWindow;
    }

    public void setTimingWindow(TimingWindow timingWindow) {
        this.timingWindow = timingWindow;
    }

    public TargetRules getTargetRules() {
        return targetRules;
    }

    public void setTargetRules(TargetRules targetRules) {
        this.targetRules = targetRules;
    }

    public EligibilityRules getEligibilityRules() {
        return eligibilityRules;
    }

    public void setEligibilityRules(EligibilityRules eligibilityRules) {
        this.eligibilityRules = eligibilityRules;
    }

    public EffectDefinition getEffect() {
        return effect;
    }

    public void setEffect(EffectDefinition effect) {
        this.effect = effect;
    }

    public int getDuration() {
        return duration;
    }

    public void setDuration(int duration) {
        this.duration = duration;
    }

    public int getUsageLimit() {
        return usageLimit;
    }

    public void setUsageLimit(int usageLimit) {
        this.usageLimit = usageLimit;
    }

    public RevealBehavior getRevealBehavior() {
        return revealBehavior;
    }

    public void setRevealBehavior(RevealBehavior revealBehavior) {
        this.revealBehavior = revealBehavior;
    }

    @Override
    public String toString() {
        return "PowerDefinition{" +
                "name='" + name + '\'' +
                ", category=" + category +
                ", timingWindow=" + timingWindow +
                ", targetRules=" + targetRules +
                ", eligibilityRules=" + eligibilityRules +
                ", effect=" + effect +
                ", duration=" + duration +
                ", usageLimit=" + usageLimit +
                ", revealBehavior=" + revealBehavior +
                '}';
    }
}
