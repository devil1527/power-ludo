package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.hiddenpower.ludo.HiddenPowersLudo;
import com.hiddenpower.ludo.audio.AudioManager;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;

import static com.hiddenpower.ludo.render.ScreenScale.VH;
import static com.hiddenpower.ludo.render.ScreenScale.VW;

/**
 * About screen displaying game lore, version, fair-play rules, and credits.
 */
public class AboutScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont, subFont, headFont, bodyFont, backFont;
    private GlyphLayout glyphLayout;

    private float stateTime = 0f;
    private float backX, backY, backW, backH;

    public AboutScreen(HiddenPowersLudo game) {
        this.game = game;
    }

    @Override
    public void show() {
        camera = ScreenScale.newCamera();
        viewport = ScreenScale.newViewport(camera);
        shapeRenderer = new ShapeRenderer();
        spriteBatch = new SpriteBatch();
        glyphLayout = new GlyphLayout();

        titleFont = ScreenScale.font(VW * 0.082f, new Color(1f, 0.88f, 0.28f, 1f), true);
        subFont   = ScreenScale.font(VW * 0.035f, new Color(0.70f, 0.68f, 0.82f, 1f), false);
        headFont  = ScreenScale.font(VW * 0.040f, new Color(1f, 0.82f, 0.35f, 1f), true);
        bodyFont  = ScreenScale.font(VW * 0.029f, new Color(0.85f, 0.82f, 0.94f, 0.95f), false);
        backFont  = ScreenScale.font(VW * 0.033f, new Color(0.85f, 0.80f, 0.95f, 1f), false);

        layout();
        Gdx.input.setInputProcessor(this);
    }

    private void layout() {
        backX = VW * 0.04f;
        backY = VH - VH * 0.070f;
        backW = VW * 0.22f;
        backH = VH * 0.050f;
    }

    @Override
    public void render(float delta) {
        stateTime += delta;

        Gdx.gl.glClearColor(0.04f, 0.03f, 0.10f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        viewport.apply();
        shapeRenderer.setProjectionMatrix(camera.combined);
        spriteBatch.setProjectionMatrix(camera.combined);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Background glow
        float breathe = 0.03f + 0.015f * MathUtils.sin(stateTime);
        shapeRenderer.setColor(new Color(0.15f, 0.08f, 0.32f, breathe * 2f));
        shapeRenderer.circle(VW / 2f, VH * 0.50f, VW * 0.70f);

        // Back button
        shapeRenderer.setColor(new Color(0.14f, 0.11f, 0.28f, 0.85f));
        UiSkin.drawRR(shapeRenderer, backX, backY, backW, backH, VW * 0.020f);
        shapeRenderer.setColor(new Color(0.70f, 0.65f, 0.85f, 0.7f));
        float arrowCX = backX + backW * 0.22f, arrowCY = backY + backH / 2f, arrowH = backH * 0.35f;
        shapeRenderer.triangle(arrowCX, arrowCY, arrowCX + VW * 0.025f, arrowCY + arrowH, arrowCX + VW * 0.025f, arrowCY - arrowH);

        // Glass panel
        float pw = VW * 0.88f;
        float ph = VH * 0.72f;
        float px = (VW - pw) / 2f;
        float py = VH * 0.12f;

        shapeRenderer.setColor(new Color(0.09f, 0.07f, 0.19f, 0.95f));
        UiSkin.drawRR(shapeRenderer, px, py, pw, ph, VW * 0.030f);
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.22f, 0.6f));
        shapeRenderer.rect(px + VW * 0.04f, py + ph - VH * 0.003f, pw - VW * 0.08f, VH * 0.003f);

        shapeRenderer.end();

        spriteBatch.begin();

        // Title
        glyphLayout.setText(titleFont, "POWER LUDO");
        titleFont.draw(spriteBatch, "POWER LUDO", (VW - glyphLayout.width) / 2f, VH * 0.94f);

        // Back button text
        backFont.draw(spriteBatch, "BACK", backX + VW * 0.070f, backY + backH / 2f + VH * 0.010f);

        // Content
        float cy = py + ph - VH * 0.045f;
        float cx = px + VW * 0.045f;

        headFont.draw(spriteBatch, "THE EXPERIENCE", cx, cy);
        cy -= VH * 0.035f;
        bodyFont.draw(spriteBatch, "Power Ludo is a modern, high-stakes reimagining\nof the world-renowned board game. Combining traditional\ndice strategy with hidden tactical superpower abilities,\nevery match is filled with suspense and dynamic turnarounds.", cx, cy);

        cy -= VH * 0.120f;
        headFont.draw(spriteBatch, "FOUR ANIMAL REALMS", cx, cy);
        cy -= VH * 0.035f;
        bodyFont.draw(spriteBatch, "Red Lion  --  Strength and ferocity\nBlue Elephant  --  Impenetrable endurance\nGreen Eagle  --  Swift and agile strikes\nYellow Horse  --  Lightning speed and gallop", cx, cy);

        cy -= VH * 0.120f;
        headFont.draw(spriteBatch, "FAIR PLAY & INTEGRITY", cx, cy);
        cy -= VH * 0.035f;
        bodyFont.draw(spriteBatch, "All dice rolls utilize cryptographic entropy.\nPower activations follow deterministic rule conditions\nwith no pay-to-win mechanics.", cx, cy);

        cy -= VH * 0.110f;
        headFont.draw(spriteBatch, "RELEASE VERSION", cx, cy);
        cy -= VH * 0.035f;
        bodyFont.draw(spriteBatch, "Power Ludo v1.0.0 (Release Edition)\nEngine: LibGDX / Java 17\nPlatform: Mobile & Desktop LWJGL3", cx, cy);

        cy -= VH * 0.100f;
        subFont.draw(spriteBatch, "Created with passion for strategic board gaming.", cx, cy);

        spriteBatch.end();
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector3 t = ScreenScale.unproject(viewport, screenX, screenY);
        if (t.x >= backX && t.x <= backX + backW && t.y >= backY && t.y <= backY + backH) {
            AudioManager.getInstance().playButtonClick();
            game.showMainMenu();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
            AudioManager.getInstance().playButtonClick();
            game.showMainMenu();
            return true;
        }
        return false;
    }

    @Override public void resize(int w, int h) { viewport.update(w, h, true); }
    @Override public void pause()  { }
    @Override public void resume() { }
    @Override public void hide()   { dispose(); }

    @Override
    public void dispose() {
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (spriteBatch   != null) spriteBatch.dispose();
        if (titleFont     != null) titleFont.dispose();
        if (subFont       != null) subFont.dispose();
        if (headFont      != null) headFont.dispose();
        if (bodyFont      != null) bodyFont.dispose();
        if (backFont      != null) backFont.dispose();
    }
}
