package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.InputAdapter;
import com.hiddenpower.ludo.HiddenPowersLudo;

/**
 * Main menu screen: game title and a "New Game" button.
 * Dark wood theme consistent with the rest of the game.
 * <p>Requirements: 1.1</p>
 */
public class MainMenuScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont;
    private BitmapFont buttonFont;
    private BitmapFont subFont;

    private int screenWidth = 800;
    private int screenHeight = 800;

    // New Game button rect [x, y, w, h] in world coords (y from bottom)
    private float btnX, btnY, btnW, btnH;

    public MainMenuScreen(HiddenPowersLudo game) {
        this.game = game;
    }

    @Override
    public void show() {
        shapeRenderer = new ShapeRenderer();
        spriteBatch = new SpriteBatch();
        titleFont = new BitmapFont();
        titleFont.getData().setScale(2.4f);
        buttonFont = new BitmapFont();
        buttonFont.getData().setScale(1.4f);
        subFont = new BitmapFont();
        subFont.getData().setScale(1.0f);

        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();
        layoutButton();

        Gdx.input.setInputProcessor(this);
    }

    private void layoutButton() {
        btnW = Math.min(320f, screenWidth * 0.6f);
        btnH = 70f;
        btnX = (screenWidth - btnW) / 2f;
        btnY = screenHeight * 0.32f;
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.20f, 0.12f, 0.05f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // Decorative background stripes
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < 40; i++) {
            float y = i * 22f;
            float shade = (i % 2 == 0) ? 0.24f : 0.16f;
            shapeRenderer.setColor(new Color(shade + 0.06f, shade, 0.04f, 0.4f));
            shapeRenderer.rect(0, y, screenWidth, 11f);
        }

        // Title plate
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.35f));
        shapeRenderer.rect((screenWidth - 520f) / 2f + 5, screenHeight * 0.62f - 5, 520f, 130f);
        shapeRenderer.setColor(new Color(0.30f, 0.19f, 0.08f, 0.95f));
        shapeRenderer.rect((screenWidth - 520f) / 2f, screenHeight * 0.62f, 520f, 130f);

        // Button
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.35f));
        shapeRenderer.rect(btnX + 4, btnY - 4, btnW, btnH);
        shapeRenderer.setColor(new Color(0.85f, 0.70f, 0.25f, 1f));
        shapeRenderer.rect(btnX, btnY, btnW, btnH);
        shapeRenderer.setColor(new Color(0.95f, 0.82f, 0.35f, 1f));
        shapeRenderer.rect(btnX + 3, btnY + 3, btnW - 6, btnH - 6);
        shapeRenderer.end();

        spriteBatch.begin();
        titleFont.setColor(new Color(0.95f, 0.82f, 0.35f, 1f));
        titleFont.draw(spriteBatch, "HIDDEN POWERS", (screenWidth - 520f) / 2f + 40, screenHeight * 0.62f + 105);
        titleFont.setColor(new Color(0.92f, 0.88f, 0.80f, 1f));
        titleFont.draw(spriteBatch, "LUDO", screenWidth / 2f - 55, screenHeight * 0.62f + 55);

        subFont.setColor(new Color(0.80f, 0.75f, 0.65f, 1f));
        subFont.draw(spriteBatch, "Local multiplayer - 2 to 4 players", screenWidth / 2f - 130, screenHeight * 0.55f);

        buttonFont.setColor(new Color(0.15f, 0.10f, 0.03f, 1f));
        buttonFont.draw(spriteBatch, "NEW GAME", btnX + btnW / 2f - 62, btnY + btnH / 2f + 10);
        spriteBatch.end();
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        float worldY = screenHeight - screenY;
        if (screenX >= btnX && screenX <= btnX + btnW && worldY >= btnY && worldY <= btnY + btnH) {
            game.setScreen(new GameSetupScreen(game));
            return true;
        }
        return false;
    }

    @Override
    public void resize(int width, int height) {
        this.screenWidth = width;
        this.screenHeight = height;
        layoutButton();
    }

    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { }

    @Override
    public void dispose() {
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (spriteBatch != null) spriteBatch.dispose();
        if (titleFont != null) titleFont.dispose();
        if (buttonFont != null) buttonFont.dispose();
        if (subFont != null) subFont.dispose();
    }
}