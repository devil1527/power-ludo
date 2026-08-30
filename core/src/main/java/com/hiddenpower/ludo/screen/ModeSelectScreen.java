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
import com.hiddenpower.ludo.render.Fonts;
import com.hiddenpower.ludo.render.UiSkin;

/**
 * Mode selection screen. Offline is available now; Online is shown as
 * "coming soon" (disabled) to leave room for future networked play.
 * <p>Flow: MainMenu -> ModeSelect -> GameSetup (player count) -> ...</p>
 */
public class ModeSelectScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont;
    private BitmapFont font;
    private BitmapFont smallFont;

    private int screenWidth = 800;
    private int screenHeight = 800;

    // Button rects [x, y, w, h]
    private float offlineX, offlineY, offlineW, offlineH;
    private float onlineX, onlineY, onlineW, onlineH;

    public ModeSelectScreen(HiddenPowersLudo game) {
        this.game = game;
    }

    @Override
    public void show() {
        shapeRenderer = new ShapeRenderer();
        spriteBatch = new SpriteBatch();
        titleFont = Fonts.generate(44, new Color(0.95f, 0.82f, 0.35f, 1f), true);
        font = Fonts.generate(30, new Color(0.95f, 0.92f, 0.85f, 1f), false);
        smallFont = Fonts.generate(19, new Color(0.75f, 0.70f, 0.60f, 1f), false);
        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();
        layout();
        Gdx.input.setInputProcessor(this);
    }

    private void layout() {
        float w = Math.min(340f, screenWidth * 0.65f);
        float h = 74f;
        float x = (screenWidth - w) / 2f;
        offlineX = x; offlineY = screenHeight * 0.50f; offlineW = w; offlineH = h;
        onlineX = x; onlineY = screenHeight * 0.35f; onlineW = w; onlineH = h;
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.20f, 0.12f, 0.05f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);


        spriteBatch.begin();
        UiSkin.drawButton(spriteBatch, "yellow", offlineX, offlineY, offlineW, offlineH);
        UiSkin.drawButton(spriteBatch, "grey", onlineX, onlineY, onlineW, onlineH);
        titleFont.setColor(new Color(0.95f, 0.82f, 0.35f, 1f));
        titleFont.draw(spriteBatch, "SELECT MODE", screenWidth / 2f - 115, screenHeight * 0.68f);

        font.setColor(new Color(0.15f, 0.10f, 0.03f, 1f));
        font.draw(spriteBatch, "OFFLINE", offlineX + offlineW / 2f - 55, offlineY + offlineH / 2f + 10);

        font.setColor(new Color(0.55f, 0.50f, 0.42f, 1f));
        font.draw(spriteBatch, "ONLINE", onlineX + onlineW / 2f - 48, onlineY + onlineH / 2f + 14);
        smallFont.setColor(new Color(0.60f, 0.55f, 0.46f, 1f));
        smallFont.draw(spriteBatch, "coming soon", onlineX + onlineW / 2f - 42, onlineY + 22);

        smallFont.setColor(new Color(0.75f, 0.70f, 0.60f, 1f));
        smallFont.draw(spriteBatch, "Pass-and-play on one device", screenWidth / 2f - 130, screenHeight * 0.26f);
        spriteBatch.end();
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        float worldY = screenHeight - screenY;
        // Only the Offline button is active; Online is disabled for now.
        if (screenX >= offlineX && screenX <= offlineX + offlineW
                && worldY >= offlineY && worldY <= offlineY + offlineH) {
            game.showGameSetup();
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
        if (font != null) font.dispose();
        if (smallFont != null) smallFont.dispose();
    }
}
