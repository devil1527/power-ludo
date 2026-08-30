package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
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
import com.hiddenpower.ludo.render.BoardRenderer;
import com.hiddenpower.ludo.render.DiceRenderer;
import com.hiddenpower.ludo.render.PieceRenderer;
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
        font = com.hiddenpower.ludo.render.Fonts.generate(24, com.badlogic.gdx.graphics.Color.WHITE, true);
        smallFont = com.hiddenpower.ludo.render.Fonts.generate(18, com.badlogic.gdx.graphics.Color.WHITE, false);

        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();

        // Initialize renderers
        boardRenderer = new BoardRenderer();
        boardRenderer.recalculateLayout(screenWidth, screenHeight);

        diceRenderer = new DiceRenderer();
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
        if (providedState != null) { gameState = providedState; } else { gameState = gameEngine.initializeSession(4); }
        inputHandler.setGameState(gameState);

        // Begin first turn
        powerEngine.setGameState(gameState);
        setupPowerHud();
        gameEngine.beginTurn(gameState);
        uiState = UIState.WAITING_FOR_ROLL;
        updateDiceForActivePlayer();
        updateStatusMessage();
    }

    @Override
    public void render(float delta) {
        // Update
        update(delta);

        // Clear screen with darker warm brown
        Gdx.gl.glClearColor(0.35f, 0.22f, 0.10f, 1f);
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

        // Render status bar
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
     * Draws player info panels in the four corners.
     */
    private void drawPlayerPanels() {
        float[] boardRect = boardRenderer.getBoardRect();
        float bx = boardRect[0];
        float by = boardRect[1];
        float bs = boardRect[2];
        float panelW = 70f;
        float panelH = 50f;
        float margin = 8f;

        PlayerColor activeColor = gameState.getActivePlayer().getColor();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        for (PlayerColor color : PlayerColor.values()) {
            float px, py;
            switch (color) {
                case RED:
                    px = bx + margin;
                    py = by + margin + 90f; // Above dice area
                    break;
                case YELLOW:
                    px = bx + bs - panelW - margin;
                    py = by + margin + 90f;
                    break;
                case GREEN:
                    px = bx + bs - panelW - margin;
                    py = by + bs - panelH - margin - 90f;
                    break;
                case BLUE:
                    px = bx + margin;
                    py = by + bs - panelH - margin - 90f;
                    break;
                default:
                    continue;
            }

            // Panel background
            if (color == activeColor) {
                // Glowing border for active player
                shapeRenderer.setColor(new Color(1f, 0.9f, 0.3f, 0.6f));
                shapeRenderer.rect(px - 3, py - 3, panelW + 6, panelH + 6);
            }

            shapeRenderer.setColor(new Color(0.2f, 0.15f, 0.1f, 0.7f));
            shapeRenderer.rect(px, py, panelW, panelH);

            // Player color dot
            shapeRenderer.setColor(BoardRenderer.getPlayerColor(color));
            shapeRenderer.circle(px + 15, py + panelH / 2f, 10);

            // Small animal icon next to it
            shapeRenderer.setColor(new Color(1f, 1f, 1f, 0.6f));
            shapeRenderer.circle(px + 40, py + panelH / 2f, 6);
        }

        shapeRenderer.end();

        // Draw "Your Turn!" text near the active player panel
        spriteBatch.begin();
        float[] boardR = boardRenderer.getBoardRect();
        float tbx = boardR[0];
        float tby = boardR[1];
        float tbs = boardR[2];

        smallFont.setColor(new Color(1f, 0.95f, 0.4f, 1f));
        switch (activeColor) {
            case RED:
                smallFont.draw(spriteBatch, "Your Turn!", tbx + 8, tby + 155);
                break;
            case YELLOW:
                smallFont.draw(spriteBatch, "Your Turn!", tbx + tbs - 72, tby + 155);
                break;
            case GREEN:
                smallFont.draw(spriteBatch, "Your Turn!", tbx + tbs - 72, tby + tbs - 140);
                break;
            case BLUE:
                smallFont.draw(spriteBatch, "Your Turn!", tbx + 8, tby + tbs - 140);
                break;
        }
        spriteBatch.end();
    }

    /**
     * Draws a status bar at the bottom of the screen with game messages.
     */
    private void drawStatusBar() {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        // Dark bar at bottom
        shapeRenderer.setColor(new Color(0.15f, 0.1f, 0.05f, 0.85f));
        shapeRenderer.rect(0, 0, screenWidth, 35f);

        // Gold accent line
        shapeRenderer.setColor(new Color(0.85f, 0.70f, 0.25f, 0.7f));
        shapeRenderer.rect(0, 34f, screenWidth, 2f);

        shapeRenderer.end();

        // Status text
        spriteBatch.begin();
        smallFont.setColor(new Color(0.95f, 0.92f, 0.82f, 1f));
        smallFont.draw(spriteBatch, statusMessage, 15, 24);
        spriteBatch.end();
    }

    private void renderUI() {
        spriteBatch.begin();

        // Active player name at top center
        Player activePlayer = gameState.getActivePlayer();
        Color playerTextColor = BoardRenderer.getPlayerColor(activePlayer.getColor());
        font.setColor(playerTextColor);
        String playerText = getAnimalName(activePlayer.getColor()) + " (" + activePlayer.getColor().name() + ")";
        font.draw(spriteBatch, playerText, screenWidth / 2f - 60, screenHeight - 10);

        // Instructions based on state
        TurnState turn = gameState.getCurrentTurn();
        smallFont.setColor(new Color(1f, 1f, 0.9f, 0.9f));
        switch (uiState) {
            case WAITING_FOR_ROLL:
                smallFont.draw(spriteBatch, "Tap dice to roll", screenWidth / 2f - 45, 55);
                break;
            case WAITING_FOR_PIECE_SELECTION:
                smallFont.draw(spriteBatch, "Select a piece", screenWidth / 2f - 40, 55);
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
                + " (" + getActivePlayerName() + ") â€” Tap dice to roll.";
    }

    private String getActivePlayerName() {
        return gameState.getActivePlayer().getColor().name();
    }

    /**
     * Returns true if the player has pieces in the starting area AND the dice is 6.
     * Used to prevent auto-selection when the player might want to bring out a new piece
     * (even if the entry is currently blocked â€” because the blocking piece could move first).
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
        inputHandler.setScreenHeight(height);
        boardRenderer.recalculateLayout(width, height);
        if (powerHud != null) powerHud.setScreenSize(width, height);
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
    }

    @Override
    public void dispose() {
        if (powerHud != null) powerHud.dispose();
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (spriteBatch != null) spriteBatch.dispose();
        if (font != null) font.dispose();
        if (smallFont != null) smallFont.dispose();
    }
}
