package com.hiddenpower.ludo.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.PieceLocation;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;

import java.util.List;

/**
 * Renders player pieces as 3D-looking animal tokens on the board.
 * Uses layered gradient shading, rim lighting, and detailed animal silhouettes
 * to create a premium pseudo-3D appearance.
 */
public class PieceRenderer {

    private final BoardRenderer boardRenderer;

    public float getBasePieceRadius() {
        return Math.max(8f, boardRenderer.getCellSize() * 0.28f);
    }

    public float getHighlightRadius() {
        return Math.max(10f, boardRenderer.getCellSize() * 0.35f);
    }

    public float getStackingOffset() {
        return Math.max(4f, boardRenderer.getCellSize() * 0.18f);
    }

    // Animation state
    private boolean animating;
    private PlayerColor animatingColor;
    private int animatingPieceId;
    private Vector2 animStart;
    private Vector2 animEnd;
    private float animProgress;
    private float animDuration;
    private float pulseTimer = 0f;

    // Capture VFX
    private static final int CAPTURE_PARTICLES = 24;
    private boolean captureActive = false;
    private float captureTimer = 0f;
    private static final float CAPTURE_DURATION = 0.55f;
    private float captureCenterX, captureCenterY;
    private PlayerColor captureColor;
    private final float[] capVx = new float[CAPTURE_PARTICLES];
    private final float[] capVy = new float[CAPTURE_PARTICLES];
    private final float[] capX  = new float[CAPTURE_PARTICLES];
    private final float[] capY  = new float[CAPTURE_PARTICLES];

    public PieceRenderer(BoardRenderer boardRenderer) {
        this.boardRenderer = boardRenderer;
        this.animating = false;
    }

    public void startAnimation(PlayerColor color, int pieceId, Vector2 from, Vector2 to, int cellCount) {
        this.animating = true;
        this.animatingColor = color;
        this.animatingPieceId = pieceId;
        this.animStart = new Vector2(from);
        this.animEnd = new Vector2(to);
        this.animProgress = 0f;
        this.animDuration = Math.max(0.12f, (150f * cellCount) / 1000f);
    }

    public void triggerCaptureVfx(Vector2 pos, PlayerColor color) {
        if (pos == null) return;
        this.captureActive = true;
        this.captureTimer = CAPTURE_DURATION;
        this.captureCenterX = pos.x;
        this.captureCenterY = pos.y;
        this.captureColor = color;

        for (int i = 0; i < CAPTURE_PARTICLES; i++) {
            capX[i] = captureCenterX;
            capY[i] = captureCenterY;
            float angle = i * (360f / CAPTURE_PARTICLES) + MathUtils.random(-15f, 15f);
            float spd = MathUtils.random(80f, 220f);
            capVx[i] = MathUtils.cosDeg(angle) * spd;
            capVy[i] = MathUtils.sinDeg(angle) * spd;
        }
    }

    public boolean update(float deltaTime) {
        pulseTimer += deltaTime;

        if (captureActive) {
            captureTimer -= deltaTime;
            if (captureTimer <= 0f) {
                captureActive = false;
            } else {
                for (int i = 0; i < CAPTURE_PARTICLES; i++) {
                    capX[i] += capVx[i] * deltaTime;
                    capY[i] += capVy[i] * deltaTime;
                    capVx[i] *= 0.94f;
                    capVy[i] *= 0.94f;
                }
            }
        }

        if (!animating) return false;
        animProgress += deltaTime / animDuration;
        if (animProgress >= 1f) {
            animProgress = 1f;
            animating = false;
        }
        return animating;
    }

    public boolean isAnimating() { return animating; }

    public void render(ShapeRenderer sr, GameState state, List<Piece> movablePieces) {
        sr.begin(ShapeRenderer.ShapeType.Filled);
        for (Player player : state.getPlayers()) {
            PlayerColor color = player.getColor();
            for (Piece piece : player.getPieces()) {
                if (animating && color == animatingColor && piece.getId() == animatingPieceId) continue;
                Vector2 pos = getPieceScreenPosition(piece, state);
                if (pos == null) continue;
                boolean isMovable = movablePieces != null && movablePieces.contains(piece);
                int count = countPiecesAtLocation(piece.getLocation(), state);
                float scale = (piece.getLocation().getType() == LocationType.FINAL_HOME) ? 0.76f : (count > 1 ? 0.84f : 1.0f);
                drawPiece(sr, pos, color, isMovable, scale);
            }
        }
        if (animating) {
            Vector2 cur = new Vector2();
            cur.x = animStart.x + (animEnd.x - animStart.x) * animProgress;
            cur.y = animStart.y + (animEnd.y - animStart.y) * animProgress;
            // Add a natural arc hop bounce
            float hopArc = MathUtils.sin(animProgress * MathUtils.PI) * (boardRenderer.getCellSize() * 0.45f);
            cur.y += hopArc;

            // Draw landing shadow underneath hopping piece
            sr.setColor(new Color(0f, 0f, 0f, 0.25f * (1f - hopArc / 30f)));
            sr.circle(cur.x, animStart.y + (animEnd.y - animStart.y) * animProgress, getBasePieceRadius() * 0.8f);

            drawPiece(sr, cur, animatingColor, false, 1.05f);
        }

        // Render Capture VFX
        if (captureActive) {
            float progress = 1f - (captureTimer / CAPTURE_DURATION);
            float alpha = 1f - progress;
            Color cc = captureColor != null ? BoardRenderer.getPlayerColor(captureColor) : new Color(1f, 0.84f, 0.22f, 1f);

            // Expanding shockwave circle
            float waveR = progress * 65f;
            sr.setColor(new Color(cc.r, cc.g, cc.b, alpha * 0.6f));
            sr.circle(captureCenterX, captureCenterY, waveR);
            sr.setColor(new Color(1f, 1f, 1f, alpha * 0.8f));
            sr.circle(captureCenterX, captureCenterY, Math.max(0, waveR - 6f));

            // Radial blast sparks
            for (int i = 0; i < CAPTURE_PARTICLES; i++) {
                float pSize = Math.max(1.5f, 4.5f * alpha);
                sr.setColor(new Color(cc.r, cc.g, cc.b, alpha));
                sr.circle(capX[i], capY[i], pSize);
                sr.setColor(new Color(1f, 1f, 1f, alpha * 0.7f));
                sr.circle(capX[i], capY[i], pSize * 0.5f);
            }
        }

        sr.end();
    }

    private int countPiecesAtLocation(PieceLocation loc, GameState state) {
        if (state == null || loc == null) return 1;
        int count = 0;
        for (Player p : state.getPlayers()) {
            for (Piece piece : p.getPieces()) {
                if (piece.getLocation().equals(loc)) {
                    count++;
                }
            }
        }
        return count;
    }

    public Vector2 getPieceScreenPosition(Piece piece, GameState state) {
        PieceLocation loc = piece.getLocation();
        PlayerColor color = piece.getOwner();
        int cs = boardRenderer.getCellSize();
        Vector2 base;
        switch (loc.getType()) {
            case STARTING_AREA:
                base = boardRenderer.getStartingAreaPosition(color, piece.getId());
                return new Vector2(base.x + cs / 2f, base.y + cs / 2f);
            case SHARED_PATH:
                base = boardRenderer.getSharedPathPosition(loc.getCellIndex());
                Vector2 pos = new Vector2(base.x + cs / 2f, base.y + cs / 2f);
                return applyStackingOffset(pos, piece, state);
            case HOME_LANE:
                base = boardRenderer.getHomeLanePosition(color, loc.getCellIndex());
                Vector2 lanePos = new Vector2(base.x + cs / 2f, base.y + cs / 2f);
                return applyStackingOffset(lanePos, piece, state);
            case FINAL_HOME:
                Vector2 homeCenter = boardRenderer.getFinalHomeCenter(color);
                float spacing = cs * 0.20f;
                float ox = ((piece.getId() % 2) == 0 ? -1f : 1f) * spacing;
                float oy = ((piece.getId() / 2) == 0 ? -1f : 1f) * spacing;
                return new Vector2(homeCenter.x + ox, homeCenter.y + oy);
            default: return null;
        }
    }

    private Vector2 applyStackingOffset(Vector2 pos, Piece piece, GameState state) {
        if (state == null) return pos;
        PieceLocation loc = piece.getLocation();
        int idx = 0, total = 0;
        for (Player p : state.getPlayers()) {
            for (Piece pp : p.getPieces()) {
                if (pp.getLocation().equals(loc)) {
                    if (pp == piece) idx = total;
                    total++;
                }
            }
        }
        if (total <= 1) return pos;
        float offset = getStackingOffset();
        float angle = (float) (idx * 2 * Math.PI / total) + (float) (Math.PI / 4.0);
        return new Vector2(pos.x + offset * MathUtils.cos(angle),
                           pos.y + offset * MathUtils.sin(angle));
    }

    // ========== 3D Piece Drawing ==========

    private void drawPiece(ShapeRenderer sr, Vector2 pos, PlayerColor color, boolean highlighted) {
        drawPiece(sr, pos, color, highlighted, 1.0f);
    }

    private void drawPiece(ShapeRenderer sr, Vector2 pos, PlayerColor color, boolean highlighted, float scale) {
        float r = (highlighted ? getHighlightRadius() : getBasePieceRadius()) * scale;

        // Movable glow — pulsing golden halo
        if (highlighted) {
            float pulse = 0.5f + 0.5f * MathUtils.sin(pulseTimer * 4f);
            sr.setColor(new Color(1f, 0.90f, 0.3f, 0.18f + pulse * 0.15f));
            sr.circle(pos.x, pos.y, r + 7f + pulse * 3f);
            sr.setColor(new Color(1f, 1f, 0.6f, 0.30f + pulse * 0.18f));
            sr.circle(pos.x, pos.y, r + 4f + pulse * 2f);
            sr.setColor(new Color(1f, 1f, 1f, 0.50f));
            sr.circle(pos.x, pos.y, r + 2f);
        }

        // === Multi-layer drop shadow for floating effect ===
        sr.setColor(new Color(0f, 0f, 0f, 0.20f));
        sr.circle(pos.x + 4f, pos.y - 4f, r + 2f);
        sr.setColor(new Color(0f, 0f, 0f, 0.40f));
        sr.circle(pos.x + 2.5f, pos.y - 2.5f, r + 0.5f);

        Color main = BoardRenderer.getPlayerColor(color);
        Color dark = new Color(main.r * 0.20f, main.g * 0.20f, main.b * 0.20f, 1f);
        Color mid  = new Color(main.r * 0.55f, main.g * 0.55f, main.b * 0.55f, 1f);
        Color lite = new Color(
            Math.min(1f, main.r * 1.35f + 0.15f),
            Math.min(1f, main.g * 1.35f + 0.15f),
            Math.min(1f, main.b * 1.35f + 0.15f), 1f);

        // === 3D base layers: dark outer rim → main body → lit upper dome ===
        // Outermost dark rim (gives depth / thickness illusion)
        sr.setColor(dark);
        sr.circle(pos.x, pos.y, r);
        // Main body fill
        sr.setColor(main);
        sr.circle(pos.x, pos.y, r - 1.5f);
        // Upper dome lit layer (shifts up slightly to simulate top-light)
        sr.setColor(new Color(lite.r, lite.g, lite.b, 0.40f));
        sr.circle(pos.x, pos.y + r * 0.14f, r - 2.5f);
        // Primary specular highlight — large soft blob upper-left
        sr.setColor(new Color(1f, 1f, 1f, 0.28f));
        sr.circle(pos.x - r * 0.18f, pos.y + r * 0.20f, r * 0.52f);
        // Secondary tight specular — sharp pinpoint glint
        sr.setColor(new Color(1f, 1f, 1f, 0.55f));
        sr.circle(pos.x - r * 0.28f, pos.y + r * 0.32f, r * 0.18f);

        // === Rim light arc: bottom-right edge catches back-light ===
        sr.setColor(new Color(lite.r, lite.g, lite.b, 0.55f));
        drawArc(sr, pos.x, pos.y, r - 1f, -60f, 120f, 2.0f);
        // Subtle secondary rim on opposite side
        sr.setColor(new Color(1f, 1f, 1f, 0.12f));
        drawArc(sr, pos.x, pos.y, r - 1f, 100f, 80f, 1.5f);

        // === Animal face ===
        drawAnimalFace(sr, pos.x, pos.y, r, color, dark, mid, lite);
    }

    /** Draws an arc as a series of small circles for a rim light effect. */
    private void drawArc(ShapeRenderer sr, float cx, float cy, float radius, float startDeg, float spanDeg, float thickness) {
        int segs = 12;
        for (int i = 0; i <= segs; i++) {
            float deg = startDeg + spanDeg * i / segs;
            float ax = cx + radius * MathUtils.cosDeg(deg);
            float ay = cy + radius * MathUtils.sinDeg(deg);
            sr.circle(ax, ay, thickness);
        }
    }

    private void drawAnimalFace(ShapeRenderer sr, float cx, float cy, float r, PlayerColor color,
                                 Color dark, Color mid, Color lite) {
        switch (color) {
            case RED:    drawLion3D(sr, cx, cy, r, dark, mid, lite); break;
            case BLUE:   drawElephant3D(sr, cx, cy, r, dark, mid, lite); break;
            case GREEN:  drawEagle3D(sr, cx, cy, r, dark, mid, lite); break;
            case YELLOW: drawHorse3D(sr, cx, cy, r, dark, mid, lite); break;
        }
    }

    // ── LION (Red) ── Dense spiked mane + detailed face + amber eyes + whiskers

    private void drawLion3D(ShapeRenderer sr, float cx, float cy, float r, Color dk, Color mid, Color lt) {
        float s = r * 0.50f;

        // Outer mane ring — dense dark spikes
        int spikes = 14;
        for (int i = 0; i < spikes; i++) {
            float a = i * 360f / spikes;
            float mx = cx + s * 0.92f * MathUtils.cosDeg(a);
            float my = cy + s * 0.92f * MathUtils.sinDeg(a);
            sr.setColor(new Color(dk.r * 0.8f, dk.g * 0.5f, dk.b * 0.3f, 1.0f));
            sr.circle(mx, my, s * 0.36f);
        }
        // Inner mane ring — warm lighter colour
        for (int i = 0; i < spikes; i++) {
            float a = i * 360f / spikes + 13f;
            float mx = cx + s * 0.74f * MathUtils.cosDeg(a);
            float my = cy + s * 0.74f * MathUtils.sinDeg(a);
            sr.setColor(new Color(lt.r, lt.g * 0.75f, lt.b * 0.5f, 0.55f));
            sr.circle(mx, my, s * 0.23f);
        }

        // Head — 3-layer sphere
        sr.setColor(dk);
        sr.circle(cx, cy, s * 0.60f);
        sr.setColor(mid);
        sr.circle(cx, cy, s * 0.54f);
        sr.setColor(new Color(lt.r, lt.g, lt.b, 0.28f));
        sr.circle(cx - s * 0.07f, cy + s * 0.09f, s * 0.40f);

        // Round ears with pink inner
        sr.setColor(dk);
        sr.circle(cx - s * 0.44f, cy + s * 0.44f, s * 0.19f);
        sr.circle(cx + s * 0.44f, cy + s * 0.44f, s * 0.19f);
        sr.setColor(new Color(0.9f, 0.55f, 0.55f, 0.45f));
        sr.circle(cx - s * 0.44f, cy + s * 0.44f, s * 0.10f);
        sr.circle(cx + s * 0.44f, cy + s * 0.44f, s * 0.10f);

        // Amber eyes with dark slit pupils
        sr.setColor(new Color(1.0f, 0.80f, 0.20f, 1f));
        sr.circle(cx - s * 0.20f, cy + s * 0.11f, s * 0.12f);
        sr.circle(cx + s * 0.20f, cy + s * 0.11f, s * 0.12f);
        sr.setColor(new Color(0.04f, 0.04f, 0.04f, 1f));
        sr.circle(cx - s * 0.20f, cy + s * 0.09f, s * 0.065f);
        sr.circle(cx + s * 0.20f, cy + s * 0.09f, s * 0.065f);
        sr.setColor(new Color(1f, 1f, 1f, 0.85f));
        sr.circle(cx - s * 0.22f, cy + s * 0.14f, s * 0.033f);
        sr.circle(cx + s * 0.18f, cy + s * 0.14f, s * 0.033f);

        // Muzzle bulge
        sr.setColor(new Color(lt.r, lt.g * 0.85f, lt.b * 0.75f, 0.35f));
        sr.circle(cx, cy - s * 0.12f, s * 0.30f);

        // Dark nose triangle
        sr.setColor(new Color(0.12f, 0.06f, 0.04f, 1f));
        sr.triangle(cx - s * 0.08f, cy - s * 0.07f,
                    cx + s * 0.08f, cy - s * 0.07f,
                    cx, cy - s * 0.22f);
        // Nose highlight
        sr.setColor(new Color(1f, 1f, 1f, 0.30f));
        sr.circle(cx - s * 0.02f, cy - s * 0.09f, s * 0.025f);

        // Mouth curve dots
        sr.setColor(new Color(dk.r, dk.g, dk.b, 0.55f));
        sr.circle(cx, cy - s * 0.23f, s * 0.022f);
        sr.circle(cx - s * 0.10f, cy - s * 0.30f, s * 0.022f);
        sr.circle(cx + s * 0.10f, cy - s * 0.30f, s * 0.022f);

        // Whisker dots (3 per side)
        sr.setColor(new Color(1f, 1f, 1f, 0.45f));
        sr.circle(cx - s * 0.28f, cy - s * 0.16f, s * 0.022f);
        sr.circle(cx - s * 0.34f, cy - s * 0.20f, s * 0.018f);
        sr.circle(cx - s * 0.38f, cy - s * 0.25f, s * 0.015f);
        sr.circle(cx + s * 0.28f, cy - s * 0.16f, s * 0.022f);
        sr.circle(cx + s * 0.34f, cy - s * 0.20f, s * 0.018f);
        sr.circle(cx + s * 0.38f, cy - s * 0.25f, s * 0.015f);
    }

    // ── ELEPHANT (Blue) ── Wide ears with veins + rounded head + curved trunk + ivory tusks

    private void drawElephant3D(ShapeRenderer sr, float cx, float cy, float r, Color dk, Color mid, Color lt) {
        float s = r * 0.50f;

        // Wide flapping ears — 3 layers for depth
        sr.setColor(new Color(lt.r, lt.g, lt.b, 0.25f));
        sr.circle(cx - s * 0.82f, cy + s * 0.10f, s * 0.62f);
        sr.circle(cx + s * 0.82f, cy + s * 0.10f, s * 0.62f);
        sr.setColor(dk);
        sr.circle(cx - s * 0.82f, cy + s * 0.10f, s * 0.52f);
        sr.circle(cx + s * 0.82f, cy + s * 0.10f, s * 0.52f);
        // Inner ear (warm rosy skin)
        sr.setColor(new Color(0.85f, 0.55f, 0.60f, 0.38f));
        sr.circle(cx - s * 0.82f, cy + s * 0.10f, s * 0.32f);
        sr.circle(cx + s * 0.82f, cy + s * 0.10f, s * 0.32f);
        // Ear vein lines (thin dark circles)
        sr.setColor(new Color(dk.r, dk.g, dk.b, 0.35f));
        sr.circle(cx - s * 0.78f, cy + s * 0.18f, s * 0.08f);
        sr.circle(cx - s * 0.88f, cy + s * 0.04f, s * 0.06f);
        sr.circle(cx + s * 0.78f, cy + s * 0.18f, s * 0.08f);
        sr.circle(cx + s * 0.88f, cy + s * 0.04f, s * 0.06f);

        // Head — 3-layer sphere
        sr.setColor(dk);
        sr.circle(cx, cy + s * 0.10f, s * 0.62f);
        sr.setColor(mid);
        sr.circle(cx, cy + s * 0.10f, s * 0.56f);
        sr.setColor(new Color(lt.r, lt.g, lt.b, 0.22f));
        sr.circle(cx - s * 0.06f, cy + s * 0.20f, s * 0.38f);

        // Forehead bump (distinctive)
        sr.setColor(new Color(lt.r, lt.g, lt.b, 0.18f));
        sr.circle(cx, cy + s * 0.42f, s * 0.28f);

        // Trunk — 5 segments, slight curve right
        float[] trunkX = { 0f, 0.02f, 0.05f, 0.09f, 0.12f };
        float[] trunkY = { -0.35f, -0.50f, -0.62f, -0.72f, -0.78f };
        float[] trunkR = { 0.17f, 0.14f, 0.12f, 0.10f, 0.08f };
        for (int i = 0; i < 5; i++) {
            float tx = cx + trunkX[i] * s;
            float ty = cy + trunkY[i] * s;
            float tr = trunkR[i] * s;
            sr.setColor(dk);
            sr.circle(tx, ty, tr + 1.2f);
            sr.setColor(mid);
            sr.circle(tx, ty, tr);
            // Highlight on each segment
            sr.setColor(new Color(lt.r, lt.g, lt.b, 0.22f));
            sr.circle(tx - tr * 0.25f, ty + tr * 0.25f, tr * 0.45f);
        }
        // Trunk tip curl
        sr.setColor(dk);
        sr.circle(cx + s * 0.18f, cy - s * 0.80f, s * 0.09f);

        // Ivory tusks
        sr.setColor(new Color(0.98f, 0.96f, 0.88f, 0.92f));
        sr.triangle(cx - s * 0.24f, cy - s * 0.10f,
                    cx - s * 0.17f, cy - s * 0.10f,
                    cx - s * 0.34f, cy - s * 0.48f);
        sr.triangle(cx + s * 0.24f, cy - s * 0.10f,
                    cx + s * 0.17f, cy - s * 0.10f,
                    cx + s * 0.34f, cy - s * 0.48f);
        // Tusk highlight
        sr.setColor(new Color(1f, 1f, 1f, 0.35f));
        sr.circle(cx - s * 0.26f, cy - s * 0.22f, s * 0.04f);
        sr.circle(cx + s * 0.26f, cy - s * 0.22f, s * 0.04f);

        // Small kind eyes
        sr.setColor(new Color(1f, 0.95f, 0.85f, 0.95f));
        sr.circle(cx - s * 0.24f, cy + s * 0.22f, s * 0.10f);
        sr.circle(cx + s * 0.24f, cy + s * 0.22f, s * 0.10f);
        sr.setColor(new Color(0.04f, 0.04f, 0.04f, 1f));
        sr.circle(cx - s * 0.24f, cy + s * 0.20f, s * 0.055f);
        sr.circle(cx + s * 0.24f, cy + s * 0.20f, s * 0.055f);
        sr.setColor(new Color(1f, 1f, 1f, 0.75f));
        sr.circle(cx - s * 0.26f, cy + s * 0.24f, s * 0.028f);
        sr.circle(cx + s * 0.22f, cy + s * 0.24f, s * 0.028f);
    }

    // ── EAGLE (Green) ── Fan crest + fierce brow + hooked beak + piercing yellow eyes

    private void drawEagle3D(ShapeRenderer sr, float cx, float cy, float r, Color dk, Color mid, Color lt) {
        float s = r * 0.50f;

        // Fan crest — 5 feather spikes graduating in height
        float[] crestA = { -30f, -12f, 6f, 24f, 42f };
        float[] crestH = { 0.68f, 0.82f, 0.90f, 0.80f, 0.65f };
        for (int i = 0; i < 5; i++) {
            float a = 80f + crestA[i];
            float tipX = cx + s * crestH[i] * MathUtils.cosDeg(a);
            float tipY = cy + s * crestH[i] * MathUtils.sinDeg(a);
            float baseX = cx + s * 0.38f * MathUtils.cosDeg(a);
            float baseY = cy + s * 0.38f * MathUtils.sinDeg(a);
            float perpX = s * 0.09f * MathUtils.cosDeg(a + 90f);
            float perpY = s * 0.09f * MathUtils.sinDeg(a + 90f);
            sr.setColor(new Color(lt.r, lt.g, lt.b, 0.55f));
            sr.triangle(baseX - perpX, baseY - perpY, baseX + perpX, baseY + perpY, tipX, tipY);
            sr.setColor(new Color(dk.r, dk.g, dk.b, 0.70f));
            sr.triangle(baseX, baseY, tipX - perpX * 0.3f, tipY - perpY * 0.3f, tipX, tipY);
        }

        // Head — slightly angular, flat-topped
        sr.setColor(dk);
        sr.circle(cx, cy + s * 0.06f, s * 0.54f);
        sr.setColor(mid);
        sr.circle(cx, cy + s * 0.06f, s * 0.48f);
        sr.setColor(new Color(lt.r, lt.g, lt.b, 0.22f));
        sr.circle(cx - s * 0.05f, cy + s * 0.14f, s * 0.32f);

        // Heavy brow ridge — gives fierce raptor expression
        sr.setColor(new Color(dk.r * 0.7f, dk.g * 0.7f, dk.b * 0.7f, 0.9f));
        sr.rect(cx - s * 0.44f, cy + s * 0.20f, s * 0.88f, s * 0.16f);
        // Brow highlight
        sr.setColor(new Color(1f, 1f, 1f, 0.10f));
        sr.rect(cx - s * 0.44f, cy + s * 0.32f, s * 0.88f, s * 0.05f);

        // Hooked beak — 3 layers: base, highlight, tip hook
        sr.setColor(new Color(0.72f, 0.52f, 0.05f, 1f));
        sr.triangle(cx - s * 0.16f, cy - s * 0.10f,
                    cx + s * 0.16f, cy - s * 0.10f,
                    cx, cy - s * 0.60f);
        sr.setColor(new Color(1.0f, 0.80f, 0.18f, 1f));
        sr.triangle(cx - s * 0.11f, cy - s * 0.07f,
                    cx + s * 0.11f, cy - s * 0.07f,
                    cx, cy - s * 0.46f);
        // Beak ridge highlight
        sr.setColor(new Color(1f, 0.95f, 0.55f, 0.55f));
        sr.triangle(cx - s * 0.04f, cy - s * 0.07f,
                    cx + s * 0.04f, cy - s * 0.07f,
                    cx, cy - s * 0.32f);
        // Hooked tip
        sr.setColor(new Color(0.55f, 0.38f, 0.04f, 1f));
        sr.triangle(cx - s * 0.04f, cy - s * 0.50f,
                    cx + s * 0.04f, cy - s * 0.50f,
                    cx + s * 0.08f, cy - s * 0.62f);

        // Fierce yellow eyes with dark ring
        sr.setColor(new Color(dk.r, dk.g, dk.b, 0.8f));
        sr.circle(cx - s * 0.21f, cy + s * 0.14f, s * 0.14f);
        sr.circle(cx + s * 0.21f, cy + s * 0.14f, s * 0.14f);
        sr.setColor(new Color(1.0f, 0.92f, 0.22f, 1f));
        sr.circle(cx - s * 0.21f, cy + s * 0.14f, s * 0.11f);
        sr.circle(cx + s * 0.21f, cy + s * 0.14f, s * 0.11f);
        sr.setColor(new Color(0.04f, 0.04f, 0.04f, 1f));
        sr.circle(cx - s * 0.21f, cy + s * 0.12f, s * 0.058f);
        sr.circle(cx + s * 0.21f, cy + s * 0.12f, s * 0.058f);
        sr.setColor(new Color(1f, 1f, 1f, 0.85f));
        sr.circle(cx - s * 0.23f, cy + s * 0.17f, s * 0.030f);
        sr.circle(cx + s * 0.19f, cy + s * 0.17f, s * 0.030f);
    }

    // ── HORSE (Yellow) ── Elongated face + wild flowing mane + pointed ears + flared nostrils

    private void drawHorse3D(ShapeRenderer sr, float cx, float cy, float r, Color dk, Color mid, Color lt) {
        float s = r * 0.50f;

        // Flowing mane — multi-strand on right side, cascading shape
        sr.setColor(new Color(dk.r, dk.g * 0.8f, dk.b * 0.5f, 0.85f));
        sr.rect(cx + s * 0.20f, cy + s * 0.08f, s * 0.18f, s * 0.72f);
        sr.triangle(cx + s * 0.20f, cy + s * 0.76f,
                    cx + s * 0.62f, cy + s * 0.52f,
                    cx + s * 0.44f, cy + s * 0.80f);
        sr.triangle(cx + s * 0.26f, cy + s * 0.60f,
                    cx + s * 0.56f, cy + s * 0.36f,
                    cx + s * 0.46f, cy + s * 0.64f);
        // Mane highlight strand
        sr.setColor(new Color(lt.r, lt.g, lt.b * 0.6f, 0.50f));
        sr.rect(cx + s * 0.24f, cy + s * 0.12f, s * 0.08f, s * 0.58f);

        // Elongated head — cranium sphere + snout sphere + neck connector
        sr.setColor(dk);
        sr.circle(cx, cy + s * 0.14f, s * 0.48f);  // cranium
        sr.circle(cx, cy - s * 0.30f, s * 0.38f);  // snout
        sr.setColor(mid);
        sr.circle(cx, cy + s * 0.14f, s * 0.42f);
        sr.circle(cx, cy - s * 0.30f, s * 0.32f);
        // Neck connector rect
        sr.setColor(mid);
        sr.rect(cx - s * 0.32f, cy - s * 0.30f, s * 0.64f, s * 0.44f);
        // Cranium highlight
        sr.setColor(new Color(lt.r, lt.g, lt.b, 0.22f));
        sr.circle(cx - s * 0.07f, cy + s * 0.22f, s * 0.30f);

        // Pointed ears — dark shell + light inner
        sr.setColor(dk);
        sr.triangle(cx - s * 0.30f, cy + s * 0.44f,
                    cx - s * 0.14f, cy + s * 0.44f,
                    cx - s * 0.25f, cy + s * 0.86f);
        sr.triangle(cx + s * 0.14f, cy + s * 0.44f,
                    cx + s * 0.30f, cy + s * 0.44f,
                    cx + s * 0.25f, cy + s * 0.86f);
        // Inner ear highlight
        sr.setColor(new Color(0.9f, 0.60f, 0.60f, 0.38f));
        sr.triangle(cx - s * 0.26f, cy + s * 0.48f,
                    cx - s * 0.18f, cy + s * 0.48f,
                    cx - s * 0.24f, cy + s * 0.70f);
        sr.triangle(cx + s * 0.18f, cy + s * 0.48f,
                    cx + s * 0.26f, cy + s * 0.48f,
                    cx + s * 0.24f, cy + s * 0.70f);

        // Large expressive eyes
        sr.setColor(new Color(1.0f, 0.96f, 0.82f, 0.95f));
        sr.circle(cx - s * 0.18f, cy + s * 0.18f, s * 0.11f);
        sr.circle(cx + s * 0.18f, cy + s * 0.18f, s * 0.11f);
        sr.setColor(new Color(0.06f, 0.04f, 0.01f, 1f));
        sr.circle(cx - s * 0.18f, cy + s * 0.16f, s * 0.062f);
        sr.circle(cx + s * 0.18f, cy + s * 0.16f, s * 0.062f);
        sr.setColor(new Color(1f, 1f, 1f, 0.75f));
        sr.circle(cx - s * 0.20f, cy + s * 0.21f, s * 0.028f);
        sr.circle(cx + s * 0.16f, cy + s * 0.21f, s * 0.028f);

        // Flared nostrils — two dark ovals
        sr.setColor(new Color(0.06f, 0.04f, 0.01f, 0.80f));
        sr.circle(cx - s * 0.12f, cy - s * 0.46f, s * 0.07f);
        sr.circle(cx + s * 0.12f, cy - s * 0.46f, s * 0.07f);
        // Nostril interior highlight
        sr.setColor(new Color(dk.r, dk.g, dk.b, 0.35f));
        sr.circle(cx - s * 0.10f, cy - s * 0.44f, s * 0.035f);
        sr.circle(cx + s * 0.10f, cy - s * 0.44f, s * 0.035f);
    }

    /** Draws a large animal for the intro screen. Public static so PlayerIntroScreen can use it. */
    public static void drawLargeAnimal(ShapeRenderer sr, float cx, float cy, float size, PlayerColor color) {
        Color main = BoardRenderer.getPlayerColor(color);
        Color dk = new Color(main.r * 0.25f, main.g * 0.25f, main.b * 0.25f, 1f);
        Color mid = new Color(main.r * 0.6f, main.g * 0.6f, main.b * 0.6f, 1f);
        Color lt = new Color(
            Math.min(1f, main.r * 1.3f + 0.12f),
            Math.min(1f, main.g * 1.3f + 0.12f),
            Math.min(1f, main.b * 1.3f + 0.12f), 1f);

        // Giant 3D disc
        sr.setColor(new Color(0f, 0f, 0f, 0.4f));
        sr.circle(cx + 5f, cy - 5f, size + 4f);
        sr.setColor(dk);
        sr.circle(cx, cy, size);
        sr.setColor(main);
        sr.circle(cx, cy, size - 4f);
        sr.setColor(new Color(lt.r, lt.g, lt.b, 0.25f));
        sr.circle(cx - size * 0.12f, cy + size * 0.12f, size * 0.6f);
        sr.setColor(new Color(1f, 1f, 1f, 0.15f));
        sr.circle(cx - size * 0.2f, cy + size * 0.22f, size * 0.3f);

        // Simulate a PieceRenderer instance temporarily by calling static helpers
        // We'll draw the face at large scale
        float r = size;
        switch (color) {
            case RED:    drawLionLarge(sr, cx, cy, r, dk, mid, lt); break;
            case BLUE:   drawElephantLarge(sr, cx, cy, r, dk, mid, lt); break;
            case GREEN:  drawEagleLarge(sr, cx, cy, r, dk, mid, lt); break;
            case YELLOW: drawHorseLarge(sr, cx, cy, r, dk, mid, lt); break;
        }
    }

    // Large-scale versions for intro screen (same logic, bigger)
    private static void drawLionLarge(ShapeRenderer sr, float cx, float cy, float r, Color dk, Color mid, Color lt) {
        float s = r * 0.55f;
        // Mane
        for (int i = 0; i < 14; i++) {
            float a = i * 360f / 14f;
            sr.setColor(dk);
            sr.circle(cx + s * 0.85f * MathUtils.cosDeg(a), cy + s * 0.85f * MathUtils.sinDeg(a), s * 0.32f);
        }
        for (int i = 0; i < 14; i++) {
            float a = i * 360f / 14f + 13f;
            sr.setColor(new Color(lt.r, lt.g, lt.b, 0.4f));
            sr.circle(cx + s * 0.7f * MathUtils.cosDeg(a), cy + s * 0.7f * MathUtils.sinDeg(a), s * 0.2f);
        }
        // Head
        sr.setColor(dk); sr.circle(cx, cy, s * 0.55f);
        sr.setColor(mid); sr.circle(cx, cy, s * 0.48f);
        sr.setColor(new Color(lt.r, lt.g, lt.b, 0.25f)); sr.circle(cx - s * 0.06f, cy + s * 0.06f, s * 0.34f);
        // Ears
        sr.setColor(dk); sr.circle(cx - s * 0.4f, cy + s * 0.4f, s * 0.15f);
        sr.circle(cx + s * 0.4f, cy + s * 0.4f, s * 0.15f);
        // Eyes
        sr.setColor(new Color(1f, 1f, 0.85f, 0.95f));
        sr.circle(cx - s * 0.16f, cy + s * 0.08f, s * 0.1f);
        sr.circle(cx + s * 0.16f, cy + s * 0.08f, s * 0.1f);
        sr.setColor(new Color(0.05f, 0.05f, 0.05f, 1f));
        sr.circle(cx - s * 0.16f, cy + s * 0.06f, s * 0.055f);
        sr.circle(cx + s * 0.16f, cy + s * 0.06f, s * 0.055f);
        sr.setColor(new Color(1f, 1f, 1f, 0.8f));
        sr.circle(cx - s * 0.18f, cy + s * 0.1f, s * 0.025f);
        sr.circle(cx + s * 0.14f, cy + s * 0.1f, s * 0.025f);
        // Nose
        sr.setColor(new Color(0.15f, 0.08f, 0.05f, 0.9f));
        sr.triangle(cx - s * 0.06f, cy - s * 0.06f, cx + s * 0.06f, cy - s * 0.06f, cx, cy - s * 0.16f);
    }

    private static void drawElephantLarge(ShapeRenderer sr, float cx, float cy, float r, Color dk, Color mid, Color lt) {
        float s = r * 0.55f;
        sr.setColor(new Color(lt.r, lt.g, lt.b, 0.3f));
        sr.circle(cx - s * 0.75f, cy + s * 0.05f, s * 0.55f);
        sr.circle(cx + s * 0.75f, cy + s * 0.05f, s * 0.55f);
        sr.setColor(dk);
        sr.circle(cx - s * 0.75f, cy + s * 0.05f, s * 0.45f);
        sr.circle(cx + s * 0.75f, cy + s * 0.05f, s * 0.45f);
        sr.setColor(dk); sr.circle(cx, cy + s * 0.05f, s * 0.58f);
        sr.setColor(mid); sr.circle(cx, cy + s * 0.05f, s * 0.5f);
        sr.setColor(new Color(lt.r, lt.g, lt.b, 0.2f)); sr.circle(cx - s * 0.05f, cy + s * 0.15f, s * 0.32f);
        // Trunk
        sr.setColor(dk); sr.circle(cx, cy - s * 0.35f, s * 0.14f);
        sr.setColor(mid); sr.circle(cx, cy - s * 0.35f, s * 0.11f);
        sr.setColor(dk); sr.circle(cx, cy - s * 0.5f, s * 0.12f);
        sr.setColor(dk); sr.circle(cx + s * 0.06f, cy - s * 0.62f, s * 0.10f);
        // Tusks
        sr.setColor(new Color(1f, 1f, 0.92f, 0.9f));
        sr.triangle(cx - s * 0.2f, cy - s * 0.1f, cx - s * 0.15f, cy - s * 0.1f, cx - s * 0.3f, cy - s * 0.42f);
        sr.triangle(cx + s * 0.2f, cy - s * 0.1f, cx + s * 0.15f, cy - s * 0.1f, cx + s * 0.3f, cy - s * 0.42f);
        // Eyes
        sr.setColor(new Color(1f, 1f, 0.9f, 0.95f));
        sr.circle(cx - s * 0.2f, cy + s * 0.18f, s * 0.08f);
        sr.circle(cx + s * 0.2f, cy + s * 0.18f, s * 0.08f);
        sr.setColor(new Color(0.05f, 0.05f, 0.05f, 1f));
        sr.circle(cx - s * 0.2f, cy + s * 0.16f, s * 0.045f);
        sr.circle(cx + s * 0.2f, cy + s * 0.16f, s * 0.045f);
    }

    private static void drawEagleLarge(ShapeRenderer sr, float cx, float cy, float r, Color dk, Color mid, Color lt) {
        float s = r * 0.55f;
        sr.setColor(new Color(lt.r, lt.g, lt.b, 0.45f));
        sr.triangle(cx - s * 0.12f, cy + s * 0.3f, cx, cy + s * 0.88f, cx + s * 0.06f, cy + s * 0.3f);
        sr.triangle(cx + s * 0.04f, cy + s * 0.3f, cx + s * 0.2f, cy + s * 0.78f, cx + s * 0.25f, cy + s * 0.3f);
        sr.triangle(cx - s * 0.28f, cy + s * 0.25f, cx - s * 0.15f, cy + s * 0.7f, cx - s * 0.04f, cy + s * 0.25f);
        sr.setColor(dk); sr.circle(cx, cy + s * 0.04f, s * 0.5f);
        sr.setColor(mid); sr.circle(cx, cy + s * 0.04f, s * 0.44f);
        sr.setColor(dk); sr.rect(cx - s * 0.4f, cy + s * 0.15f, s * 0.8f, s * 0.12f);
        sr.setColor(new Color(0.85f, 0.62f, 0.08f, 1f));
        sr.triangle(cx - s * 0.12f, cy - s * 0.1f, cx + s * 0.12f, cy - s * 0.1f, cx, cy - s * 0.52f);
        sr.setColor(new Color(1f, 0.78f, 0.15f, 1f));
        sr.triangle(cx - s * 0.08f, cy - s * 0.06f, cx + s * 0.08f, cy - s * 0.06f, cx, cy - s * 0.38f);
        sr.setColor(new Color(1f, 0.95f, 0.4f, 1f));
        sr.circle(cx - s * 0.18f, cy + s * 0.12f, s * 0.1f);
        sr.circle(cx + s * 0.18f, cy + s * 0.12f, s * 0.1f);
        sr.setColor(new Color(0.05f, 0.05f, 0.05f, 1f));
        sr.circle(cx - s * 0.18f, cy + s * 0.10f, s * 0.055f);
        sr.circle(cx + s * 0.18f, cy + s * 0.10f, s * 0.055f);
    }

    private static void drawHorseLarge(ShapeRenderer sr, float cx, float cy, float r, Color dk, Color mid, Color lt) {
        float s = r * 0.55f;
        sr.setColor(new Color(lt.r, lt.g, lt.b, 0.35f));
        sr.rect(cx + s * 0.16f, cy + s * 0.08f, s * 0.2f, s * 0.7f);
        sr.setColor(dk); sr.circle(cx, cy + s * 0.1f, s * 0.44f);
        sr.circle(cx, cy - s * 0.26f, s * 0.34f);
        sr.setColor(mid); sr.circle(cx, cy + s * 0.1f, s * 0.38f);
        sr.circle(cx, cy - s * 0.26f, s * 0.28f);
        sr.setColor(mid); sr.rect(cx - s * 0.28f, cy - s * 0.26f, s * 0.56f, s * 0.36f);
        sr.setColor(dk);
        sr.triangle(cx - s * 0.26f, cy + s * 0.38f, cx - s * 0.12f, cy + s * 0.38f, cx - s * 0.22f, cy + s * 0.78f);
        sr.triangle(cx + s * 0.12f, cy + s * 0.38f, cx + s * 0.26f, cy + s * 0.38f, cx + s * 0.22f, cy + s * 0.78f);
        sr.setColor(new Color(1f, 1f, 0.88f, 0.95f));
        sr.circle(cx - s * 0.14f, cy + s * 0.14f, s * 0.09f);
        sr.circle(cx + s * 0.14f, cy + s * 0.14f, s * 0.09f);
        sr.setColor(new Color(0.08f, 0.05f, 0.02f, 1f));
        sr.circle(cx - s * 0.14f, cy + s * 0.12f, s * 0.05f);
        sr.circle(cx + s * 0.14f, cy + s * 0.12f, s * 0.05f);
        sr.setColor(new Color(0.08f, 0.05f, 0.02f, 0.7f));
        sr.circle(cx - s * 0.08f, cy - s * 0.42f, s * 0.05f);
        sr.circle(cx + s * 0.08f, cy - s * 0.42f, s * 0.05f);
    }
}
