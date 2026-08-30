package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.hiddenpower.ludo.HiddenPowersLudo;

/**
 * Game setup screen: choose the number of players (2, 3, or 4).
 * <p>Requirements: 1.1, 1.4</p>
 */
public class GameSetupScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont;
    private BitmapFont bigFont;
    private BitmapFont font;

    private int screenWidth = 800;
    private int screenHeight = 800;
    private int selectedCount = 4;

    private final float[][] optionRects = new float[3][4];
    private float startX, startY, startW, startH;

    public GameSetupScreen(HiddenPowersLudo game) {
        this.game = game;
    }

    @Override
    public void show() {
        shapeRenderer = new ShapeRenderer();
        spriteBatch = new SpriteBatch();
        titleFont = new BitmapFont();
        titleFont.getData().setScale(1.8f);
        bigFont = new BitmapFont();
        bigFont.getData().setScale(2.4f);
        font = new BitmapFont();
        font.getData().setScale(1.2f);

        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();
        layout();
        Gdx.input.setInputProcessor(this);
    }

    private void layout() {
        float optSize = 110f;
        float gap = 40f;
        float totalW = optSize * 3 + gap * 2;
        float ox = (screenWidth - totalW) / 2f;
        float oy = screenHeight * 0.45f;
        for (int i = 0; i < 3; i++) {
            optionRects[i][0] = ox + i * (optSize + gap);
            optionRects[i][1] = oy;
            optionRects[i][2] = optSize;
            optionRects[i][3] = optSize;
        }
        startW = Math.min(300f, screenWidth * 0.55f);
        startH = 64f;
        startX = (screenWidth - startW) / 2f;
        startY = screenHeight * 0.20f;
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.20f, 0.12f, 0.05f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < 3; i++) {
            int count = i + 2;
            boolean sel = (count == selectedCount);
            float x = optionRects[i][0], y = optionRects[i][1], w = optionRects[i][2], h = optionRects[i][3];
            shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.3f));
            shapeRenderer.rect(x + 4, y - 4, w, h);
            if (sel) {
                shapeRenderer.setColor(new Color(0.85f, 0.70f, 0.25f, 1f));
                shapeRenderer.rect(x - 4, y - 4, w + 8, h + 8);
            }
            shapeRenderer.setColor(sel ? new Color(0.55f, 0.38f, 0.18f, 1f) : new Color(0.32f, 0.22f, 0.10f, 1f));
            shapeRenderer.rect(x, y, w, h);
        }
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.35f));
        shapeRenderer.rect(startX + 4, startY - 4, startW, startH);
        shapeRenderer.setColor(new Color(0.85f, 0.70f, 0.25f, 1f));
        shapeRenderer.rect(startX, startY, startW, startH);
        shapeRenderer.end();

        spriteBatch.begin();
        titleFont.setColor(new Color(0.95f, 0.82f, 0.35f, 1f));
        titleFont.draw(spriteBatch, "How many players?", screenWidth / 2f - 155, screenHeight * 0.68f);
        for (int i = 0; i < 3; i++) {
            int count = i + 2;
            float x = optionRects[i][0], y = optionRects[i][1], w = optionRects[i][2], h = optionRects[i][3];
            boolean sel = (count == selectedCount);
            bigFont.setColor(sel ? new Color(1f, 0.95f, 0.75f, 1f) : new Color(0.85f, 0.80f, 0.70f, 1f));
            bigFont.draw(spriteBatch, String.valueOf(count), x + w / 2f - 14, y + h / 2f + 20);
        }
        font.setColor(new Color(0.15f, 0.10f, 0.03f, 1f));
        font.draw(spriteBatch, "START", startX + startW / 2f - 34, startY + startH / 2f + 8);
        font.setColor(new Color(0.75f, 0.70f, 0.60f, 1f));
        font.draw(spriteBatch, "Tap a number, then START", screenWidth / 2f - 130, screenHeight * 0.31f);
        spriteBatch.end();
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        float worldY = screenHeight - screenY;
        for (int i = 0; i < 3; i++) {
            float x = optionRects[i][0], y = optionRects[i][1], w = optionRects[i][2], h = optionRects[i][3];
            if (screenX >= x && screenX <= x + w && worldY >= y && worldY <= y + h) {
                selectedCount = i + 2;
                return true;
            }
        }
        if (screenX >= startX && screenX <= startX + startW && worldY >= startY && worldY <= startY + startH) {
            game.startPowerSelection(selectedCount);
            return true;
        }
        return false;
    }

    @Override
    public void resize(int width, int height) {
        this.screenWidth = width;
        this.screenHeight = height;
        layout();
    }

    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() { }

    @Override
    public void dispose() {
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (spriteBatch != null) spriteBatch.dispose();
        if (titleFont != null) titleFont.dispose();
        if (bigFont != null) bigFont.dispose();
        if (font != null) font.dispose();
    }
}