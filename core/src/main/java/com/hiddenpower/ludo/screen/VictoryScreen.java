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
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.render.BoardRenderer;

import java.util.List;

public class VictoryScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private final List<Player> rankings;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont;
    private BitmapFont font;
    private int screenWidth = 800;
    private int screenHeight = 800;
    private float btnX, btnY, btnW, btnH;

    public VictoryScreen(HiddenPowersLudo game, List<Player> rankings) {
        this.game = game;
        this.rankings = rankings;
    }

    @Override
    public void show() {
        shapeRenderer = new ShapeRenderer();
        spriteBatch = new SpriteBatch();
        titleFont = new BitmapFont();
        titleFont.getData().setScale(2.2f);
        font = new BitmapFont();
        font.getData().setScale(1.3f);
        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();
        layout();
        Gdx.input.setInputProcessor(this);
    }

    private void layout() {
        btnW = Math.min(300f, screenWidth * 0.55f);
        btnH = 64f;
        btnX = (screenWidth - btnW) / 2f;
        btnY = screenHeight * 0.12f;
    }

    private String animalName(PlayerColor color) {
        switch (color) {
            case RED: return "Lion";
            case BLUE: return "Elephant";
            case GREEN: return "Eagle";
            case YELLOW: return "Horse";
            default: return "";
        }
    }

    private String ordinal(int n) {
        switch (n) {
            case 1: return "1st";
            case 2: return "2nd";
            case 3: return "3rd";
            default: return n + "th";
        }
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(0.18f, 0.11f, 0.05f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        float rowH = 58f;
        float listX = screenWidth * 0.22f;
        float listW = screenWidth * 0.56f;
        float topY = screenHeight * 0.68f;
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < rankings.size(); i++) {
            float y = topY - i * (rowH + 8f);
            shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.3f));
            shapeRenderer.rect(listX + 4, y - 4, listW, rowH);
            shapeRenderer.setColor(new Color(0.30f, 0.20f, 0.09f, 0.95f));
            shapeRenderer.rect(listX, y, listW, rowH);
            Color pc = BoardRenderer.getPlayerColor(rankings.get(i).getColor());
            shapeRenderer.setColor(pc);
            shapeRenderer.circle(listX + 34, y + rowH / 2f, 16);
        }
        shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.35f));
        shapeRenderer.rect(btnX + 4, btnY - 4, btnW, btnH);
        shapeRenderer.setColor(new Color(0.85f, 0.70f, 0.25f, 1f));
        shapeRenderer.rect(btnX, btnY, btnW, btnH);
        shapeRenderer.end();
        spriteBatch.begin();
        titleFont.setColor(new Color(0.95f, 0.82f, 0.35f, 1f));
        titleFont.draw(spriteBatch, "RESULTS", screenWidth / 2f - 75, screenHeight * 0.82f);
        for (int i = 0; i < rankings.size(); i++) {
            Player p = rankings.get(i);
            float y = topY - i * (rowH + 8f);
            font.setColor(i == 0 ? new Color(1f, 0.95f, 0.6f, 1f) : new Color(0.92f, 0.88f, 0.80f, 1f));
            String label = ordinal(i + 1) + "   " + animalName(p.getColor()) + " (" + p.getColor().name() + ")";
            font.draw(spriteBatch, label, listX + 62, y + rowH / 2f + 9);
        }
        font.setColor(new Color(0.15f, 0.10f, 0.03f, 1f));
        font.draw(spriteBatch, "MAIN MENU", btnX + btnW / 2f - 70, btnY + btnH / 2f + 8);
        spriteBatch.end();
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        float worldY = screenHeight - screenY;
        if (screenX >= btnX && screenX <= btnX + btnW && worldY >= btnY && worldY <= btnY + btnH) {
            game.showMainMenu();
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
    }
}
