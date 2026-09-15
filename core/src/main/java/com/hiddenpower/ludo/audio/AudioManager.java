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
    private static final String MENU_MUSIC   = "audio/music/menu_music.wav";
    private static final String GAME_MUSIC   = "audio/music/game_music.wav";
    private static final String SFX_LION     = "audio/sfx/roar_lion.wav";
    private static final String SFX_ELEPHANT = "audio/sfx/roar_elephant.wav";
    private static final String SFX_EAGLE    = "audio/sfx/roar_eagle.wav";
    private static final String SFX_HORSE    = "audio/sfx/roar_horse.wav";
    private static final String SFX_DICE     = "audio/sfx/dice_roll.wav";
    private static final String SFX_MOVE     = "audio/sfx/piece_move.wav";
    private static final String SFX_VICTORY  = "audio/sfx/victory.wav";

    // ── Volume defaults ────────────────────────────────────────────────────────
    private static final float DEFAULT_MUSIC_VOLUME = 0.55f;
    private static final float DEFAULT_SFX_VOLUME   = 0.90f;

    // ── Singleton ──────────────────────────────────────────────────────────────
    private static AudioManager instance;

    public static AudioManager getInstance() {
        if (instance == null) instance = new AudioManager();
        return instance;
    }

    // ── Fields ─────────────────────────────────────────────────────────────────
    private Music menuMusic;
    private Music gameMusic;
    private Music currentMusic;

    private Sound roarLion;
    private Sound roarElephant;
    private Sound roarEagle;
    private Sound roarHorse;
    private Sound diceRoll;
    private Sound pieceMove;
    private Sound victory;

    private float musicVolume = DEFAULT_MUSIC_VOLUME;
    private float sfxVolume   = DEFAULT_SFX_VOLUME;
    private boolean musicEnabled = true;
    private boolean sfxEnabled   = true;

    private boolean loaded = false;

    private AudioManager() { }

    // ── Loading ────────────────────────────────────────────────────────────────

    /**
     * Must be called once LibGDX is fully initialised (e.g. in {@code show()} of the first Screen).
     * Safe to call multiple times — assets are only loaded once.
     */
    public void load() {
        if (loaded) return;
        try {
            menuMusic    = loadMusic(MENU_MUSIC);
            gameMusic    = loadMusic(GAME_MUSIC);
            roarLion     = loadSound(SFX_LION);
            roarElephant = loadSound(SFX_ELEPHANT);
            roarEagle    = loadSound(SFX_EAGLE);
            roarHorse    = loadSound(SFX_HORSE);
            diceRoll     = loadSound(SFX_DICE);
            pieceMove    = loadSound(SFX_MOVE);
            victory      = loadSound(SFX_VICTORY);
            loaded = true;
        } catch (Exception e) {
            Gdx.app.error("AudioManager", "Failed to load audio: " + e.getMessage());
        }
    }

    private Music loadMusic(String path) {
        try {
            Music m = Gdx.audio.newMusic(Gdx.files.internal(path));
            m.setLooping(true);
            m.setVolume(musicVolume);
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

    /** Plays the menu ambient loop, fading from any currently playing track. */
    public void playMenuMusic() {
        switchMusic(menuMusic);
    }

    /** Plays the gameplay tension loop. */
    public void playGameMusic() {
        switchMusic(gameMusic);
    }

    /** Stops whatever music is playing. */
    public void stopMusic() {
        if (currentMusic != null) {
            currentMusic.stop();
            currentMusic = null;
        }
    }

    /** Pauses current music (e.g. when app is backgrounded). */
    public void pauseMusic() {
        if (currentMusic != null && currentMusic.isPlaying()) currentMusic.pause();
    }

    /** Resumes paused music. */
    public void resumeMusic() {
        if (musicEnabled && currentMusic != null && !currentMusic.isPlaying()) currentMusic.play();
    }

    private void switchMusic(Music next) {
        if (!musicEnabled || next == null) return;
        if (currentMusic != null && currentMusic == next && currentMusic.isPlaying()) return;
        if (currentMusic != null) currentMusic.stop();
        currentMusic = next;
        currentMusic.setVolume(musicVolume);
        currentMusic.play();
    }

    // ── SFX ───────────────────────────────────────────────────────────────────

    /** Plays the roar sound for the given player colour. */
    public void playRoar(PlayerColor color) {
        if (!sfxEnabled) return;
        Sound roar = getRoarForColor(color);
        if (roar != null) roar.play(sfxVolume);
    }

    /** Plays dice roll sound. */
    public void playDiceRoll() {
        playSfx(diceRoll);
    }

    /** Plays piece movement sound. */
    public void playPieceMove() {
        playSfx(pieceMove);
    }

    /** Plays victory fanfare. */
    public void playVictory() {
        stopMusic();
        playSfx(victory);
    }

    private void playSfx(Sound s) {
        if (!sfxEnabled || s == null) return;
        s.play(sfxVolume);
    }

    private Sound getRoarForColor(PlayerColor color) {
        if (color == null) return roarLion;
        switch (color) {
            case RED:    return roarLion;
            case BLUE:   return roarElephant;
            case GREEN:  return roarEagle;
            case YELLOW: return roarHorse;
            default:     return roarLion;
        }
    }

    // ── Volume / toggle ────────────────────────────────────────────────────────

    public void setMusicVolume(float v) {
        musicVolume = Math.max(0, Math.min(1, v));
        if (currentMusic != null) currentMusic.setVolume(musicVolume);
    }

    public void setSfxVolume(float v) {
        sfxVolume = Math.max(0, Math.min(1, v));
    }

    public void setMusicEnabled(boolean enabled) {
        musicEnabled = enabled;
        if (!enabled) stopMusic();
    }

    public void setSfxEnabled(boolean enabled) {
        sfxEnabled = enabled;
    }

    public float getMusicVolume()    { return musicVolume; }
    public float getSfxVolume()      { return sfxVolume; }
    public boolean isMusicEnabled()  { return musicEnabled; }
    public boolean isSfxEnabled()    { return sfxEnabled; }

    // ── Lifecycle ──────────────────────────────────────────────────────────────

    public void dispose() {
        stopMusic();
        disposeMusic(menuMusic);
        disposeMusic(gameMusic);
        disposeSound(roarLion);
        disposeSound(roarElephant);
        disposeSound(roarEagle);
        disposeSound(roarHorse);
        disposeSound(diceRoll);
        disposeSound(pieceMove);
        disposeSound(victory);
        loaded = false;
        instance = null;
    }

    private void disposeMusic(Music m) { if (m != null) try { m.dispose(); } catch (Exception ignored) {} }
    private void disposeSound(Sound s) { if (s != null) try { s.dispose(); } catch (Exception ignored) {} }
}
