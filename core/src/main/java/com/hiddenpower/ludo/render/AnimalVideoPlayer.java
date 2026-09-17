package com.hiddenpower.ludo.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.hiddenpower.ludo.audio.AudioManager;
import com.hiddenpower.ludo.model.PlayerColor;

import java.util.ArrayList;
import java.util.List;

/**
 * Dedicated high-performance video and voice player for Gemini AI animal videos.
 * Plays the exact 24 FPS video frames preserving 16:9 aspect ratio and synchronizes
 * with the original embedded animal voice audio.
 * <p>
 * Ensures audio immediately stops on SKIP, video completion, or screen exit,
 * preventing any audio leakage onto the game board.
 */
public class AnimalVideoPlayer {

    public static final float ASPECT_RATIO = 16.0f / 9.0f;
    private static final float DEFAULT_FPS = 24.0f;

    private Texture[] frames;
    private Music voiceAudio;
    private float elapsedTime = 0f;
    private float duration = 0f;
    private float fps = DEFAULT_FPS;
    private int totalFrames = 0;
    private boolean isPlaying = false;
    private boolean isFinished = false;
    private String currentAnimal = null;

    public static String getAnimalName(PlayerColor color) {
        if (color == null) return "lion";
        switch (color) {
            case RED:    return "lion";
            case BLUE:   return "elephant";
            case GREEN:  return "eagle";
            case YELLOW: return "horse";
            default:     return "lion";
        }
    }

    public static String getAnimalTitle(PlayerColor color) {
        if (color == null) return "THE LION";
        switch (color) {
            case RED:    return "THE LION";
            case BLUE:   return "THE ELEPHANT";
            case GREEN:  return "THE EAGLE";
            case YELLOW: return "THE STALLION";
            default:     return "THE LION";
        }
    }

    public static String getAnimalLore(PlayerColor color) {
        if (color == null) return "Lord of the Crimson Savannah";
        switch (color) {
            case RED:    return "Lord of the Crimson Savannah";
            case BLUE:   return "Colossus of the Azure Realm";
            case GREEN:  return "Lord of the Emerald Tempest";
            case YELLOW: return "Champion of the Golden Plains";
            default:     return "Lord of the Crimson Savannah";
        }
    }

    /**
     * Loads the 24fps frames and embedded voice audio for the given player color.
     * Disposes any previously loaded animal assets to ensure minimal memory footprint.
     */
    public boolean loadAnimal(PlayerColor color) {
        String animal = getAnimalName(color);
        if (animal.equals(currentAnimal) && frames != null && frames.length > 0) {
            return true;
        }

        dispose();
        currentAnimal = animal;

        String basePath = "assets/videos/" + animal + "/";
        List<Texture> loadedList = new ArrayList<>();

        try {
            // Count and load frame_001.jpg, frame_002.jpg, ...
            int idx = 1;
            while (true) {
                String framePath = String.format("%sframe_%03d.jpg", basePath, idx);
                FileHandle fh = Gdx.files.internal(framePath);
                if (!fh.exists()) {
                    break;
                }
                Texture tex = new Texture(fh);
                tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
                loadedList.add(tex);
                idx++;
            }

            if (!loadedList.isEmpty()) {
                frames = loadedList.toArray(new Texture[0]);
                totalFrames = frames.length;
                duration = totalFrames / fps;
            } else {
                Gdx.app.error("AnimalVideoPlayer", "No video frames found in " + basePath);
            }

            // Load the embedded voice audio
            FileHandle audioFh = Gdx.files.internal(basePath + "voice.wav");
            if (audioFh.exists()) {
                voiceAudio = Gdx.audio.newMusic(audioFh);
                voiceAudio.setLooping(false);
            } else {
                Gdx.app.log("AnimalVideoPlayer", "No voice.wav found in " + basePath);
            }

            return frames != null && frames.length > 0;
        } catch (Exception e) {
            Gdx.app.error("AnimalVideoPlayer", "Failed to load animal video for " + animal, e);
            return false;
        }
    }

    /**
     * Starts video playback and synchronized voice audio.
     */
    public void play() {
        elapsedTime = 0f;
        isPlaying = true;
        isFinished = false;

        if (voiceAudio != null) {
            try {
                float volume = AudioManager.getInstance().getEffectiveSfxVolume();
                boolean muted = AudioManager.getInstance().isMuted();
                if (!muted && volume > 0f) {
                    voiceAudio.setVolume(volume);
                    voiceAudio.play();
                }
            } catch (Exception e) {
                Gdx.app.error("AnimalVideoPlayer", "Error starting voice audio", e);
            }
        }
    }

    /**
     * Updates video time and checks completion.
     */
    public void update(float delta) {
        if (!isPlaying || isFinished) return;

        elapsedTime += delta;

        if (duration > 0f && elapsedTime >= duration) {
            finish();
        }
    }

    private void finish() {
        isFinished = true;
        isPlaying = false;
        stopAudio();
    }

    /**
     * Returns the texture of the current video frame.
     */
    public Texture getCurrentTexture() {
        if (frames == null || frames.length == 0) return null;
        int idx = (int) (elapsedTime * fps);
        if (idx >= frames.length) idx = frames.length - 1;
        if (idx < 0) idx = 0;
        return frames[idx];
    }

    public float getProgress() {
        if (duration <= 0f) return 0f;
        return Math.min(1f, elapsedTime / duration);
    }

    public float getDuration() {
        return duration;
    }

    public float getElapsedTime() {
        return elapsedTime;
    }

    public boolean isPlaying() {
        return isPlaying;
    }

    public boolean isFinished() {
        return isFinished;
    }

    /**
     * Immediately stops playback and cuts off voice audio.
     */
    public void stop() {
        isPlaying = false;
        isFinished = true;
        stopAudio();
    }

    private void stopAudio() {
        if (voiceAudio != null) {
            try {
                if (voiceAudio.isPlaying()) {
                    voiceAudio.stop();
                }
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * Fully stops and disposes all GPU textures and audio resources.
     */
    public void dispose() {
        stop();
        if (voiceAudio != null) {
            try {
                voiceAudio.dispose();
            } catch (Exception ignored) {
            }
            voiceAudio = null;
        }

        if (frames != null) {
            for (Texture t : frames) {
                if (t != null) {
                    try {
                        t.dispose();
                    } catch (Exception ignored) {
                    }
                }
            }
            frames = null;
        }

        totalFrames = 0;
        duration = 0f;
        currentAnimal = null;
    }
}
