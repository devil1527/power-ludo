package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.hiddenpower.ludo.audio.AudioManager;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.render.AnimalVideoPlayer;
import com.hiddenpower.ludo.render.BoardRenderer;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;

import java.util.List;

import static com.hiddenpower.ludo.render.ScreenScale.VH;
import static com.hiddenpower.ludo.render.ScreenScale.VW;

/**
 * 3D Animated Animal Introduction Presentation powered by Gemini AI animal videos.
 * Features:
 * <ul>
 *   <li>Full-motion 24 FPS video playback for Lion, Elephant, Eagle, and Horse</li>
 *   <li>Synchronized original embedded voice audio for each animal</li>
 *   <li>Guaranteed audio cutoff on SKIP or screen exit, preventing board leakage</li>
 *   <li>16:9 widescreen presentation with cinematic metallic card framing</li>
 *   <li>Volumetric rays, dynamic particles, and glowing badges per player color</li>
 * </ul>
 */
public class PlayerIntroScreen extends InputAdapter implements Screen {

    public interface IntroCompleteListener {
        void onIntroComplete();
    }

    private static final int PARTICLE_COUNT = 60;

    // ── State ────────────────────────────────────────────────────────────────
    private final List<Player> players;
    private IntroCompleteListener listener;

    private ShapeRenderer shapeRenderer;
    private SpriteBatch   spriteBatch;
    private OrthographicCamera camera;
    private FitViewport   viewport;

    // Typography
    private BitmapFont titleFont;
    private BitmapFont loreFont;
    private BitmapFont badgeFont;
    private BitmapFont subFont;
    private BitmapFont skipBtnFont;
    private GlyphLayout glyphLayout;

    private int   currentPlayerIndex = 0;
    private float playerTimer  = 0f;
    private float totalTime    = 0f;

    // Dedicated Animal Video & Embedded Voice Player
    private final AnimalVideoPlayer videoPlayer = new AnimalVideoPlayer();

    // Dynamic Themed Ambient Particles
    private final float[] partX     = new float[PARTICLE_COUNT];
    private final float[] partY     = new float[PARTICLE_COUNT];
    private final float[] partVx    = new float[PARTICLE_COUNT];
    private final float[] partVy    = new float[PARTICLE_COUNT];
    private final float[] partSize  = new float[PARTICLE_COUNT];
    private final float[] partAlpha = new float[PARTICLE_COUNT];

    // Skip button rect
    private float skipX, skipY, skipW, skipH;

    public PlayerIntroScreen(List<Player> players) {
        this.players = players;
    }

    public void setIntroCompleteListener(IntroCompleteListener listener) {
        this.listener = listener;
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    @Override
    public void show() {
        camera   = ScreenScale.newCamera();
        viewport = ScreenScale.newViewport(camera);
        shapeRenderer = new ShapeRenderer();
        spriteBatch   = new SpriteBatch();
        glyphLayout   = new GlyphLayout();

        generateFonts();
        initParticles();

        // Responsive layout for SKIP button in top-right corner
        skipW = VW * 0.24f;
        skipH = VH * 0.046f;
        skipX = VW - skipW - VW * 0.045f;
        skipY = VH - skipH - VH * 0.024f;

        currentPlayerIndex = 0;
        playerTimer = 0f;
        beginPlayer();

        Gdx.input.setInputProcessor(this);
    }

    private void generateFonts() {
        disposeFonts();
        titleFont   = ScreenScale.font(VW * 0.088f, new Color(1f, 0.98f, 0.92f, 1f), true);
        loreFont    = ScreenScale.font(VW * 0.034f, new Color(0.86f, 0.84f, 0.92f, 1f), false);
        badgeFont   = ScreenScale.font(VW * 0.038f, new Color(1f, 0.88f, 0.35f, 1f), true);
        subFont     = ScreenScale.font(VW * 0.030f, new Color(0.68f, 0.65f, 0.78f, 1f), false);
        skipBtnFont = ScreenScale.font(VW * 0.036f, new Color(1f, 0.90f, 0.35f, 1f), true);
    }

    private void initParticles() {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            resetParticle(i, MathUtils.random(0f, VH));
        }
    }

    private void resetParticle(int i, float startY) {
        partX[i]     = MathUtils.random(VW * 0.05f, VW * 0.95f);
        partY[i]     = startY;
        partVx[i]    = MathUtils.random(-VW * 0.018f, VW * 0.018f);
        partVy[i]    = MathUtils.random(VH * 0.040f, VH * 0.110f);
        partSize[i]  = MathUtils.random(VW * 0.005f, VW * 0.014f);
        partAlpha[i] = MathUtils.random(0.30f, 0.85f);
    }

    private void beginPlayer() {
        if (currentPlayerIndex >= players.size()) return;
        playerTimer = 0f;
        Player player = players.get(currentPlayerIndex);
        videoPlayer.loadAnimal(player.getColor());
        videoPlayer.play();
    }

    // ── Render Loop ───────────────────────────────────────────────────────────

    @Override
    public void render(float delta) {
        totalTime   += delta;
        playerTimer += delta;
        videoPlayer.update(delta);

        // Advance when video playback finishes
        if (videoPlayer.isFinished() || (videoPlayer.getDuration() > 0f && playerTimer >= videoPlayer.getDuration() + 0.35f)) {
            advancePlayer();
            return;
        }

        if (currentPlayerIndex >= players.size()) return;

        Player player     = players.get(currentPlayerIndex);
        PlayerColor color = player.getColor();
        Color mc          = BoardRenderer.getPlayerColor(color);

        // ── Particles physics ──
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            partY[i] += partVy[i] * delta;
            partX[i] += (partVx[i] + MathUtils.sin(totalTime * 2.8f + i) * VW * 0.014f) * delta;
            if (partY[i] > VH + VW * 0.05f) {
                resetParticle(i, -VW * 0.05f);
            }
        }

        // ── Clear screen with deep cinematic midnight background ──
        Gdx.gl.glClearColor(0.025f, 0.020f, 0.055f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        viewport.apply();
        shapeRenderer.setProjectionMatrix(camera.combined);
        spriteBatch.setProjectionMatrix(camera.combined);

        float cx = VW / 2f;
        float cy = VH * 0.50f;

        // ── 1. Atmospheric Ambient Lighting & Rotating Volumetric Rays ──
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Ambient color wash
        shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, 0.16f));
        shapeRenderer.rect(0, 0, VW, VH);

        // Radial glowing aura behind video showcase
        float haloR = VW * 0.55f;
        float pulseA = 0.18f + 0.08f * MathUtils.sin(totalTime * 3.0f);
        shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, pulseA * 1.5f));
        shapeRenderer.circle(cx, cy, haloR * 0.35f);
        shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, pulseA * 0.9f));
        shapeRenderer.circle(cx, cy, haloR * 0.65f);
        shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, pulseA * 0.35f));
        shapeRenderer.circle(cx, cy, haloR);

        // Rotating volumetric cinematic light rays
        int rayCount = 14;
        float rayAlpha = 0.035f + 0.018f * MathUtils.sin(totalTime * 1.8f);
        for (int i = 0; i < rayCount; i++) {
            float angle = i * (360f / rayCount) + totalTime * 14f;
            float rx = cx + VW * 1.15f * MathUtils.cosDeg(angle);
            float ry = cy + VW * 1.15f * MathUtils.sinDeg(angle);
            shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, rayAlpha));
            shapeRenderer.triangle(cx - VW * 0.035f, cy, cx + VW * 0.035f, cy, rx, ry);
        }

        shapeRenderer.end();

        // ── 2. Video Frame Geometry (Preserves 16:9 Aspect Ratio) ──
        float videoW = Math.min(VW * 0.90f, 440f);
        float videoH = videoW / AnimalVideoPlayer.ASPECT_RATIO;
        float videoX = (VW - videoW) / 2f;
        float videoY = VH * 0.36f;

        // Video container shadow and backplate
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.55f));
        UiSkin.drawRR(shapeRenderer, videoX + 4, videoY - 4, videoW, videoH, VW * 0.020f);
        shapeRenderer.setColor(new Color(0.04f, 0.03f, 0.09f, 0.90f));
        UiSkin.drawRR(shapeRenderer, videoX, videoY, videoW, videoH, VW * 0.020f);
        shapeRenderer.end();

        // Render actual 24fps Gemini AI Video Frame
        Texture currentFrame = videoPlayer.getCurrentTexture();
        if (currentFrame != null) {
            spriteBatch.begin();
            spriteBatch.setColor(Color.WHITE);
            spriteBatch.draw(currentFrame, videoX, videoY, videoW, videoH);
            spriteBatch.end();
        }

        // ── 3. Golden Metallic Border Frame & Corner Brackets ──
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        Gdx.gl.glLineWidth(2.5f);
        // Outer gold border
        shapeRenderer.setColor(new Color(1f, 0.85f, 0.35f, 0.90f));
        shapeRenderer.rect(videoX, videoY, videoW, videoH);

        // Inner player-color border accent
        shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, 0.70f));
        shapeRenderer.rect(videoX + 2, videoY + 2, videoW - 4, videoH - 4);
        Gdx.gl.glLineWidth(1f);
        shapeRenderer.end();

        // Corner decorative brackets
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        float brk = VW * 0.030f;
        float brkThick = VW * 0.007f;
        shapeRenderer.setColor(new Color(1f, 0.90f, 0.40f, 1f));
        // Bottom-Left
        shapeRenderer.rect(videoX, videoY, brk, brkThick);
        shapeRenderer.rect(videoX, videoY, brkThick, brk);
        // Bottom-Right
        shapeRenderer.rect(videoX + videoW - brk, videoY, brk, brkThick);
        shapeRenderer.rect(videoX + videoW - brkThick, videoY, brkThick, brk);
        // Top-Left
        shapeRenderer.rect(videoX, videoY + videoH - brkThick, brk, brkThick);
        shapeRenderer.rect(videoX, videoY + videoH - brk, brkThick, brk);
        // Top-Right
        shapeRenderer.rect(videoX + videoW - brk, videoY + videoH - brkThick, brk, brkThick);
        shapeRenderer.rect(videoX + videoW - brkThick, videoY + videoH - brk, brkThick, brk);

        // Themed particles floating over card
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float a = partAlpha[i];
            if (i % 3 == 0) {
                shapeRenderer.setColor(new Color(1f, 0.90f, 0.40f, a));
            } else {
                shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, a));
            }
            shapeRenderer.circle(partX[i], partY[i], partSize[i]);
        }

        // ── 4. Video Playback Progress Bar ──
        float barH = VH * 0.007f;
        float barY = videoY - barH - VH * 0.014f;
        shapeRenderer.setColor(new Color(0.12f, 0.10f, 0.22f, 0.70f));
        UiSkin.drawRR(shapeRenderer, videoX, barY, videoW, barH, barH / 2f);

        float progress = videoPlayer.getProgress();
        if (progress > 0.01f) {
            shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, 1.0f));
            UiSkin.drawRR(shapeRenderer, videoX, barY, videoW * progress, barH, barH / 2f);
        }

        // ── 5. SKIP >> Button Rendering ──
        float skipPulse = 0.85f + 0.15f * MathUtils.sin(totalTime * 4.0f);
        shapeRenderer.setColor(new Color(0.08f, 0.05f, 0.16f, 0.92f));
        UiSkin.drawRR(shapeRenderer, skipX, skipY, skipW, skipH, skipH / 2f);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        Gdx.gl.glLineWidth(2f);
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.28f, skipPulse));
        UiSkin.drawRR(shapeRenderer, skipX, skipY, skipW, skipH, skipH / 2f);
        Gdx.gl.glLineWidth(1f);
        shapeRenderer.end();

        // ── 6. Bottom Progress Dots ──
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        float dotSpacing = VW * 0.060f;
        float dotsStartX = VW / 2f - (players.size() - 1) * dotSpacing / 2f;
        float dotY       = VH * 0.040f;
        for (int i = 0; i < players.size(); i++) {
            Color dc = BoardRenderer.getPlayerColor(players.get(i).getColor());
            if (i == currentPlayerIndex) {
                shapeRenderer.setColor(new Color(dc.r, dc.g, dc.b, 1f));
                shapeRenderer.circle(dotsStartX + i * dotSpacing, dotY, VW * 0.016f);
                shapeRenderer.setColor(new Color(1f, 0.90f, 0.40f, 0.60f));
                shapeRenderer.circle(dotsStartX + i * dotSpacing, dotY, VW * 0.022f);
            } else if (i < currentPlayerIndex) {
                shapeRenderer.setColor(new Color(dc.r, dc.g, dc.b, 0.60f));
                shapeRenderer.circle(dotsStartX + i * dotSpacing, dotY, VW * 0.012f);
            } else {
                shapeRenderer.setColor(new Color(0.35f, 0.32f, 0.45f, 0.60f));
                shapeRenderer.circle(dotsStartX + i * dotSpacing, dotY, VW * 0.011f);
            }
        }
        shapeRenderer.end();

        // ── 7. Polished Cinematic Typography & Lore ──
        spriteBatch.begin();

        // "SKIP >>" button text
        skipBtnFont.setColor(new Color(1f, 0.88f, 0.35f, skipPulse));
        glyphLayout.setText(skipBtnFont, "SKIP >>");
        skipBtnFont.draw(spriteBatch, "SKIP >>",
                skipX + (skipW - glyphLayout.width) / 2f,
                skipY + skipH / 2f + glyphLayout.height / 2f);

        // Player Badge
        badgeFont.setColor(new Color(mc.r, mc.g, mc.b, 1f));
        String badgeText = "PLAYER " + (currentPlayerIndex + 1) + "  •  " + color.name();
        glyphLayout.setText(badgeFont, badgeText);
        badgeFont.draw(spriteBatch, badgeText,
                (VW - glyphLayout.width) / 2f,
                videoY + videoH + VH * 0.160f);

        // 3D Animal Title (e.g. "THE LION")
        String animalTitle = AnimalVideoPlayer.getAnimalTitle(color);
        titleFont.setColor(new Color(1f, 0.98f, 0.92f, 1f));
        glyphLayout.setText(titleFont, animalTitle);
        titleFont.draw(spriteBatch, animalTitle,
                (VW - glyphLayout.width) / 2f,
                videoY + videoH + VH * 0.110f);

        // Mythical Lore
        String loreText = AnimalVideoPlayer.getAnimalLore(color);
        loreFont.setColor(new Color(0.86f, 0.84f, 0.92f, 0.90f));
        glyphLayout.setText(loreFont, loreText);
        loreFont.draw(spriteBatch, loreText,
                (VW - glyphLayout.width) / 2f,
                videoY + videoH + VH * 0.055f);

        // Subtitle hint at bottom
        subFont.setColor(new Color(0.68f, 0.65f, 0.78f, 0.80f));
        String hint = "Tap screen to skip   •   [SKIP >>] to battle";
        glyphLayout.setText(subFont, hint);
        subFont.draw(spriteBatch, hint, (VW - glyphLayout.width) / 2f, VH * 0.075f);

        spriteBatch.end();
    }

    private void advancePlayer() {
        videoPlayer.stop();
        currentPlayerIndex++;
        playerTimer = 0f;
        if (currentPlayerIndex >= players.size()) {
            finishIntro();
        } else {
            beginPlayer();
        }
    }

    private void skipAll() {
        AudioManager.getInstance().playButtonClick();
        finishIntro();
    }

    private void finishIntro() {
        // Completely stop video player and audio before transitioning to game
        videoPlayer.stop();
        videoPlayer.dispose();
        AudioManager.getInstance().stopMusic();
        AudioManager.getInstance().playGameMusic();
        if (listener != null) {
            listener.onIntroComplete();
        }
    }

    // ── Input Handling ────────────────────────────────────────────────────────

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector3 touch = ScreenScale.unproject(viewport, screenX, screenY);

        // Check SKIP >> button hit
        if (touch.x >= skipX && touch.x <= skipX + skipW &&
            touch.y >= skipY && touch.y <= skipY + skipH) {
            skipAll();
            return true;
        }

        // Tap anywhere else advances to next animal
        advancePlayer();
        return true;
    }

    // ── Screen Lifecycle ──────────────────────────────────────────────────────

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void pause()  { videoPlayer.stop(); }
    @Override public void resume() { }
    @Override public void hide()   { dispose(); }

    private void disposeFonts() {
        if (titleFont   != null) { titleFont.dispose();   titleFont = null; }
        if (loreFont    != null) { loreFont.dispose();    loreFont = null; }
        if (badgeFont   != null) { badgeFont.dispose();   badgeFont = null; }
        if (subFont     != null) { subFont.dispose();     subFont = null; }
        if (skipBtnFont != null) { skipBtnFont.dispose(); skipBtnFont = null; }
    }

    @Override
    public void dispose() {
        // Guarantee video player and embedded voice audio are completely stopped and freed
        videoPlayer.stop();
        videoPlayer.dispose();
        AudioManager.getInstance().stopMusic();

        if (shapeRenderer != null) { shapeRenderer.dispose(); shapeRenderer = null; }
        if (spriteBatch   != null) { spriteBatch.dispose();   spriteBatch = null; }
        disposeFonts();
    }
}
