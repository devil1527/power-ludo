package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.TargetType;
import com.hiddenpower.ludo.model.TurnState;
import com.hiddenpower.ludo.power.ActivationResult;
import com.hiddenpower.ludo.power.PowerAvailability;
import com.hiddenpower.ludo.power.PowerDefinition;
import com.hiddenpower.ludo.power.PowerEngine;
import com.hiddenpower.ludo.power.PowerInstance;
import com.hiddenpower.ludo.render.Fonts;
import com.badlogic.gdx.graphics.g2d.BitmapFont;

import java.util.ArrayList;
import java.util.List;

/**
 * In-game power HUD: renders the active player two power buttons, handles
 * activation through the generic PowerEngine, target selection, and the reveal
 * overlay. Observers never see power names (pass-and-play secrecy).
 * <p>Phases 16 (secrecy panel), 17 (reveal), 18 (activation/target).</p>
 */
public class PowerHud {

    /** Notifies the host screen of power outcomes. */
    public interface PowerListener {
        void onPowerResolved(boolean insteadOfMove);
        void onTargetSelectionStarted();
        void onTargetSelectionEnded();
    }

    private enum HudState { IDLE, SELECTING_TARGET, REVEALING }

    private final PowerEngine powerEngine;
    private GameState gameState;
    private PowerListener listener;

    private HudState state = HudState.IDLE;
    private int screenWidth = 800;
    private int screenHeight = 800;

    // Two power button rects for the active player: [x,y,w,h]
    private final float[][] powerBtn = new float[2][4];

    // Pending activation while selecting a target
    private PowerInstance pendingPower;
    private List<Piece> targetCandidates = new ArrayList<>();

    // Reveal overlay
    private float revealTimer;
    private float revealDuration = 1.5f;
    private PowerDefinition revealPower;
    private boolean pendingInsteadOfMove;

    // Provides piece screen positions for target hit-testing/highlighting
    private final PieceLocator pieceLocator;
    // Owned fonts (crisp, fixed-size) so we never scale a baked font.
    private BitmapFont labelFont;   // ~18px
    private BitmapFont subFont;     // ~13px
    private BitmapFont revealFont;  // ~40px

    public interface PieceLocator {
        float[] getPieceScreenXY(Piece piece);
    }

    public PowerHud(PowerEngine powerEngine, PieceLocator pieceLocator) {
        this.powerEngine = powerEngine;
        this.pieceLocator = pieceLocator;
    }

    public void setGameState(GameState gameState) { this.gameState = gameState; }
    public void setListener(PowerListener listener) { this.listener = listener; }
    public void setScreenSize(int w, int h) { this.screenWidth = w; this.screenHeight = h; layout(); }
    public boolean isBusy() { return state != HudState.IDLE; }
    public boolean isRevealing() { return state == HudState.REVEALING; }
    public boolean isSelectingTarget() { return state == HudState.SELECTING_TARGET; }

    private void layout() {
        float diceW = 70f;  // must match DiceRenderer.DICE_SIZE
        float w = Math.min(140f, (screenWidth - diceW - 48f) / 2f); // fit on each side of dice
        float h = 44f;
        float diceCenter = screenWidth / 2f;
        float gap = 8f;
        float y = 34f; // same base as dice
        // Left of dice
        powerBtn[0][0] = diceCenter - diceW / 2f - gap - w;
        powerBtn[0][1] = y;
        powerBtn[0][2] = w;
        powerBtn[0][3] = h;
        // Right of dice
        powerBtn[1][0] = diceCenter + diceW / 2f + gap;
        powerBtn[1][1] = y;
        powerBtn[1][2] = w;
        powerBtn[1][3] = h;
    }

    public void update(float delta) {
        if (state == HudState.REVEALING) {
            revealTimer -= delta;
            if (revealTimer <= 0f) {
                finishReveal();
            }
        }
    }

    /** Handles a tap. Returns true if the HUD consumed the input. */
    public boolean handleTouch(float worldX, float worldY) {
        if (state == HudState.REVEALING) {
            // Tap to skip the reveal early
            finishReveal();
            return true;
        }
        if (state == HudState.SELECTING_TARGET) {
            Piece picked = pickTarget(worldX, worldY);
            if (picked != null) {
                resolveWithTarget(picked);
            }
            return true;
        }
        // IDLE: check power buttons
        PowerInstance[] powers = currentPowers();
        if (powers == null) return false;
        for (int i = 0; i < 2; i++) {
            if (powers[i] == null) continue;
            float x = powerBtn[i][0], y = powerBtn[i][1], w = powerBtn[i][2], h = powerBtn[i][3];
            if (worldX >= x && worldX <= x + w && worldY >= y && worldY <= y + h) {
                tryActivate(powers[i]);
                return true;
            }
        }
        return false;
    }

    private PowerInstance[] currentPowers() {
        if (gameState == null) return null;
        Player active = gameState.getActivePlayer();
        return active != null ? active.getPowers() : null;
    }

    private void tryActivate(PowerInstance power) {
        Player active = gameState.getActivePlayer();
        TurnState turn = gameState.getCurrentTurn();
        PowerAvailability avail = powerEngine.getAvailability(gameState, turn, active, power);
        if (avail != PowerAvailability.AVAILABLE) {
            return; // not usable right now; button shows why
        }
        if (turn.isPowerUsedThisTurn()) {
            return; // one power per turn
        }
        TargetType tt = power.getDefinition().getTargetRules() != null
                ? power.getDefinition().getTargetRules().getTargetType() : TargetType.NONE;
        if (tt == null || tt == TargetType.NONE) {
            pendingPower = power;
            resolveWithTarget(null);
        } else {
            beginTargetSelection(power, tt);
        }
    }

    private void beginTargetSelection(PowerInstance power, TargetType tt) {
        pendingPower = power;
        targetCandidates = computeCandidates(tt);
        if (targetCandidates.isEmpty()) {
            // No valid target: treat as targetless resolution (effect may fail gracefully)
            resolveWithTarget(null);
            return;
        }
        state = HudState.SELECTING_TARGET;
        if (listener != null) listener.onTargetSelectionStarted();
    }

    private List<Piece> computeCandidates(TargetType tt) {
        List<Piece> out = new ArrayList<>();
        Player active = gameState.getActivePlayer();
        for (Player pl : gameState.getPlayers()) {
            boolean own = pl == active;
            if (tt == TargetType.OWN_PIECE && !own) continue;
            if (tt == TargetType.OPPONENT_PIECE && own) continue;
            for (Piece pc : pl.getPieces()) {
                out.add(pc);
            }
        }
        return out;
    }

    private Piece pickTarget(float worldX, float worldY) {
        float best = 30f;
        Piece bestPiece = null;
        for (Piece pc : targetCandidates) {
            float[] xy = pieceLocator.getPieceScreenXY(pc);
            if (xy == null) continue;
            float d = (float) Math.hypot(worldX - xy[0], worldY - xy[1]);
            if (d <= best) { best = d; bestPiece = pc; }
        }
        return bestPiece;
    }

    private void resolveWithTarget(Piece target) {
        Player active = gameState.getActivePlayer();
        TurnState turn = gameState.getCurrentTurn();
        boolean insteadOfMove = powerEngine.isInsteadOfMove(pendingPower);
        ActivationResult result = powerEngine.activateWithEffect(gameState, turn, active, pendingPower, target);
        if (listener != null && state == HudState.SELECTING_TARGET) listener.onTargetSelectionEnded();
        if (result.isSuccess()) {
            pendingPower.setRevealed(true);
            revealPower = pendingPower.getDefinition();
            pendingInsteadOfMove = insteadOfMove;
            startReveal(revealPower);
        } else {
            // Denied or effect failed: opportunity may be spent, but no reveal
            state = HudState.IDLE;
            pendingPower = null;
            targetCandidates.clear();
        }
    }

    private void startReveal(PowerDefinition def) {
        state = HudState.REVEALING;
        revealDuration = 1.5f;
        if (def.getRevealBehavior() != null && def.getRevealBehavior().getAnimationDurationSeconds() > 0) {
            revealDuration = def.getRevealBehavior().getAnimationDurationSeconds();
        }
        revealTimer = revealDuration;
    }

    private void finishReveal() {
        state = HudState.IDLE;
        boolean iom = pendingInsteadOfMove;
        pendingPower = null;
        revealPower = null;
        pendingInsteadOfMove = false;
        targetCandidates.clear();
        if (listener != null) listener.onPowerResolved(iom);
    }

    /** Lazily generates the HUD's own crisp fonts (needs GL context, so not in ctor). */
    private void ensureFonts() {
        if (labelFont == null) {
            labelFont = Fonts.generate(18, com.badlogic.gdx.graphics.Color.WHITE, true);
            subFont = Fonts.generate(13, com.badlogic.gdx.graphics.Color.WHITE, false);
            revealFont = Fonts.generate(42, com.badlogic.gdx.graphics.Color.WHITE, true);
        }
    }

    /** Disposes owned fonts. Call from the host screen dispose(). */
    public void dispose() {
        if (labelFont != null) labelFont.dispose();
        if (subFont != null) subFont.dispose();
        if (revealFont != null) revealFont.dispose();
    }

    /** Draws power buttons and target/reveal overlays. Call between its own begin/end. */
    public void render(ShapeRenderer sr, SpriteBatch batch, BitmapFont font, BitmapFont smallFont) {
        ensureFonts();
        renderPowerButtons(sr, batch, font, smallFont);
        if (state == HudState.SELECTING_TARGET) {
            renderTargetHighlights(sr, batch, smallFont);
        } else if (state == HudState.REVEALING) {
            renderReveal(sr, batch, font, smallFont);
        }
    }

    private void renderPowerButtons(ShapeRenderer sr, SpriteBatch batch, BitmapFont font, BitmapFont smallFont) {
        PowerInstance[] powers = currentPowers();
        if (powers == null) return;
        Player active = gameState.getActivePlayer();
        TurnState turn = gameState.getCurrentTurn();
        sr.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < 2; i++) {
            float x = powerBtn[i][0], y = powerBtn[i][1], w = powerBtn[i][2], h = powerBtn[i][3];
            // Shadow
            sr.setColor(new Color(0f, 0f, 0f, 0.3f));
            com.hiddenpower.ludo.render.UiSkin.drawRR(sr, x + 3, y - 3, w, h, 8f);
            PowerAvailability av = (powers[i] != null)
                    ? powerEngine.getAvailability(gameState, turn, active, powers[i]) : null;
            Color bg;
            Color accentColor;
            if (powers[i] == null) {
                bg = new Color(0.18f, 0.15f, 0.12f, 0.85f);
                accentColor = new Color(0.40f, 0.36f, 0.30f, 0.6f);
            } else if (av == PowerAvailability.AVAILABLE) {
                bg = new Color(0.12f, 0.42f, 0.18f, 0.95f);
                accentColor = new Color(0.30f, 0.90f, 0.40f, 0.85f);
            } else if (av == PowerAvailability.CONSUMED) {
                bg = new Color(0.22f, 0.18f, 0.12f, 0.85f);
                accentColor = new Color(0.50f, 0.42f, 0.28f, 0.5f);
            } else if (av == PowerAvailability.PERMANENTLY_UNUSABLE) {
                bg = new Color(0.30f, 0.10f, 0.10f, 0.85f);
                accentColor = new Color(0.70f, 0.20f, 0.20f, 0.5f);
            } else {
                bg = new Color(0.28f, 0.22f, 0.12f, 0.85f);
                accentColor = new Color(0.65f, 0.52f, 0.20f, 0.5f);
            }
            sr.setColor(bg);
            com.hiddenpower.ludo.render.UiSkin.drawRR(sr, x, y, w, h, 8f);
            // Top accent line
            sr.setColor(accentColor);
            sr.rect(x + 8, y + h - 3, w - 16, 2f);
        }
        sr.end();
        batch.begin();
        for (int i = 0; i < 2; i++) {
            float x = powerBtn[i][0], y = powerBtn[i][1], w = powerBtn[i][2], h = powerBtn[i][3];
            String label;
            String sub;
            if (powers[i] == null) { label = "Power " + (i + 1); sub = "-"; }
            else {
                PowerAvailability av = powerEngine.getAvailability(gameState, turn, active, powers[i]);
                label = powers[i].isRevealed() ? powers[i].getDefinition().getName().replace("_", " ") : ("Power " + (i + 1));
                // Truncate long names to prevent overflow
                if (label.length() > 12) label = label.substring(0, 11) + ".";
                sub = availLabel(av);
            }
            labelFont.setColor(new Color(0.98f, 0.96f, 0.90f, 1f));
            labelFont.draw(batch, label, x + 8, y + h - 10);
            subFont.setColor(new Color(0.90f, 0.88f, 0.80f, 0.85f));
            subFont.draw(batch, sub, x + 8, y + 16);
        }
        batch.end();
    }

    private String availLabel(PowerAvailability av) {
        if (av == null) return "";
        switch (av) {
            case AVAILABLE: return "TAP TO USE";
            case CONSUMED: return "used";
            case PERMANENTLY_UNUSABLE: return "unusable";
            case UNAVAILABLE_WRONG_PHASE: return "wrong time";
            case UNAVAILABLE_CONDITION_UNMET: return "not now";
            default: return "";
        }
    }

    private void renderTargetHighlights(ShapeRenderer sr, SpriteBatch batch, BitmapFont smallFont) {
        sr.begin(ShapeRenderer.ShapeType.Line);
        sr.setColor(new Color(1f, 0.9f, 0.3f, 1f));
        for (Piece pc : targetCandidates) {
            float[] xy = pieceLocator.getPieceScreenXY(pc);
            if (xy == null) continue;
            sr.circle(xy[0], xy[1], 22f);
        }
        sr.end();
        batch.begin();
        smallFont.setColor(new Color(1f, 0.95f, 0.5f, 1f));
        smallFont.draw(batch, "Tap a highlighted piece to target", screenWidth / 2f - 130, screenHeight - 40f);
        batch.end();
    }

    private void renderReveal(ShapeRenderer sr, SpriteBatch batch, BitmapFont font, BitmapFont smallFont) {
        // Full-screen dark overlay
        sr.begin(ShapeRenderer.ShapeType.Filled);
        sr.setColor(new Color(0f, 0f, 0f, 0.82f));
        sr.rect(0, 0, screenWidth, screenHeight);

        // Radiating glow rings (animated)
        float t = 1f - (revealTimer / revealDuration);
        for (int ring = 0; ring < 4; ring++) {
            float phase = (t + ring * 0.22f) % 1.0f;
            float ringR = phase * screenWidth * 0.5f;
            float alpha = (1f - phase) * 0.22f;
            sr.setColor(new Color(1f, 0.82f, 0.18f, alpha));
            // approximate ring with large circle (no native ring in ShapeRenderer)
            sr.circle(screenWidth / 2f, screenHeight / 2f, ringR);
        }

        // Panel
        float pw = Math.min(460f, screenWidth * 0.85f);
        float ph = 190f;
        float px = (screenWidth - pw) / 2f;
        float py = (screenHeight - ph) / 2f;

        // Panel shadow
        sr.setColor(new Color(0f, 0f, 0f, 0.4f));
        com.hiddenpower.ludo.render.UiSkin.drawRR(sr, px + 6, py - 6, pw, ph, 16f);
        // Panel body
        sr.setColor(new Color(0.10f, 0.08f, 0.22f, 0.97f));
        com.hiddenpower.ludo.render.UiSkin.drawRR(sr, px, py, pw, ph, 16f);
        // Gold border
        sr.setColor(new Color(1f, 0.84f, 0.22f, 0.85f));
        sr.rect(px + 16, py + ph - 3, pw - 32, 3f);
        sr.rect(px + 16, py, pw - 32, 3f);

        // Timer progress bar
        float progress = revealDuration > 0 ? revealTimer / revealDuration : 0;
        sr.setColor(new Color(0.20f, 0.16f, 0.34f, 1f));
        sr.rect(px + 12, py + 8, pw - 24, 8f);
        sr.setColor(new Color(1f, 0.84f, 0.22f, 0.9f));
        sr.rect(px + 12, py + 8, (pw - 24) * progress, 8f);

        sr.end();

        batch.begin();
        // "POWER REVEALED" header
        smallFont.setColor(new Color(0.90f, 0.85f, 0.60f, 1f));
        smallFont.draw(batch, "POWER REVEALED!", px + 20, py + ph - 18);

        if (revealPower != null) {
            boolean showName = revealPower.getRevealBehavior() == null || revealPower.getRevealBehavior().isShowName();
            // Category badge
            revealFont.setColor(getCategoryColor(revealPower.getCategory().name()));
            String nm = showName ? revealPower.getName().replace("_", " ") : "Hidden Power";
            revealFont.draw(batch, nm, px + 20, py + ph - 58);
            // Description
            String desc = showName && !revealPower.getDescription().isEmpty()
                    ? revealPower.getDescription() : "A secret power has been activated!";
            int maxLine = 56;
            String line1 = desc.length() > maxLine ? desc.substring(0, maxLine) : desc;
            String line2 = desc.length() > maxLine ? desc.substring(maxLine) : "";
            if (line2.length() > maxLine) line2 = line2.substring(0, maxLine) + "...";
            subFont.setColor(new Color(0.80f, 0.78f, 0.92f, 0.95f));
            subFont.draw(batch, line1, px + 20, py + 90);
            if (!line2.isEmpty()) subFont.draw(batch, line2, px + 20, py + 72);
            // Category label
            subFont.setColor(getCategoryColor(revealPower.getCategory().name()));
            subFont.draw(batch, "[" + revealPower.getCategory().name() + "]", px + 20, py + 48);
        }
        // Tap to skip
        subFont.setColor(new Color(0.55f, 0.52f, 0.68f, 0.8f));
        subFont.draw(batch, "Tap to continue...", px + pw - 150f, py + 26);
        batch.end();
    }

    private Color getCategoryColor(String cat) {
        switch (cat) {
            case "MOVEMENT": return new Color(0.30f, 0.65f, 1.00f, 1f);
            case "DEFENSE":  return new Color(0.20f, 0.82f, 0.35f, 1f);
            case "ATTACK":   return new Color(0.90f, 0.22f, 0.22f, 1f);
            case "UTILITY":  return new Color(0.75f, 0.55f, 0.95f, 1f);
            case "CONTROL":  return new Color(1.00f, 0.65f, 0.15f, 1f);
            default:         return new Color(0.85f, 0.82f, 0.74f, 1f);
        }
    }
}
