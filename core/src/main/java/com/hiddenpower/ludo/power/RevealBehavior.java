package com.hiddenpower.ludo.power;

/**
 * Configuration for how a power's activation is visually revealed to other players.
 */
public class RevealBehavior {

    private boolean showName;
    private boolean showIcon;
    private float animationDurationSeconds;

    /** No-arg constructor for JSON deserialization. */
    public RevealBehavior() {
    }

    public RevealBehavior(boolean showName, boolean showIcon, float animationDurationSeconds) {
        this.showName = showName;
        this.showIcon = showIcon;
        this.animationDurationSeconds = animationDurationSeconds;
    }

    public boolean isShowName() {
        return showName;
    }

    public void setShowName(boolean showName) {
        this.showName = showName;
    }

    public boolean isShowIcon() {
        return showIcon;
    }

    public void setShowIcon(boolean showIcon) {
        this.showIcon = showIcon;
    }

    public float getAnimationDurationSeconds() {
        return animationDurationSeconds;
    }

    public void setAnimationDurationSeconds(float animationDurationSeconds) {
        this.animationDurationSeconds = animationDurationSeconds;
    }

    @Override
    public String toString() {
        return "RevealBehavior{" +
                "showName=" + showName +
                ", showIcon=" + showIcon +
                ", animationDurationSeconds=" + animationDurationSeconds +
                '}';
    }
}
