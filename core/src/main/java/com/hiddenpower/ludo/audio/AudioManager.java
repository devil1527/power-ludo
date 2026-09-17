package com.hiddenpower.ludo.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.hiddenpower.ludo.model.PlayerColor;

/**
 * Central audio manager for Hidden Powers Ludo.
 *
 * <h3>Music</h3>
 * <ul>
 *   <li>{@code audio/music/menu_music.wav} — ambient loop for menus</li>
 *   <li>{@code audio/music/game_music.wav} — tense loop during gameplay</li>
 * </ul>
 *
 * <h3>SFX</h3>
 * <ul>
 *   <li>Roar per player colour (lion / elephant / eagle / horse)</li>
 *   <li>Dice roll, piece move, victory fanfare</li>
 * </ul>
 *
 * <p>Call {@link #getInstance()} anywhere after LibGDX is initialised.
 * Call {@link #dispose()} once on application exit.</p>
 */
public final class AudioManager {

    // ── Paths ──────────────────────────────────────────────────────────────────
    private static final String MENU_MUSIC     = "audio/music/menu_music.wav";
    private static final String GAME_MUSIC     = "audio/music/game_music.wav";
    private static final String INTRO_MUSIC    = "audio/music/intro_music.wav";
    private static final String SFX_DICE       = "audio/sfx/dice_roll.wav";
    private static final String SFX_MOVE       = "audio/sfx/piece_move.wav";
    private static final String SFX_CLICK      = "audio/sfx/button_click.wav";
    private static final String SFX_HOVER      = "audio/sfx/button_hover.wav";
    private static final String SFX_CAPTURE    = "audio/sfx/piece_capture.wav";
    private static final String SFX_POWER      = "audio/sfx/power_activate.wav";
    private static final String SFX_TURN       = "audio/sfx/turn_change.wav";
    private static final String SFX_INVALID    = "audio/sfx/invalid_move.wav";
    private static final String SFX_SAFE       = "audio/sfx/safe_zone.wav";
    private static final String SFX_VICTORY    = "audio/sfx/victory.wav";
    private static final String SFX_TIMER_WARN = "audio/sfx/timer_warning.wav";
    private static final String SFX_TIMER_CRIT = "audio/sfx/timer_critical.wav";

    // ── Volume defaults ────────────────────────────────────────────────────────
    private static final float DEFAULT_MASTER_VOLUME = 1.00f;
    private static final float DEFAULT_MUSIC_VOLUME  = 0.60f;
    private static final float DEFAULT_SFX_VOLUME    = 0.85f;

    // ── Singleton ──────────────────────────────────────────────────────────────
    private static AudioManager instance;

    public static AudioManager getInstance() {
        if (instance == null) instance = new AudioManager();
        return instance;
    }

    // ── Fields ─────────────────────────────────────────────────────────────────
    private Music menuMusic;
    private Music gameMusic;
    private Music introMusic;
    private Music currentMusic;

    private Sound diceRoll;
    private Sound pieceMove;
    private Sound buttonClick;
    private Sound buttonHover;
    private Sound pieceCapture;
    private Sound powerActivate;
    private Sound turnChange;
    private Sound invalidMove;
    private Sound safeZone;
    private Sound victory;
    private Sound timerWarning;
    private Sound timerCritical;

    private float masterVolume = DEFAULT_MASTER_VOLUME;
    private float musicVolume  = DEFAULT_MUSIC_VOLUME;
    private float sfxVolume    = DEFAULT_SFX_VOLUME;
    private boolean musicEnabled = true;
    private boolean sfxEnabled   = true;

    private boolean loaded = false;

    private AudioManager() { }

    // ── Loading ────────────────────────────────────────────────────────────────

    /**
     * Must be called once LibGDX is fully initialised. Safe to call multiple times.
     */
    public void load() {
        if (loaded) return;
        try {
            menuMusic     = loadMusic(MENU_MUSIC);
            gameMusic     = loadMusic(GAME_MUSIC);
            introMusic    = loadMusic(INTRO_MUSIC);
            diceRoll      = loadSound(SFX_DICE);
            pieceMove     = loadSound(SFX_MOVE);
            buttonClick   = loadSound(SFX_CLICK);
            buttonHover   = loadSound(SFX_HOVER);
            pieceCapture  = loadSound(SFX_CAPTURE);
            powerActivate = loadSound(SFX_POWER);
            turnChange    = loadSound(SFX_TURN);
            invalidMove   = loadSound(SFX_INVALID);
            safeZone      = loadSound(SFX_SAFE);
            victory       = loadSound(SFX_VICTORY);
            timerWarning  = loadSound(SFX_TIMER_WARN);
            timerCritical = loadSound(SFX_TIMER_CRIT);
            loaded = true;
        } catch (Exception e) {
            Gdx.app.error("AudioManager", "Failed to load audio: " + e.getMessage());
        }
    }

    private Music loadMusic(String path) {
        try {
            Music m = Gdx.audio.newMusic(Gdx.files.internal(path));
            m.setLooping(true);
            m.setVolume(getEffectiveMusicVolume());
            return m;
        } catch (Exception e) {
            Gdx.app.error("AudioManager", "Could not load music: " + path);
            return null;
        }
    }

    private Sound loadSound(String path) {
        try {
            return Gdx.audio.newSound(Gdx.files.internal(path));
        } catch (Exception e) {
            Gdx.app.error("AudioManager", "Could not load sound: " + path);
            return null;
        }
    }

    // ── Music control ──────────────────────────────────────────────────────────

    public void playMenuMusic() {
        switchMusic(menuMusic);
    }

    public void playGameMusic() {
        switchMusic(gameMusic);
    }

    public void playIntroMusic() {
        switchMusic(introMusic);
    }

    public void stopMusic() {
        if (currentMusic != null) {
            currentMusic.stop();
            currentMusic = null;
        }
    }

    public void pauseMusic() {
        if (currentMusic != null && currentMusic.isPlaying()) currentMusic.pause();
    }

    public void resumeMusic() {
        if (musicEnabled && currentMusic != null && !currentMusic.isPlaying()) currentMusic.play();
    }

    private void switchMusic(Music next) {
        if (!musicEnabled || next == null) return;
        if (currentMusic != null && currentMusic == next && currentMusic.isPlaying()) return;
        if (currentMusic != null) currentMusic.stop();
        currentMusic = next;
        currentMusic.setVolume(getEffectiveMusicVolume());
        currentMusic.play();
    }

    // ── SFX ───────────────────────────────────────────────────────────────────

    public void playRoar(PlayerColor color) {
        // Animal audio is handled natively by AnimalVideoPlayer from the Gemini video files
    }

    public void playDiceRoll() {
        playSfx(diceRoll);
    }

    public void playPieceMove() {
        playSfx(pieceMove);
    }

    public void playButtonClick() {
        playSfx(buttonClick);
    }

    public void playButtonHover() {
        playSfx(buttonHover);
    }

    public void playCapture() {
        playSfx(pieceCapture);
    }

    public void playPowerActivate() {
        playSfx(powerActivate);
    }

    public void playTurnChange() {
        playSfx(turnChange);
    }

    public void playInvalidMove() {
        playSfx(invalidMove);
    }

    public void playSafeZone() {
        playSfx(safeZone);
    }

    public void playVictory() {
        stopMusic();
        playSfx(victory);
    }

    public void playTimerWarning() {
        playSfx(timerWarning);
    }

    public void playTimerCritical() {
        playSfx(timerCritical);
    }

    private void playSfx(Sound s) {
        if (!sfxEnabled || s == null) return;
        s.play(getEffectiveSfxVolume());
    }

    // ── Volume & Toggle Management ─────────────────────────────────────────────

    public float getEffectiveMusicVolume() {
        // Audio mixing hierarchy: background music softly underneath SFX
        return musicEnabled ? masterVolume * musicVolume * 0.65f : 0f;
    }

    public float getEffectiveSfxVolume() {
        return sfxEnabled ? masterVolume * sfxVolume : 0f;
    }

    public void setMasterVolume(float v) {
        masterVolume = Math.max(0, Math.min(1, v));
        if (currentMusic != null) currentMusic.setVolume(getEffectiveMusicVolume());
    }

    public void setMusicVolume(float v) {
        musicVolume = Math.max(0, Math.min(1, v));
        if (currentMusic != null) currentMusic.setVolume(getEffectiveMusicVolume());
    }

    public void setSfxVolume(float v) {
        sfxVolume = Math.max(0, Math.min(1, v));
    }

    public void setMusicEnabled(boolean enabled) {
        musicEnabled = enabled;
        if (!enabled) {
            stopMusic();
        } else if (currentMusic != null) {
            currentMusic.setVolume(getEffectiveMusicVolume());
            if (!currentMusic.isPlaying()) currentMusic.play();
        }
    }

    public void setSfxEnabled(boolean enabled) {
        sfxEnabled = enabled;
    }

    public float getMasterVolume()   { return masterVolume; }
    public float getMusicVolume()    { return musicVolume; }
    public float getSfxVolume()      { return sfxVolume; }
    public boolean isMusicEnabled()  { return musicEnabled; }
    public boolean isSfxEnabled()    { return sfxEnabled; }
    public boolean isMuted()         { return !musicEnabled && !sfxEnabled; }

    // ── Lifecycle ──────────────────────────────────────────────────────────────

    public void dispose() {
        stopMusic();
        disposeMusic(menuMusic);
        disposeMusic(gameMusic);
        disposeMusic(introMusic);
        disposeSound(diceRoll);
        disposeSound(pieceMove);
        disposeSound(buttonClick);
        disposeSound(buttonHover);
        disposeSound(pieceCapture);
        disposeSound(powerActivate);
        disposeSound(turnChange);
        disposeSound(invalidMove);
        disposeSound(safeZone);
        disposeSound(victory);
        disposeSound(timerWarning);
        disposeSound(timerCritical);
        loaded = false;
        instance = null;
    }

    private void disposeMusic(Music m) { if (m != null) try { m.dispose(); } catch (Exception ignored) {} }
    private void disposeSound(Sound s) { if (s != null) try { s.dispose(); } catch (Exception ignored) {} }
}
