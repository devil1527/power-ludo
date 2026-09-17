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
import com.hiddenpower.ludo.power.PowerDefinition;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;

import java.util.List;

import static com.hiddenpower.ludo.render.ScreenScale.VH;
import static com.hiddenpower.ludo.render.ScreenScale.VW;

/**
 * How to Play interactive tutorial screen with 4 tabs:
 * 1. Basics & Rules
 * 2. Captures & Safe Zones
 * 3. Power Mechanics
 * 4. Power Cards Catalog
 */
public class HowToPlayScreen extends InputAdapter implements Screen {

    private final HiddenPowersLudo game;
    private final Screen returnScreen;
    private final List<PowerDefinition> powers;

    private OrthographicCamera camera;
    private FitViewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont titleFont, tabFont, headFont, bodyFont, cardFont, backFont;
    private GlyphLayout glyphLayout;

    private int activeTab = 0; // 0=Basics, 1=Captures, 2=Powers, 3=Catalog
    private int catalogPage = 0;
    private float stateTime = 0f;

    // Layout coordinates
    private float backX, backY, backW, backH;
    private final float[][] tabRects = new float[4][4]; // [i][x, y, w, h]
    private float contentX, contentY, contentW, contentH;
    private float nextBtnX, nextBtnY, nextBtnW, nextBtnH;
    private float prevBtnX, prevBtnY, prevBtnW, prevBtnH;

    public HowToPlayScreen(HiddenPowersLudo game, Screen returnScreen, List<PowerDefinition> powers) {
        this.game = game;
        this.returnScreen = returnScreen;
        this.powers = powers;
    }

    @Override
    public void show() {
        camera = ScreenScale.newCamera();
        viewport = ScreenScale.newViewport(camera);
        shapeRenderer = new ShapeRenderer();
        spriteBatch = new SpriteBatch();
        glyphLayout = new GlyphLayout();

        titleFont = ScreenScale.font(VW * 0.075f, new Color(1f, 0.88f, 0.28f, 1f), true);
        tabFont   = ScreenScale.font(VW * 0.027f, new Color(0.92f, 0.90f, 0.98f, 1f), true);
        headFont  = ScreenScale.font(VW * 0.042f, new Color(1f, 0.85f, 0.35f, 1f), true);
        bodyFont  = ScreenScale.font(VW * 0.030f, new Color(0.85f, 0.82f, 0.94f, 0.95f), false);
        cardFont  = ScreenScale.font(VW * 0.026f, new Color(0.75f, 0.72f, 0.88f, 1f), false);
        backFont  = ScreenScale.font(VW * 0.033f, new Color(0.85f, 0.80f, 0.95f, 1f), false);

        layout();
        Gdx.input.setInputProcessor(this);
    }

    private void layout() {
        backX = VW * 0.04f;
        backY = VH - VH * 0.070f;
        backW = VW * 0.22f;
        backH = VH * 0.050f;

        // Tabs
        float tabW = VW * 0.215f;
        float tabH = VH * 0.045f;
        float tabGap = VW * 0.015f;
        float startX = (VW - (tabW * 4 + tabGap * 3)) / 2f;
        float tabY = VH * 0.84f;

        for (int i = 0; i < 4; i++) {
            tabRects[i][0] = startX + i * (tabW + tabGap);
            tabRects[i][1] = tabY;
            tabRects[i][2] = tabW;
            tabRects[i][3] = tabH;
        }

        // Main content card
        contentW = VW * 0.90f;
        contentH = VH * 0.70f;
        contentX = (VW - contentW) / 2f;
        contentY = VH * 0.11f;

        // Catalog paging buttons
        float btnW = VW * 0.28f;
        float btnH = VH * 0.050f;
        prevBtnX = contentX + VW * 0.03f;
        prevBtnY = contentY + VH * 0.020f;
        prevBtnW = btnW;
        prevBtnH = btnH;

        nextBtnX = contentX + contentW - btnW - VW * 0.03f;
        nextBtnY = contentY + VH * 0.020f;
        nextBtnW = btnW;
        nextBtnH = btnH;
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

        // Tabs
        String[] tabLabels = {"BASICS", "CAPTURES", "POWERS", "CATALOG"};
        for (int i = 0; i < 4; i++) {
            boolean active = (i == activeTab);
            float tx = tabRects[i][0], ty = tabRects[i][1], tw = tabRects[i][2], th = tabRects[i][3];

            if (active) {
                shapeRenderer.setColor(new Color(1f, 0.84f, 0.22f, 0.95f));
            } else {
                shapeRenderer.setColor(new Color(0.12f, 0.10f, 0.22f, 0.85f));
            }
            UiSkin.drawRR(shapeRenderer, tx, ty, tw, th, VW * 0.015f);
        }

        // Content card body
        shapeRenderer.setColor(new Color(0.09f, 0.07f, 0.19f, 0.95f));
        UiSkin.drawRR(shapeRenderer, contentX, contentY, contentW, contentH, VW * 0.030f);
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.22f, 0.40f));
        shapeRenderer.rect(contentX + VW * 0.03f, contentY + contentH - VH * 0.003f, contentW - VW * 0.06f, VH * 0.003f);

        shapeRenderer.end();

        // If catalog, render prev/next buttons
        if (activeTab == 3) {
            UiSkin.drawButtonSR(shapeRenderer, catalogPage > 0 ? "yellow" : "grey", prevBtnX, prevBtnY, prevBtnW, prevBtnH);
            int maxPages = powers != null ? Math.max(1, (int) Math.ceil(powers.size() / 2.0)) : 1;
            UiSkin.drawButtonSR(shapeRenderer, catalogPage < maxPages - 1 ? "yellow" : "grey", nextBtnX, nextBtnY, nextBtnW, nextBtnH);
        }

        // Text rendering
        spriteBatch.begin();

        // Title
        glyphLayout.setText(titleFont, "HOW TO PLAY");
        titleFont.draw(spriteBatch, "HOW TO PLAY", (VW - glyphLayout.width) / 2f, VH * 0.94f);

        // Back button text
        backFont.draw(spriteBatch, "BACK", backX + VW * 0.070f, backY + backH / 2f + VH * 0.010f);

        // Tab titles
        for (int i = 0; i < 4; i++) {
            boolean active = (i == activeTab);
            float tx = tabRects[i][0], ty = tabRects[i][1], tw = tabRects[i][2], th = tabRects[i][3];
            tabFont.setColor(active ? new Color(0.10f, 0.06f, 0.02f, 1f) : new Color(0.70f, 0.68f, 0.82f, 1f));
            glyphLayout.setText(tabFont, tabLabels[i]);
            tabFont.draw(spriteBatch, tabLabels[i], tx + (tw - glyphLayout.width) / 2f, ty + th / 2f + glyphLayout.height / 2f);
        }

        // Tab content
        float cy = contentY + contentH - VH * 0.040f;
        float cx = contentX + VW * 0.040f;
        float cw = contentW - VW * 0.080f;

        switch (activeTab) {
            case 0:
                renderBasicsTab(cx, cy, cw);
                break;
            case 1:
                renderCapturesTab(cx, cy, cw);
                break;
            case 2:
                renderPowersTab(cx, cy, cw);
                break;
            case 3:
                renderCatalogTab(cx, cy, cw);
                break;
        }

        spriteBatch.end();
    }

    private void renderBasicsTab(float x, float y, float w) {
        headFont.draw(spriteBatch, "Objective & Movement", x, y);
        y -= VH * 0.045f;
        bodyFont.draw(spriteBatch, "Lead all 4 of your animal tokens around the\nshared board path into your colored Home column.\nThe first player to get all 4 tokens Home wins!", x, y);

        y -= VH * 0.110f;
        headFont.draw(spriteBatch, "Rolling a Six (6)", x, y);
        y -= VH * 0.045f;
        bodyFont.draw(spriteBatch, "- A roll of 6 is required to move a piece out\n  of your starting yard onto the track.\n- Rolling a 6 grants you an immediate bonus roll!\n- Caution: Rolling three consecutive 6s voids\n  your turn and forfeits the bonus roll.", x, y);

        y -= VH * 0.150f;
        headFont.draw(spriteBatch, "Turn Pacing", x, y);
        y -= VH * 0.045f;
        bodyFont.draw(spriteBatch, "Tap the glowing dice when it is your turn.\nAvailable pieces will pulse and highlight.\nTap any highlighted piece to move it forward.", x, y);
    }

    private void renderCapturesTab(float x, float y, float w) {
        headFont.draw(spriteBatch, "Capturing Opponents", x, y);
        y -= VH * 0.045f;
        bodyFont.draw(spriteBatch, "If your piece lands exactly on a cell occupied\nby an enemy token on the shared path, that\nopponent piece is CAPTURED and sent back\nto their starting yard!", x, y);

        y -= VH * 0.130f;
        headFont.draw(spriteBatch, "Bonus Roll on Capture", x, y);
        y -= VH * 0.045f;
        bodyFont.draw(spriteBatch, "Whenever you capture an enemy piece, you\nearn an immediate BONUS ROLL to keep your\nmomentum going!", x, y);

        y -= VH * 0.110f;
        headFont.draw(spriteBatch, "Safe Zones (Globe / Star Cells)", x, y);
        y -= VH * 0.045f;
        bodyFont.draw(spriteBatch, "Certain special cells marked with glowing symbols\nare SAFE ZONES. Pieces standing on safe cells\ncannot be captured by opponents. Use them\nto rest and plan your next strike!", x, y);
    }

    private void renderPowersTab(float x, float y, float w) {
        headFont.draw(spriteBatch, "Secret Power Cards", x, y);
        y -= VH * 0.045f;
        bodyFont.draw(spriteBatch, "At the start of each match, every player\nsecretly selects 2 unique Power Cards.\nYour opponents will never know what powers\nyou possess until you reveal them in battle!", x, y);

        y -= VH * 0.130f;
        headFont.draw(spriteBatch, "Timing Windows", x, y);
        y -= VH * 0.045f;
        bodyFont.draw(spriteBatch, "Powers trigger in one of three timing windows:\n1. BEFORE ROLL: Shields and preparation buffs\n2. AFTER ROLL: Magnet pulls and rerolls\n3. INSTEAD OF MOVE: Teleport and swaps", x, y);

        y -= VH * 0.140f;
        headFont.draw(spriteBatch, "Activation & Target Selection", x, y);
        y -= VH * 0.045f;
        bodyFont.draw(spriteBatch, "Tap your power button next to the dice.\nIf targeting is required, valid target pieces\nwill glow. Tap the piece to unleash your power!", x, y);
    }

    private void renderCatalogTab(float x, float y, float w) {
        if (powers == null || powers.isEmpty()) {
            bodyFont.draw(spriteBatch, "No powers loaded.", x, y);
            return;
        }

        int maxPages = Math.max(1, (int) Math.ceil(powers.size() / 2.0));
        headFont.draw(spriteBatch, "POWER CATALOG (Page " + (catalogPage + 1) + " of " + maxPages + ")", x, y);
        y -= VH * 0.045f;

        int startIndex = catalogPage * 2;
        for (int i = startIndex; i < Math.min(startIndex + 2, powers.size()); i++) {
            PowerDefinition def = powers.get(i);
            titleFont.setColor(new Color(1f, 0.88f, 0.30f, 1f));
            String pName = def.getName().replace("_", " ") + " [" + def.getCategory().name() + "]";
            headFont.draw(spriteBatch, pName, x, y);
            y -= VH * 0.035f;

            String timing = "Timing: " + (def.getTimingWindow() != null ? def.getTimingWindow().name().replace("_", " ") : "Normal");
            cardFont.draw(spriteBatch, timing, x, y);
            y -= VH * 0.030f;

            String desc = def.getDescription();
            bodyFont.draw(spriteBatch, wrapText(desc, 44), x, y);
            y -= VH * 0.130f;
        }

        // Button texts
        tabFont.setColor(catalogPage > 0 ? new Color(0.12f, 0.08f, 0.02f, 1f) : new Color(0.4f, 0.4f, 0.4f, 1f));
        glyphLayout.setText(tabFont, "PREV PAGE");
        tabFont.draw(spriteBatch, "PREV PAGE", prevBtnX + (prevBtnW - glyphLayout.width) / 2f, prevBtnY + prevBtnH / 2f + glyphLayout.height / 2f);

        tabFont.setColor(catalogPage < maxPages - 1 ? new Color(0.12f, 0.08f, 0.02f, 1f) : new Color(0.4f, 0.4f, 0.4f, 1f));
        glyphLayout.setText(tabFont, "NEXT PAGE");
        tabFont.draw(spriteBatch, "NEXT PAGE", nextBtnX + (nextBtnW - glyphLayout.width) / 2f, nextBtnY + nextBtnH / 2f + glyphLayout.height / 2f);
    }

    private String wrapText(String text, int maxCharsPerLine) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder();
        String[] words = text.split(" ");
        int currentLineLen = 0;
        for (String word : words) {
            if (currentLineLen + word.length() + 1 > maxCharsPerLine) {
                sb.append("\n");
                currentLineLen = 0;
            }
            if (currentLineLen > 0) {
                sb.append(" ");
                currentLineLen++;
            }
            sb.append(word);
            currentLineLen += word.length();
        }
        return sb.toString();
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector3 t = ScreenScale.unproject(viewport, screenX, screenY);

        // Back
        if (t.x >= backX && t.x <= backX + backW && t.y >= backY && t.y <= backY + backH) {
            AudioManager.getInstance().playButtonClick();
            goBack();
            return true;
        }

        // Tabs
        for (int i = 0; i < 4; i++) {
            float tx = tabRects[i][0], ty = tabRects[i][1], tw = tabRects[i][2], th = tabRects[i][3];
            if (t.x >= tx && t.x <= tx + tw && t.y >= ty && t.y <= ty + th) {
                AudioManager.getInstance().playButtonClick();
                activeTab = i;
                return true;
            }
        }

        // Catalog Paging
        if (activeTab == 3 && powers != null) {
            int maxPages = Math.max(1, (int) Math.ceil(powers.size() / 2.0));
            if (catalogPage > 0 && t.x >= prevBtnX && t.x <= prevBtnX + prevBtnW && t.y >= prevBtnY && t.y <= prevBtnY + prevBtnH) {
                AudioManager.getInstance().playButtonClick();
                catalogPage--;
                return true;
            }
            if (catalogPage < maxPages - 1 && t.x >= nextBtnX && t.x <= nextBtnX + nextBtnW && t.y >= nextBtnY && t.y <= nextBtnY + nextBtnH) {
                AudioManager.getInstance().playButtonClick();
                catalogPage++;
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) {
            goBack();
            return true;
        }
        return false;
    }

    private void goBack() {
        if (returnScreen != null) {
            game.setScreen(returnScreen);
        } else {
            game.showMainMenu();
        }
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
        if (tabFont       != null) tabFont.dispose();
        if (headFont      != null) headFont.dispose();
        if (bodyFont      != null) bodyFont.dispose();
        if (cardFont      != null) cardFont.dispose();
        if (backFont      != null) backFont.dispose();
    }
}
