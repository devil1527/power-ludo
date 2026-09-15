package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.hiddenpower.ludo.HiddenPowersLudo;
import com.hiddenpower.ludo.engine.CaptureResult;
import com.hiddenpower.ludo.engine.GameEngine;
import com.hiddenpower.ludo.engine.IMoveValidator;
import com.hiddenpower.ludo.engine.MoveValidator;
import com.hiddenpower.ludo.engine.RandomDiceRoller;
import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.input.UnifiedInputHandler;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.LocationType;
import com.hiddenpower.ludo.model.Piece;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.model.PlayerColor;
import com.hiddenpower.ludo.model.TurnPhase;
import com.hiddenpower.ludo.model.TurnState;
import com.hiddenpower.ludo.audio.AudioManager;
import com.hiddenpower.ludo.render.BoardRenderer;
import com.hiddenpower.ludo.render.DiceRenderer;
import com.hiddenpower.ludo.render.Fonts;
import com.hiddenpower.ludo.render.PieceRenderer;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.power.PowerEngine;
import com.hiddenpower.ludo.power.PowerEngineFactory;

import java.util.List;

/**
 * The main gameplay screen with polished visual redesign.
 * <p>
 * Features:
 * - Warm wood-toned background
 * - Player info panels in corners with glowing active indicator
 * - Contextual dice positioning near the active player
 * - Status bar at the bottom
 * - Animal-themed piece tokens
 */
public class GamePlayScreen implements Screen, UnifiedInputHandler.InputCallback {

    private enum UIState {
        WAITING_FOR_ROLL,
        ROLLING,
        WAITING_FOR_PIECE_SELECTION,
        ANIMATING_MOVE,
        TURN_ENDING,
        GAME_OVER
    }

    private final HiddenPowersLudo game;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont font;
    private BitmapFont smallFont;
    private BitmapFont topBarFont;
    private BitmapFont menuBtnFont;
    private GlyphLayout glyphLayout;

    // Renderers
    private BoardRenderer boardRenderer;
    private PieceRenderer pieceRenderer;
    private DiceRenderer diceRenderer;

    // Input
    private UnifiedInputHandler inputHandler;

    // Game logic
    private GameEngine gameEngine;
    private GameState gameState;
    private IMoveValidator moveValidator;

    // UI state
    private UIState uiState;
    private List<Piece> movablePieces;
    private Piece lastMovedPiece;
    private float turnEndTimer;
    private static final float TURN_END_DELAY = 0.5f;

    // Status message
    private String statusMessage = "";

    // Screen dimensions
    private int screenWidth = 800;
    private int screenHeight = 800;

    // Animation timer
    private float stateTime = 0f;

    // Menu/pause button
    private float menuBtnX, menuBtnY;
    private float menuBtnW, menuBtnH;

    // Debug: toggle cell number overlay (helps verify movement counts)
    private static final boolean showCellNumbers = false;

    private GameState providedState;
    private PowerEngine powerEngine;
    private PowerHud powerHud;

    public GamePlayScreen(HiddenPowersLudo game, GameState providedState) {
        this.game = game;
        this.providedState = providedState;
    }

    public GamePlayScreen(HiddenPowersLudo game) {
        this.game = game;
    }

    @Override
    public void show() {
        shapeRenderer = new ShapeRenderer();
        spriteBatch = new SpriteBatch();
        glyphLayout = new GlyphLayout();

        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();
        ScreenScale.update(screenWidth, screenHeight);
        generateFonts();

        // Initialize renderers
        boardRenderer = new BoardRenderer();
        boardRenderer.recalculateLayout(screenWidth, screenHeight);

        diceRenderer = new DiceRenderer();
        diceRenderer.setScreenSize(screenWidth, screenHeight);
        float[] boardRect = boardRenderer.getBoardRect();
        diceRenderer.setBoardRect(boardRect[0], boardRect[1], boardRect[2]);

        pieceRenderer = new PieceRenderer(boardRenderer);

        // Initialize input
        inputHandler = new UnifiedInputHandler(boardRenderer, diceRenderer);
        inputHandler.setCallback(this);
        inputHandler.setScreenHeight(screenHeight);
        Gdx.input.setInputProcessor(inputHandler);

        // Initialize game engine
        EventBus eventBus = new EventBus();
        moveValidator = new MoveValidator();
        gameEngine = new GameEngine(new RandomDiceRoller(), moveValidator, eventBus);
        powerEngine = PowerEngineFactory.createPowerEngine();
        powerEngine.registerWithEventBus(eventBus);

        // Start a 4-player game
        // Use the provided GameState (with correct player count from setup) or default to 4 players
        if (providedState != null) {
            gameState = providedState;
        } else {
            gameState = gameEngine.initializeSession(4);
        }
        inputHandler.setGameState(gameState);

        // Begin first turn
        powerEngine.setGameState(gameState);
        setupPowerHud();
        gameEngine.beginTurn(gameState);
        uiState = UIState.WAITING_FOR_ROLL;
        updateDiceForActivePlayer();
        updateStatusMessage();
    }

    private void generateFonts() {
        if (font        != null) font.dispose();
        if (smallFont   != null) smallFont.dispose();
        if (topBarFont  != null) topBarFont.dispose();
        if (menuBtnFont != null) menuBtnFont.dispose();
        font        = Fonts.generate(ScreenScale.sp(24), Color.WHITE, true);
        smallFont   = Fonts.generate(ScreenScale.sp(18), Color.WHITE, false);
        topBarFont  = Fonts.generate(ScreenScale.sp(20), new Color(1f, 0.88f, 0.28f, 1f), true);
        menuBtnFont = Fonts.generate(ScreenScale.sp(14), new Color(0.90f, 0.86f, 0.95f, 1f), false);
        menuBtnW    = ScreenScale.dp(70);
        menuBtnH    = ScreenScale.dp(32);
    }

    @Override
    public void render(float delta) {
        stateTime += delta;
        // Update
        update(delta);

        // Clear screen — deep indigo
        Gdx.gl.glClearColor(0.05f, 0.04f, 0.12f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // Enable blending for transparency
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // Render board
        boardRenderer.render(shapeRenderer);

        // Render pieces
        pieceRenderer.render(shapeRenderer, gameState, movablePieces);

        // Render dice
        diceRenderer.render(shapeRenderer);

        // Render player info panels
        drawPlayerPanels();

        // Render top status bar
        drawStatusBar();

        // Render UI text overlays
        renderUI();

        // Render power HUD (buttons, target highlights, reveal overlay)
        if (powerHud != null) {
            powerHud.render(shapeRenderer, spriteBatch, font, smallFont);
        }
    }

    private void update(float delta) {
        if (powerHud != null) powerHud.update(delta);
        switch (uiState) {
            case ROLLING:
                boolean rollComplete = diceRenderer.update(delta);
                pieceRenderer.update(delta); // Keep pulse running
                if (rollComplete) {
                    onRollComplete();
                }
                break;

            case ANIMATING_MOVE:
                boolean stillAnimating = pieceRenderer.update(delta);
                if (!stillAnimating) {
                    onMoveAnimationComplete();
                }
                break;

            case TURN_ENDING:
                pieceRenderer.update(delta);
                turnEndTimer -= delta;
                if (turnEndTimer <= 0) {
                    advanceToNextTurn();
                }
                break;

            default:
                pieceRenderer.update(delta); // Keep pulse animation running
                break;
        }
    }

    // ========== Input Callbacks ==========

    @Override
    public void onDiceClicked() {
        if (powerHud != null && powerHud.isBusy()) return;
        if (uiState != UIState.WAITING_FOR_ROLL) return;

        gameEngine.rollDice(gameState);
        TurnState turn = gameState.getCurrentTurn();
        int result = turn.getDiceResult();
        AudioManager.getInstance().playDiceRoll();

        if (gameEngine.isThirdConsecutiveSix(turn)) {
            gameEngine.handleThirdConsecutiveSix(gameState);
            diceRenderer.startRoll(result);
            statusMessage = getActivePlayerName() + " rolled three 6s! Turn lost.";
            uiState = UIState.ROLLING;
            return;
        }

        diceRenderer.startRoll(result);
        uiState = UIState.ROLLING;
    }

    @Override
    public void onPieceClicked(Piece piece) {
        if (powerHud != null && powerHud.isBusy()) return;
        if (uiState != UIState.WAITING_FOR_PIECE_SELECTION) return;
        if (movablePieces == null || !movablePieces.contains(piece)) return;
        AudioManager.getInstance().playPieceMove();

        // Capture the piece's location type BEFORE the move to determine animation cell count
        LocationType fromLocationType = piece.getLocation().getType();

        Vector2 fromPos = pieceRenderer.getPieceScreenPosition(piece, gameState);

        lastMovedPiece = piece;
        gameEngine.movePiece(gameState, piece);

        Vector2 toPos = pieceRenderer.getPieceScreenPosition(piece, gameState);

        if (fromPos != null && toPos != null) {
            // When a piece exits the starting area, it only moves 1 visual hop (to entry cell),
            // even though the dice value is 6. Use 1 for animation duration so the exit doesn't
            // appear to take 6 cells worth of time, which confuses users into thinking extra
            // movement occurred.
            int cellCount;
            if (fromLocationType == LocationType.STARTING_AREA) {
                cellCount = 1;
            } else {
                cellCount = gameState.getCurrentTurn().getDiceResult();
            }
            pieceRenderer.startAnimation(piece.getOwner(), piece.getId(), fromPos, toPos, cellCount);
        }

        movablePieces = null;
        inputHandler.setSelectablePieces(null);

        uiState = UIState.ANIMATING_MOVE;
        int diceValue = gameState.getCurrentTurn().getDiceResult();
        statusMessage = getActivePlayerName() + " moves piece " + (piece.getId() + 1) + " (" + diceValue + ")";
    }

    // ========== Turn Flow ==========

    private void onRollComplete() {
        TurnState turn = gameState.getCurrentTurn();

        if (turn.getPhase() == TurnPhase.TURN_END) {
            startTurnEnd();
            return;
        }

        turn.setPhase(TurnPhase.MOVEMENT);

        Player activePlayer = turn.getActivePlayer();
        int diceValue = turn.getDiceResult();
        movablePieces = moveValidator.getMovablePieces(gameState, activePlayer, diceValue);

        if (movablePieces.isEmpty()) {
            handleNoValidMoves();
        } else {
            // Always let player select their piece (no auto-select)
            inputHandler.setSelectablePieces(movablePieces);
            uiState = UIState.WAITING_FOR_PIECE_SELECTION;
            statusMessage = getActivePlayerName() + " rolled " + diceValue + ". Select a piece to move.";
        }
    }

    private void onMoveAnimationComplete() {
        TurnState turn = gameState.getCurrentTurn();

        CaptureResult captureResult = CaptureResult.noCapture();

        if (lastMovedPiece != null) {
            captureResult = gameEngine.checkCapture(gameState, lastMovedPiece);
            if (captureResult.isCaptureOccurred()) {
                gameEngine.executeCapture(gameState, captureResult);
                statusMessage = getActivePlayerName() + " captured!";
            }
        }

        gameEngine.checkAndUpdateRankings(gameState);

        if (gameEngine.isGameOver(gameState)) {
            uiState = UIState.GAME_OVER;
            statusMessage = "Game Over! " + getWinnerName() + " wins!";
            game.showVictory(gameState.getRankings());
            return;
        }

        if (gameEngine.shouldGrantBonusTurn(turn, captureResult)) {
            gameEngine.beginBonusTurn(gameState);
            diceRenderer.reset();
            uiState = UIState.WAITING_FOR_ROLL;
            statusMessage = getActivePlayerName() + " gets a bonus turn! Roll again.";
            inputHandler.setGameState(gameState);
            updateDiceForActivePlayer();
        } else {
            startTurnEnd();
        }
    }

    private void handleNoValidMoves() {
        TurnState turn = gameState.getCurrentTurn();
        statusMessage = getActivePlayerName() + " rolled " + turn.getDiceResult() + " but has no valid moves.";

        CaptureResult noCapture = CaptureResult.noCapture();
        if (gameEngine.shouldGrantBonusTurn(turn, noCapture)) {
            gameEngine.beginBonusTurn(gameState);
            diceRenderer.reset();
            uiState = UIState.WAITING_FOR_ROLL;
            statusMessage = getActivePlayerName() + " has no moves but rolled 6. Bonus turn!";
            inputHandler.setGameState(gameState);
            updateDiceForActivePlayer();
        } else {
            startTurnEnd();
        }
    }

    private void startTurnEnd() {
        uiState = UIState.TURN_ENDING;
        turnEndTimer = TURN_END_DELAY;
    }

    private void advanceToNextTurn() {
        gameEngine.advanceToNextPlayer(gameState);
        powerEngine.setGameState(gameState);
        setupPowerHud();
        gameEngine.beginTurn(gameState);
        diceRenderer.reset();
        movablePieces = null;
        lastMovedPiece = null;
        inputHandler.setSelectablePieces(null);
        inputHandler.setGameState(gameState);
        uiState = UIState.WAITING_FOR_ROLL;
        updateDiceForActivePlayer();
        updateStatusMessage();
    }

    private void updateDiceForActivePlayer() {
        PlayerColor activeColor = gameState.getActivePlayer().getColor();
        diceRenderer.setActivePlayer(activeColor);
    }

    // ========== UI Rendering ==========

    /**
     * Draws player info panels — premium dark corner panels with colour dot,
     * power availability indicators, and a glowing ring for the active player.
     */
    private void drawPlayerPanels() {
        float panelW = 88f;
        float panelH = 58f;
        float margin = 12f;
        float r = 10f;

        PlayerColor activeColor = gameState.getActivePlayer().getColor();
        com.badlogic.gdx.math.MathUtils mathUtils = null; // just for ref
        float pulse = 0.40f + 0.28f * com.badlogic.gdx.math.MathUtils.sin(stateTime * 3.5f);

        for (Player player : gameState.getPlayers()) {
            PlayerColor color = player.getColor();
            boolean isActive = (color == activeColor);
            boolean isEliminated = player.isEliminated();

            float px, py;
            // Bottom UI occupies y=0..78 (status strip 36 + power HUD buttons 44).
            // Top UI occupies y=screenHeight-48..screenHeight (top status bar).
            // Place panels just outside those zones with a small extra margin.
            float bottomPanelY = 82f;                              // above power HUD row
            float topPanelY    = screenHeight - panelH - 52f;     // below top status bar
            switch (color) {
                case RED:    px = margin;                         py = bottomPanelY; break;
                case YELLOW: px = screenWidth - panelW - margin; py = bottomPanelY; break;
                case GREEN:  px = screenWidth - panelW - margin; py = topPanelY;    break;
                case BLUE:   px = margin;                         py = topPanelY;    break;
                default: continue;
            }

            Color pc = BoardRenderer.getPlayerColor(color);

            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

            if (isActive) {
                // Pulsing glow ring
                shapeRenderer.setColor(new Color(pc.r, pc.g, pc.b, pulse));
                com.hiddenpower.ludo.render.UiSkin.drawRR(shapeRenderer, px - 6, py - 6, panelW + 12, panelH + 12, r + 4);
            }

            // Panel body
            float alpha = isEliminated ? 0.35f : 0.92f;
            shapeRenderer.setColor(new Color(0.08f, 0.06f, 0.18f, alpha));
            com.hiddenpower.ludo.render.UiSkin.drawRR(shapeRenderer, px, py, panelW, panelH, r);

            // Colour accent bar on top
            shapeRenderer.setColor(new Color(pc.r, pc.g, pc.b, isEliminated ? 0.3f : 0.9f));
            com.hiddenpower.ludo.render.UiSkin.drawRR(shapeRenderer, px, py + panelH - 6f, panelW, 6f, r);

            // Colour dot
            shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.4f));
            shapeRenderer.circle(px + 18f, py + panelH / 2f - 4f, 13f);
            shapeRenderer.setColor(isEliminated ? new Color(pc.r, pc.g, pc.b, 0.3f) : pc);
            shapeRenderer.circle(px + 18f, py + panelH / 2f - 4f, 11f);

            // Power status dots (2 powers)
            com.hiddenpower.ludo.power.PowerInstance[] powers = player.getPowers();
            for (int pi = 0; pi < 2; pi++) {
                float dotX = px + panelW - 22f + pi * 14f;
                float dotY = py + 14f;
                boolean hasPower = powers != null && pi < powers.length && powers[pi] != null;
                boolean consumed = hasPower && powers[pi].isRevealed();
                shapeRenderer.setColor(hasPower && !consumed
                    ? new Color(0.30f, 0.90f, 0.40f, 0.90f)
                    : new Color(0.40f, 0.36f, 0.45f, 0.60f));
                shapeRenderer.circle(dotX, dotY, 5f);
            }

            shapeRenderer.end();

            // Text
            spriteBatch.begin();
            String name = colorName(color);
            smallFont.setColor(isEliminated
                ? new Color(0.45f, 0.42f, 0.55f, 0.7f)
                : new Color(isActive ? 1f : 0.82f, isActive ? 0.95f : 0.88f, isActive ? 0.60f : 0.96f, 1f));
            smallFont.draw(spriteBatch, isEliminated ? name + " OUT" : name,
                    px + 34f, py + panelH - 12f);
            spriteBatch.end();
        }
    }

    private String colorName(PlayerColor c) {
        switch (c) {
            case RED: return "Red"; case BLUE: return "Blue";
            case GREEN: return "Green"; case YELLOW: return "Yellow";
            default: return "???";
        }
    }

    /**
     * Draws a premium top status bar showing current player and status message.
     */
    private void drawStatusBar() {
        // Top bar background
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(new Color(0.07f, 0.05f, 0.15f, 0.92f));
        shapeRenderer.rect(0, screenHeight - 48f, screenWidth, 48f);
        // Active player colour accent line
        Color ac = BoardRenderer.getPlayerColor(gameState.getActivePlayer().getColor());
        shapeRenderer.setColor(new Color(ac.r, ac.g, ac.b, 0.85f));
        shapeRenderer.rect(0, screenHeight - 50f, screenWidth, 3f);

        // Bottom status strip
        shapeRenderer.setColor(new Color(0.07f, 0.05f, 0.15f, 0.88f));
        shapeRenderer.rect(0, 0, screenWidth, 36f);
        shapeRenderer.setColor(new Color(1f, 0.82f, 0.20f, 0.5f));
        shapeRenderer.rect(0, 35f, screenWidth, 2f);

        // Menu button
        menuBtnX = screenWidth - menuBtnW - 8f;
        menuBtnY = screenHeight - menuBtnH - 8f;
        shapeRenderer.setColor(new Color(0.18f, 0.15f, 0.30f, 0.90f));
        com.hiddenpower.ludo.render.UiSkin.drawRR(shapeRenderer, menuBtnX, menuBtnY, menuBtnW, menuBtnH, 6f);
        shapeRenderer.setColor(new Color(0.60f, 0.55f, 0.80f, 0.80f));
        shapeRenderer.rect(menuBtnX + 2, menuBtnY + 2, menuBtnW - 4, 2f);
        shapeRenderer.end();

        // Text
        spriteBatch.begin();
        topBarFont.setColor(ac);
        String activeLabel = colorName(gameState.getActivePlayer().getColor()) + "'s Turn";
        topBarFont.draw(spriteBatch, activeLabel, 12f, screenHeight - 16f);

        smallFont.setColor(new Color(0.88f, 0.86f, 0.96f, 0.9f));
        smallFont.draw(spriteBatch, statusMessage, 12f, 24f);

        menuBtnFont.setColor(new Color(0.80f, 0.78f, 0.92f, 1f));
        glyphLayout.setText(menuBtnFont, "MENU");
        menuBtnFont.draw(spriteBatch, "MENU", menuBtnX + (menuBtnW - glyphLayout.width) / 2f, menuBtnY + menuBtnH / 2f + glyphLayout.height / 2f);
        spriteBatch.end();
    }

    private void renderUI() {
        spriteBatch.begin();

        // Active player name at top center
        Player activePlayer = gameState.getActivePlayer();
        Color playerTextColor = BoardRenderer.getPlayerColor(activePlayer.getColor());
        font.setColor(playerTextColor);
        String playerText = getAnimalName(activePlayer.getColor()) + " (" + activePlayer.getColor().name() + ")";
        glyphLayout.setText(font, playerText);
        font.draw(spriteBatch, playerText, (screenWidth - glyphLayout.width) / 2f, screenHeight - 10);

        // Instructions based on state
        TurnState turn = gameState.getCurrentTurn();
        smallFont.setColor(new Color(1f, 1f, 0.9f, 0.9f));
        switch (uiState) {
            case WAITING_FOR_ROLL:
                smallFont.draw(spriteBatch, "Tap dice to roll", screenWidth / 2f - 45, 100);
                break;
            case WAITING_FOR_PIECE_SELECTION:
                smallFont.draw(spriteBatch, "Select a piece", screenWidth / 2f - 40, 100);
                break;
            case GAME_OVER:
                font.setColor(new Color(1f, 0.85f, 0.2f, 1f));
                font.draw(spriteBatch, "GAME OVER", screenWidth / 2f - 55, screenHeight / 2f + 20);
                font.setColor(Color.WHITE);
                font.draw(spriteBatch, getWinnerName() + " wins!", screenWidth / 2f - 40, screenHeight / 2f - 10);
                break;
            default:
                break;
        }

        // Dice result display
        if (turn != null && turn.getDiceResult() > 0 && !diceRenderer.isRolling()) {
            smallFont.setColor(Color.WHITE);
            float[] bounds = diceRenderer.getBounds();
            smallFont.draw(spriteBatch, "" + turn.getDiceResult(),
                    bounds[0] + bounds[2] / 2f - 4, bounds[1] + bounds[3] + 18);
        }

        // Debug: Render cell numbers on shared path cells for movement verification
        if (showCellNumbers) {
            smallFont.setColor(new Color(0.2f, 0.2f, 0.2f, 0.85f));
            smallFont.getData().setScale(0.6f);
            int cs = boardRenderer.getCellSize();
            for (int i = 0; i < 52; i++) {
                Vector2 cellPos = boardRenderer.getSharedPathPosition(i);
                smallFont.draw(spriteBatch, String.valueOf(i),
                        cellPos.x + cs * 0.15f, cellPos.y + cs * 0.75f);
            }
            smallFont.getData().setScale(0.9f);
        }

        spriteBatch.end();
    }

    // ========== Helpers ==========

    private String getAnimalName(PlayerColor color) {
        switch (color) {
            case RED: return "Lion";
            case BLUE: return "Elephant";
            case GREEN: return "Eagle";
            case YELLOW: return "Horse";
            default: return "";
        }
    }

    private void updateStatusMessage() {
        statusMessage = getAnimalName(gameState.getActivePlayer().getColor())
                + " (" + getActivePlayerName() + ") - Tap dice to roll.";
    }

    private String getActivePlayerName() {
        return gameState.getActivePlayer().getColor().name();
    }

    /**
     * Returns true if the player has pieces in the starting area AND the dice is 6.
     * Used to prevent auto-selection when the player might want to bring out a new piece
     * (even if the entry is currently blocked - because the blocking piece could move first).
     */
    private boolean hasStartingAreaPiecesWithSix(Player player, int diceValue) {
        if (diceValue != 6) return false;
        for (Piece piece : player.getPieces()) {
            if (piece.getLocation().getType() == LocationType.STARTING_AREA) {
                return true;
            }
        }
        return false;
    }

    private String getWinnerName() {
        List<Player> rankings = gameState.getRankings();
        if (rankings.isEmpty()) return "Unknown";
        return rankings.get(0).getColor().name();
    }

    // ========== Power HUD ==========

    private void setupPowerHud() {
        powerHud = new PowerHud(powerEngine, (piece) -> {
            Vector2 v = pieceRenderer.getPieceScreenPosition(piece, gameState);
            return v == null ? null : new float[] { v.x, v.y };
        });
        powerHud.setGameState(gameState);
        powerHud.setScreenSize(screenWidth, screenHeight);
        powerHud.setListener(new PowerHud.PowerListener() {
            @Override public void onPowerResolved(boolean insteadOfMove) {
                GamePlayScreen.this.onPowerResolved(insteadOfMove);
            }
            @Override public void onTargetSelectionStarted() { }
            @Override public void onTargetSelectionEnded() { }
        });
        inputHandler.setTouchPreProcessor((x, y) -> powerHud.handleTouch(x, y));
    }

    /** Called by PowerHud after a power fully resolves (post reveal). */
    private void onPowerResolved(boolean insteadOfMove) {
        inputHandler.setGameState(gameState);
        if (insteadOfMove) {
            // Power replaced normal movement: run post-move processing (capture, bonus, turn end).
            lastMovedPiece = null;
            movablePieces = null;
            inputHandler.setSelectablePieces(null);
            onMoveAnimationComplete();
        }
        updateStatusMessage();
    }


    // ========== Screen Lifecycle ==========

    @Override
    public void resize(int width, int height) {
        this.screenWidth = width;
        this.screenHeight = height;
        ScreenScale.update(width, height);
        generateFonts();
        inputHandler.setScreenHeight(height);
        boardRenderer.recalculateLayout(width, height);
        if (powerHud != null) powerHud.setScreenSize(width, height);
        diceRenderer.setScreenSize(width, height);
        float[] boardRect = boardRenderer.getBoardRect();
        diceRenderer.setBoardRect(boardRect[0], boardRect[1], boardRect[2]);
        updateDiceForActivePlayer();
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void hide() {
        dispose();
    }

    @Override
    public void dispose() {
        if (powerHud     != null) powerHud.dispose();
        if (shapeRenderer!= null) shapeRenderer.dispose();
        if (spriteBatch  != null) spriteBatch.dispose();
        if (font         != null) font.dispose();
        if (smallFont    != null) smallFont.dispose();
        if (topBarFont   != null) topBarFont.dispose();
        if (menuBtnFont  != null) menuBtnFont.dispose();
    }
}
