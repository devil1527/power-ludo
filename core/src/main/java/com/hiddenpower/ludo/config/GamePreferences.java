package com.hiddenpower.ludo.config;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.hiddenpower.ludo.audio.AudioManager;

/**
 * Manages persistent user preferences (audio volumes, toggles, screen shake, hints, AI speed)
 * using LibGDX Preferences.
 */
public final class GamePreferences {

    private static final String PREFS_NAME = "PowerLudoPrefs";

    private static final String KEY_MASTER_VOLUME = "master_volume";
    private static final String KEY_MUSIC_VOLUME  = "music_volume";
    private static final String KEY_SFX_VOLUME    = "sfx_volume";
    private static final String KEY_MUSIC_ENABLED = "music_enabled";
    private static final String KEY_SFX_ENABLED   = "sfx_enabled";
    private static final String KEY_SCREEN_SHAKE  = "screen_shake";
    private static final String KEY_MOVE_HINTS    = "move_hints";
    private static final String KEY_FAST_AI       = "fast_ai";
    private static final String KEY_TURN_TIMER_SECONDS = "turn_timer_seconds";

    private static GamePreferences instance;

    public static GamePreferences getInstance() {
        if (instance == null) {
            instance = new GamePreferences();
        }
        return instance;
    }

    private float masterVolume = 1.0f;
    private float musicVolume  = 0.60f;
    private float sfxVolume    = 0.85f;
    private boolean musicEnabled = true;
    private boolean sfxEnabled   = true;
    private boolean screenShake  = true;
    private boolean moveHints    = true;
    private boolean fastAi       = false;
    private int turnTimerDuration = 30; // Default: 30 seconds per turn

    private GamePreferences() {
        load();
    }

    public void load() {
        try {
            if (Gdx.app == null) return;
            Preferences prefs = Gdx.app.getPreferences(PREFS_NAME);
            masterVolume = prefs.getFloat(KEY_MASTER_VOLUME, 1.0f);
            musicVolume  = prefs.getFloat(KEY_MUSIC_VOLUME, 0.60f);
            sfxVolume    = prefs.getFloat(KEY_SFX_VOLUME, 0.85f);
            musicEnabled = prefs.getBoolean(KEY_MUSIC_ENABLED, true);
            sfxEnabled   = prefs.getBoolean(KEY_SFX_ENABLED, true);
            screenShake  = prefs.getBoolean(KEY_SCREEN_SHAKE, true);
            moveHints    = prefs.getBoolean(KEY_MOVE_HINTS, true);
            fastAi       = prefs.getBoolean(KEY_FAST_AI, false);
            turnTimerDuration = prefs.getInteger(KEY_TURN_TIMER_SECONDS, 30);
            applyToAudio();
        } catch (Exception e) {
            Gdx.app.error("GamePreferences", "Error loading preferences: " + e.getMessage());
        }
    }

    public void save() {
        try {
            if (Gdx.app == null) return;
            Preferences prefs = Gdx.app.getPreferences(PREFS_NAME);
            prefs.putFloat(KEY_MASTER_VOLUME, masterVolume);
            prefs.putFloat(KEY_MUSIC_VOLUME, musicVolume);
            prefs.putFloat(KEY_SFX_VOLUME, sfxVolume);
            prefs.putBoolean(KEY_MUSIC_ENABLED, musicEnabled);
            prefs.putBoolean(KEY_SFX_ENABLED, sfxEnabled);
            prefs.putBoolean(KEY_SCREEN_SHAKE, screenShake);
            prefs.putBoolean(KEY_MOVE_HINTS, moveHints);
            prefs.putBoolean(KEY_FAST_AI, fastAi);
            prefs.putInteger(KEY_TURN_TIMER_SECONDS, turnTimerDuration);
            prefs.flush();
            applyToAudio();
        } catch (Exception e) {
            Gdx.app.error("GamePreferences", "Error saving preferences: " + e.getMessage());
        }
    }

    public void resetToDefaults() {
        masterVolume = 1.0f;
        musicVolume  = 0.60f;
        sfxVolume    = 0.85f;
        musicEnabled = true;
        sfxEnabled   = true;
        screenShake  = true;
        moveHints    = true;
        fastAi       = false;
        turnTimerDuration = 30;
        save();
    }

    public void applyToAudio() {
        AudioManager am = AudioManager.getInstance();
        am.setMasterVolume(masterVolume);
        am.setMusicVolume(musicVolume);
        am.setSfxVolume(sfxVolume);
        am.setMusicEnabled(musicEnabled);
        am.setSfxEnabled(sfxEnabled);
    }

    // Getters & Setters
    public float getMasterVolume() { return masterVolume; }
    public void setMasterVolume(float masterVolume) {
        this.masterVolume = Math.max(0f, Math.min(1f, masterVolume));
        applyToAudio();
    }

    public float getMusicVolume() { return musicVolume; }
    public void setMusicVolume(float musicVolume) {
        this.musicVolume = Math.max(0f, Math.min(1f, musicVolume));
        applyToAudio();
    }

    public float getSfxVolume() { return sfxVolume; }
    public void setSfxVolume(float sfxVolume) {
        this.sfxVolume = Math.max(0f, Math.min(1f, sfxVolume));
        applyToAudio();
    }

    public boolean isMusicEnabled() { return musicEnabled; }
    public void setMusicEnabled(boolean musicEnabled) {
        this.musicEnabled = musicEnabled;
        applyToAudio();
    }

    public boolean isSfxEnabled() { return sfxEnabled; }
    public void setSfxEnabled(boolean sfxEnabled) {
        this.sfxEnabled = sfxEnabled;
        applyToAudio();
    }

    public boolean isScreenShake() { return screenShake; }
    public void setScreenShake(boolean screenShake) { this.screenShake = screenShake; }

    public boolean isMoveHints() { return moveHints; }
    public void setMoveHints(boolean moveHints) { this.moveHints = moveHints; }

    public boolean isFastAi() { return fastAi; }
    public void setFastAi(boolean fastAi) { this.fastAi = fastAi; }

    public int getTurnTimerDuration() { return turnTimerDuration; }
    public void setTurnTimerDuration(int seconds) {
        this.turnTimerDuration = Math.max(10, Math.min(120, seconds));
        save();
    }
}
