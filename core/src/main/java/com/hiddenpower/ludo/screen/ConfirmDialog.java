package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.hiddenpower.ludo.audio.AudioManager;
import com.hiddenpower.ludo.render.UiSkin;

import static com.hiddenpower.ludo.render.ScreenScale.VH;
import static com.hiddenpower.ludo.render.ScreenScale.VW;

/**
 * Reusable modal confirmation dialog overlay (e.g. Exit Game, Main Menu, Restart Match).
 * Sized and styled according to virtual canvas (VW/VH).
 */
public class ConfirmDialog {

    @FunctionalInterface
    public interface ConfirmListener {
        void onConfirm();
        default void onCancel() {}
    }

    private String title;
    private String message;
    private String confirmText = "YES";
    private String cancelText = "CANCEL";
    private boolean dangerConfirm = false;
    private ConfirmListener listener;
    private boolean visible = false;

    private float stateTime = 0f;
    private final GlyphLayout glyphLayout = new GlyphLayout();

    // Dialog layout
    private float dlgX, dlgY, dlgW, dlgH;
    private float btnConfirmX, btnConfirmY, btnConfirmW, btnConfirmH;
    private float btnCancelX, btnCancelY, btnCancelW, btnCancelH;

    public ConfirmDialog() {
        layout();
    }

    public void show(String title, String message, String confirmText, String cancelText, boolean dangerConfirm, ConfirmListener listener) {
        this.title = title;
        this.message = message;
        this.confirmText = confirmText != null ? confirmText : "YES";
        this.cancelText = cancelText != null ? cancelText : "CANCEL";
        this.dangerConfirm = dangerConfirm;
        this.listener = listener;
        this.visible = true;
        this.stateTime = 0f;
        AudioManager.getInstance().playTurnChange();
        layout();
    }

    public boolean isVisible() {
        return visible;
    }

    public void hide() {
        visible = false;
    }

    private void layout() {
        dlgW = VW * 0.84f;
        dlgH = VH * 0.28f;
        dlgX = (VW - dlgW) / 2f;
        dlgY = (VH - dlgH) / 2f;

        float btnW = (dlgW - VW * 0.08f) / 2f;
        float btnH = VH * 0.065f;
        float btnY = dlgY + VH * 0.030f;

        btnCancelX = dlgX + VW * 0.030f;
        btnCancelY = btnY;
        btnCancelW = btnW;
        btnCancelH = btnH;

        btnConfirmX = dlgX + dlgW - btnW - VW * 0.030f;
        btnConfirmY = btnY;
        btnConfirmW = btnW;
        btnConfirmH = btnH;
    }

    public void update(float delta) {
        if (visible) {
            stateTime += delta;
        }
    }

    public void render(ShapeRenderer sr, SpriteBatch batch, BitmapFont titleFont, BitmapFont bodyFont, BitmapFont btnFont) {
        if (!visible) return;

        // 1. Full-screen scrim overlay
        sr.begin(ShapeRenderer.ShapeType.Filled);
        sr.setColor(new Color(0.02f, 0.02f, 0.05f, 0.78f));
        sr.rect(0, 0, VW, VH);

        // 2. Dialog shadow & background
        float pulse = 0.45f + 0.25f * MathUtils.sin(stateTime * 3f);
        Color glowCol = dangerConfirm ? new Color(0.95f, 0.22f, 0.22f, pulse * 0.6f) : new Color(1f, 0.82f, 0.20f, pulse * 0.5f);
        sr.setColor(glowCol);
        UiSkin.drawRR(sr, dlgX - VW * 0.015f, dlgY - VH * 0.010f, dlgW + VW * 0.030f, dlgH + VH * 0.020f, VW * 0.035f);

        sr.setColor(new Color(0f, 0f, 0f, 0.40f));
        UiSkin.drawRR(sr, dlgX + VW * 0.010f, dlgY - VH * 0.008f, dlgW, dlgH, VW * 0.030f);

        sr.setColor(new Color(0.10f, 0.08f, 0.22f, 0.98f));
        UiSkin.drawRR(sr, dlgX, dlgY, dlgW, dlgH, VW * 0.030f);

        // Border lines
        Color borderCol = dangerConfirm ? new Color(0.95f, 0.30f, 0.30f, 0.85f) : new Color(1f, 0.84f, 0.22f, 0.85f);
        sr.setColor(borderCol);
        sr.rect(dlgX + VW * 0.030f, dlgY + dlgH - VH * 0.004f, dlgW - VW * 0.060f, VH * 0.003f);
        sr.rect(dlgX + VW * 0.030f, dlgY + VH * 0.002f, dlgW - VW * 0.060f, VH * 0.003f);
        sr.end();

        // 3. Render Buttons
        UiSkin.drawButtonSR(sr, "grey", btnCancelX, btnCancelY, btnCancelW, btnCancelH);
        UiSkin.drawButtonSR(sr, dangerConfirm ? "red" : "yellow", btnConfirmX, btnConfirmY, btnConfirmW, btnConfirmH);

        // 4. Render Text
        batch.begin();
        // Title
        titleFont.setColor(dangerConfirm ? new Color(1f, 0.35f, 0.35f, 1f) : new Color(1f, 0.88f, 0.28f, 1f));
        glyphLayout.setText(titleFont, title != null ? title : "CONFIRMATION");
        titleFont.draw(batch, title != null ? title : "CONFIRMATION",
                dlgX + (dlgW - glyphLayout.width) / 2f, dlgY + dlgH - VH * 0.035f);

        // Message
        bodyFont.setColor(new Color(0.85f, 0.82f, 0.94f, 0.95f));
        glyphLayout.setText(bodyFont, message != null ? message : "");
        bodyFont.draw(batch, message != null ? message : "",
                dlgX + (dlgW - glyphLayout.width) / 2f, dlgY + dlgH - VH * 0.100f);

        // Button texts
        btnFont.setColor(new Color(0.92f, 0.90f, 0.96f, 1f));
        glyphLayout.setText(btnFont, cancelText);
        btnFont.draw(batch, cancelText,
                btnCancelX + (btnCancelW - glyphLayout.width) / 2f,
                btnCancelY + btnCancelH / 2f + glyphLayout.height / 2f);

        btnFont.setColor(dangerConfirm ? Color.WHITE : new Color(0.12f, 0.08f, 0.02f, 1f));
        glyphLayout.setText(btnFont, confirmText);
        btnFont.draw(batch, confirmText,
                btnConfirmX + (btnConfirmW - glyphLayout.width) / 2f,
                btnConfirmY + btnConfirmH / 2f + glyphLayout.height / 2f);

        batch.end();
    }

    public boolean touchDown(float worldX, float worldY) {
        if (!visible) return false;

        // Cancel
        if (worldX >= btnCancelX && worldX <= btnCancelX + btnCancelW &&
            worldY >= btnCancelY && worldY <= btnCancelY + btnCancelH) {
            AudioManager.getInstance().playButtonClick();
            visible = false;
            if (listener != null) listener.onCancel();
            return true;
        }

        // Confirm
        if (worldX >= btnConfirmX && worldX <= btnConfirmX + btnConfirmW &&
            worldY >= btnConfirmY && worldY <= btnConfirmY + btnConfirmH) {
            AudioManager.getInstance().playButtonClick();
            visible = false;
            if (listener != null) listener.onConfirm();
            return true;
        }

        // Tap inside or outside consumes touch to prevent click-through
        return true;
    }
}
