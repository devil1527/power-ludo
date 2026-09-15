package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.render.BoardRenderer;
import com.hiddenpower.ludo.render.Fonts;
import com.hiddenpower.ludo.render.PieceRenderer;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;
import com.hiddenpower.ludo.audio.AudioManager;

import java.util.List;

/**
 * Dramatic full-screen player introduction — three phases per player:
 * <ol>
 *   <li><b>APPEAR</b> (0–0.6s): animal blasts in from tiny → full size with shockwave rings</li>
 *   <li><b>ROAR</b>  (0.6–1.4s): screen-shake, colour flash, ROAR text slams in</li>
 *   <li><b>SETTLE</b>(1.4–2.8s): gentle breathing bounce, all text fades to clear read</li>
 * </ol>
 * Tap anywhere to skip to the next player.  Auto-advances then calls {@link IntroCompleteListener}.
 */
public class PlayerIntroScreen extends InputAdapter implements Screen {

    public interface IntroCompleteListener {
        void onIntroComplete();
    }

    // ── Timing ──────────────────────────────────────────────────────────────
    private static final float APPEAR_END  = 0.60f;
    private static final float ROAR_END    = 1.40f;
    private static final float DISPLAY_END = 2.80f;

    private static final int PARTICLE_COUNT = 70;

    // ── State ────────────────────────────────────────────────────────────────
    private final List<Player> players;
    private IntroCompleteListener listener;

    private ShapeRenderer shapeRenderer;
    private SpriteBatch   spriteBatch;
    private BitmapFont    titleFont;   // "THE LION"
    private BitmapFont    roarFont;    // "ROAR!"
    private BitmapFont    nameFont;    // "RED"
    private BitmapFont    subFont;     // "Player 1 of 4"
    private GlyphLayout   glyphLayout;

    private int   currentPlayerIndex = 0;
    private float playerTimer  = 0f;
    private float totalTime    = 0f;

    private int screenWidth  = 800;
    private int screenHeight = 800;

    // ── Particles ────────────────────────────────────────────────────────────
    private final float[] pX    = new float[PARTICLE_COUNT];
    private final float[] pY    = new float[PARTICLE_COUNT];
    private final float[] pVx   = new float[PARTICLE_COUNT];
    private final float[] pVy   = new float[PARTICLE_COUNT];
    private final float[] pSize = new float[PARTICLE_COUNT];
    private final float[] pLife = new float[PARTICLE_COUNT];

    // ── Shockwave rings (appear phase) ────────────────────────────────────────
    private static final int RING_COUNT = 4;
    private final float[] ringRadius = new float[RING_COUNT];
    private final float[] ringLife   = new float[RING_COUNT];

    // ── Screen shake (roar phase) ─────────────────────────────────────────────
    private float shakeX = 0f, shakeY = 0f;
    private float shakeMag = 0f;

    /** Tracks whether we have already played the roar SFX for the current player. */
    private boolean roarPlayed = false;

    public PlayerIntroScreen(List<Player> players) {
        this.players = players;
    }

    public void setIntroCompleteListener(IntroCompleteListener listener) {
        this.listener = listener;
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    @Override
    public void show() {
        shapeRenderer = new ShapeRenderer();
        spriteBatch   = new SpriteBatch();
        glyphLayout   = new GlyphLayout();

        screenWidth  = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();
        ScreenScale.update(screenWidth, screenHeight);
        generateFonts();

        currentPlayerIndex = 0;
        playerTimer = 0f;
        beginPlayer();

        Gdx.input.setInputProcessor(this);
        // Stop menu music; game music plays after all intros complete
        AudioManager.getInstance().stopMusic();
    }

    private void generateFonts() {
        if (titleFont != null) titleFont.dispose();
        if (roarFont  != null) roarFont.dispose();
        if (nameFont  != null) nameFont.dispose();
        if (subFont   != null) subFont.dispose();
        titleFont = Fonts.generate(ScreenScale.sp(60), new Color(1f, 1f, 1f, 1f), true);
        roarFont  = Fonts.generate(ScreenScale.sp(88), new Color(1f, 0.92f, 0.20f, 1f), true);
        nameFont  = Fonts.generate(ScreenScale.sp(32), new Color(1f, 0.88f, 0.28f, 1f), true);
        subFont   = Fonts.generate(ScreenScale.sp(16), new Color(0.68f, 0.66f, 0.80f, 1f), false);
    }

    /** Called each time a new player intro starts. */
    private void beginPlayer() {
        spawnParticles();
        launchRings();
        shakeX = 0; shakeY = 0; shakeMag = 0;
        roarPlayed = false;   // reset so the roar plays once per player
    }

    private void spawnParticles() {
        float cx = screenWidth / 2f;
        float cy = screenHeight * 0.50f;
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pX[i] = cx;
            pY[i] = cy;
            float angle = MathUtils.random(0f, 360f);
            float speed = MathUtils.random(120f, 420f);
            pVx[i] = speed * MathUtils.cosDeg(angle);
            pVy[i] = speed * MathUtils.sinDeg(angle);
            pSize[i] = MathUtils.random(3f, 9f);
            pLife[i] = 1f;
        }
    }

    private void launchRings() {
        for (int i = 0; i < RING_COUNT; i++) {
            ringRadius[i] = i * 18f;   // staggered start radii
            ringLife[i]   = 1f;
        }
    }

    // ── Render ────────────────────────────────────────────────────────────────

    @Override
    public void render(float delta) {
        totalTime   += delta;
        playerTimer += delta;

        if (playerTimer >= DISPLAY_END) {
            advancePlayer();
            return;
        }

        if (currentPlayerIndex >= players.size()) return;

        Player player     = players.get(currentPlayerIndex);
        PlayerColor color = player.getColor();
        Color mc          = BoardRenderer.getPlayerColor(color);
        float t           = playerTimer;            // time within this player's slot

        // ── Phase detection ──
        boolean appearing = t < APPEAR_END;
        boolean roaring   = t >= APPEAR_END && t < ROAR_END;
        boolean settling  = t >= ROAR_END;

        // ── Physics ──
        // Particles
        float particleFade = 1f - (t / DISPLAY_END);
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pX[i]  += pVx[i] * delta;
            pY[i]  += pVy[i] * delta;
            pVx[i] *= 0.96f;
            pVy[i] *= 0.96f;
            pLife[i] = Math.max(0f, particleFade - 0.1f);
        }
        // Shockwave rings (appear phase only)
        float ringSpeed = screenWidth * 1.1f;
        for (int i = 0; i < RING_COUNT; i++) {
            ringRadius[i] += ringSpeed * delta;
            ringLife[i]    = Math.max(0f, 1f - ringRadius[i] / (screenWidth * 0.9f));
        }
        // Screen shake (roar phase)
        if (roaring) {
            // Play roar SFX exactly once, right at the start of the roar phase
            if (!roarPlayed) {
                AudioManager.getInstance().playRoar(color);
                roarPlayed = true;
            }
            float roarT = (t - APPEAR_END) / (ROAR_END - APPEAR_END);
            shakeMag = 14f * (1f - roarT);   // decays over roar phase
            shakeX   = shakeMag * MathUtils.random(-1f, 1f);
            shakeY   = shakeMag * MathUtils.random(-1f, 1f);
        } else {
            shakeX = 0; shakeY = 0; shakeMag = 0;
        }

        // ── Clear ──
        Gdx.gl.glClearColor(0.02f, 0.01f, 0.06f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        float cx = screenWidth  / 2f + shakeX;
        float cy = screenHeight * 0.50f + shakeY;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // ── 1. Full-screen colour wash (fills early then fades) ──
        float washAlpha;
        if (appearing) {
            washAlpha = 0.28f * (t / APPEAR_END);
        } else if (roaring) {
            float rt = (t - APPEAR_END) / (ROAR_END - APPEAR_END);
            washAlpha = 0.28f + 0.22f * (1f - rt);   // flash bright during roar
        } else {
            float st = (t - ROAR_END) / (DISPLAY_END - ROAR_END);
            washAlpha = 0.10f - 0.05f * st;
        }
        washAlpha = Math.max(0f, washAlpha);
        shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, washAlpha));
        shapeRenderer.rect(0, 0, screenWidth, screenHeight);

        // ── 2. Deep radial glow centred on animal ──
        float glowR = screenWidth * 0.55f;
        float glowA = 0.12f + 0.08f * MathUtils.sin(totalTime * 2.8f);
        shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, glowA * 2.2f));
        shapeRenderer.circle(cx, cy, glowR * 0.28f);
        shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, glowA * 1.4f));
        shapeRenderer.circle(cx, cy, glowR * 0.55f);
        shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, glowA));
        shapeRenderer.circle(cx, cy, glowR);

        // ── 3. Spinning light rays ──
        int rayCount = 12;
        float rayAlpha = 0.045f + 0.02f * MathUtils.sin(totalTime * 1.8f);
        for (int i = 0; i < rayCount; i++) {
            float angle = i * 360f / rayCount + totalTime * 22f;
            float rx = cx + screenWidth * MathUtils.cosDeg(angle);
            float ry = cy + screenWidth * MathUtils.sinDeg(angle);
            shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, rayAlpha));
            shapeRenderer.triangle(cx - 15, cy, cx + 15, cy, rx, ry);
        }

        // ── 4. Shockwave rings (appear phase) ──
        shapeRenderer.end();
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        for (int i = 0; i < RING_COUNT; i++) {
            if (ringLife[i] <= 0f) continue;
            shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, ringLife[i] * 0.6f));
            shapeRenderer.circle(cx, cy, ringRadius[i]);
            shapeRenderer.setColor(new Color(1f, 1f, 1f, ringLife[i] * 0.25f));
            shapeRenderer.circle(cx, cy, ringRadius[i] - 4f);
        }
        shapeRenderer.end();
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // ── 5. Particles ──
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            if (pLife[i] <= 0) continue;
            float alpha = pLife[i] * 0.85f;
            // Alternate: player colour vs gold sparkle
            if (i % 4 == 0) {
                shapeRenderer.setColor(new Color(1f, 0.90f, 0.25f, alpha * 0.8f));
            } else {
                shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, alpha));
            }
            shapeRenderer.circle(pX[i], pY[i], pSize[i] * pLife[i]);
        }

        // ── 6. Animal token — zoom in then breathe ──
        float maxSize = Math.min(screenWidth, screenHeight) * 0.32f;
        float animalSize;
        if (appearing) {
            float ease = t / APPEAR_END;
            ease = ease * ease * (3f - 2f * ease);   // smoothstep
            animalSize = maxSize * ease;
        } else if (roaring) {
            float rt = (t - APPEAR_END) / (ROAR_END - APPEAR_END);
            // Slam: overshoot then pull back
            animalSize = maxSize * (1f + 0.18f * (1f - rt));
        } else {
            float bounce = 1f + 0.025f * MathUtils.sin(totalTime * 3.8f);
            animalSize = maxSize * bounce;
        }

        PieceRenderer.drawLargeAnimal(shapeRenderer, cx, cy, animalSize, color);

        // ── 7. Roar flash overlay ──
        if (roaring) {
            float rt = (t - APPEAR_END) / (ROAR_END - APPEAR_END);
            float flashAlpha = 0.35f * (1f - rt) * (1f - rt);
            shapeRenderer.setColor(new Color(1f, 1f, 1f, flashAlpha));
            shapeRenderer.rect(0, 0, screenWidth, screenHeight);
        }

        // ── 8. Bottom & top accent strips ──
        shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, 0.50f));
        shapeRenderer.rect(0, 0, screenWidth, 5f);
        shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, 0.18f));
        shapeRenderer.rect(0, 0, screenWidth, 70f);
        shapeRenderer.setColor(new Color(mc.r, mc.g, mc.b, 0.25f));
        shapeRenderer.rect(0, screenHeight - 5f, screenWidth, 5f);

        // ── 9. Progress dots ──
        float dotSpacing = 28f;
        float dotsX = screenWidth / 2f - (players.size() - 1) * dotSpacing / 2f;
        for (int i = 0; i < players.size(); i++) {
            Color dc = BoardRenderer.getPlayerColor(players.get(i).getColor());
            if (i == currentPlayerIndex) {
                shapeRenderer.setColor(new Color(dc.r, dc.g, dc.b, 0.95f));
                shapeRenderer.circle(dotsX + i * dotSpacing, 28f, 7f);
            } else if (i < currentPlayerIndex) {
                shapeRenderer.setColor(new Color(dc.r, dc.g, dc.b, 0.55f));
                shapeRenderer.circle(dotsX + i * dotSpacing, 28f, 5f);
            } else {
                shapeRenderer.setColor(new Color(0.32f, 0.30f, 0.42f, 0.55f));
                shapeRenderer.circle(dotsX + i * dotSpacing, 28f, 5f);
            }
        }

        shapeRenderer.end();

        // ── Text ──
        spriteBatch.begin();

        // "THE LION" — fades in during appear phase
        float titleAlpha = Math.min(1f, t / APPEAR_END * 2.5f);
        String animalTitle = getAnimalTitle(color);
        titleFont.setColor(new Color(1f, 1f, 1f, titleAlpha));
        glyphLayout.setText(titleFont, animalTitle);
        titleFont.draw(spriteBatch, animalTitle,
                (screenWidth - glyphLayout.width) / 2f,
                screenHeight * 0.88f + shakeY * 0.3f);

        // "RED" colour label — slightly below title
        nameFont.setColor(new Color(mc.r, mc.g, mc.b, titleAlpha));
        String colorLabel = color.name();
        glyphLayout.setText(nameFont, colorLabel);
        nameFont.draw(spriteBatch, colorLabel,
                (screenWidth - glyphLayout.width) / 2f,
                screenHeight * 0.88f - 66f + shakeY * 0.3f);

        // "ROAR!" — slams in during roar phase, fades out
        if (t >= APPEAR_END) {
            float roarT = Math.min(1f, (t - APPEAR_END) / 0.15f);   // slam in over 0.15s
            float roarFade;
            if (t < ROAR_END) {
                float rt = (t - APPEAR_END) / (ROAR_END - APPEAR_END);
                roarFade = roarT * (1f - rt * 0.5f);
            } else {
                float st = (t - ROAR_END) / 0.25f;
                roarFade = Math.max(0f, 1f - st);
            }
            if (roarFade > 0.01f) {
                String roarText = getRoarText(color);
                // Scale trick: draw slightly offset for outline effect
                roarFont.setColor(new Color(0f, 0f, 0f, roarFade * 0.6f));
                glyphLayout.setText(roarFont, roarText);
                float roarX = (screenWidth - glyphLayout.width) / 2f;
                float roarY = screenHeight * 0.20f + shakeY;
                roarFont.draw(spriteBatch, roarText, roarX + 3, roarY - 3);
                roarFont.setColor(new Color(1f, 0.92f, 0.18f, roarFade));
                roarFont.draw(spriteBatch, roarText, roarX, roarY);
            }
        }

        // "Player X of Y" — bottom subtitle
        subFont.setColor(new Color(0.60f, 0.58f, 0.72f, 0.80f));
        String subtitle = "Player " + (currentPlayerIndex + 1) + " of " + players.size() + "   •   Tap to skip";
        glyphLayout.setText(subFont, subtitle);
        subFont.draw(spriteBatch, subtitle, (screenWidth - glyphLayout.width) / 2f, 52f);

        spriteBatch.end();
    }

    private void advancePlayer() {
        currentPlayerIndex++;
        playerTimer = 0f;
        if (currentPlayerIndex >= players.size()) {
            AudioManager.getInstance().playGameMusic();
            if (listener != null) listener.onIntroComplete();
        } else {
            beginPlayer();
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String getAnimalTitle(PlayerColor color) {
        switch (color) {
            case RED:    return "THE LION";
            case BLUE:   return "THE ELEPHANT";
            case GREEN:  return "THE EAGLE";
            case YELLOW: return "THE HORSE";
            default:     return "";
        }
    }

    private String getRoarText(PlayerColor color) {
        switch (color) {
            case RED:    return "ROAR!";
            case BLUE:   return "TRUMPET!";
            case GREEN:  return "SCREECH!";
            case YELLOW: return "NEIGH!";
            default:     return "ROAR!";
        }
    }

    // ── Input ─────────────────────────────────────────────────────────────────

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        advancePlayer();
        return true;
    }

    // ── Screen lifecycle ──────────────────────────────────────────────────────

    @Override public void resize(int w, int h) {
        screenWidth = w; screenHeight = h;
        ScreenScale.update(w, h);
        generateFonts();
    }
    @Override public void pause()  { }
    @Override public void resume() { }
    @Override public void hide()   { dispose(); }

    @Override
    public void dispose() {
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (spriteBatch   != null) spriteBatch.dispose();
        if (titleFont     != null) titleFont.dispose();
        if (roarFont      != null) roarFont.dispose();
        if (nameFont      != null) nameFont.dispose();
        if (subFont       != null) subFont.dispose();
    }
}
