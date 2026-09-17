package com.hiddenpower.ludo.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.hiddenpower.ludo.HiddenPowersLudo;
import com.hiddenpower.ludo.audio.AudioManager;
import com.hiddenpower.ludo.config.GameConfig;
import com.hiddenpower.ludo.config.GamePreferences;
import com.hiddenpower.ludo.engine.CaptureResult;
import com.hiddenpower.ludo.engine.GameEngine;
import com.hiddenpower.ludo.engine.IMoveValidator;
import com.hiddenpower.ludo.engine.LudoBotController;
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
import com.hiddenpower.ludo.power.PowerEngine;
import com.hiddenpower.ludo.power.PowerEngineFactory;
import com.hiddenpower.ludo.render.BoardRenderer;
import com.hiddenpower.ludo.render.DiceRenderer;
import com.hiddenpower.ludo.render.PieceRenderer;
import com.hiddenpower.ludo.render.ScreenScale;
import com.hiddenpower.ludo.render.UiSkin;

import static com.hiddenpower.ludo.render.ScreenScale.VH;
import static com.hiddenpower.ludo.render.ScreenScale.VW;

import java.util.List;

/**
 * The main gameplay screen with polished presentation.
 * Features:
 * - Animal-themed piece tokens & responsive visual board
 * - Intelligent AI Bot automation with pacing timer
 * - Pause menu with resume, restart, settings, tutorial, menu, and exit options
 * - Dynamic event toasts for captures, bonus turns, and safe zones
 * - Capture explosion VFX & rich audio feedback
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
    private OrthographicCamera camera;
    private FitViewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch spriteBatch;
    private BitmapFont font;
    private BitmapFont smallFont;
    private BitmapFont topBarFont;
    private BitmapFont menuBtnFont;
    private BitmapFont pauseTitleFont;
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
    private LudoBotController botController;
    private float botActionTimer = 0f;

    // UI state
    private UIState uiState;
    private List<Piece> movablePieces;
    private Piece lastMovedPiece;
    private float turnEndTimer;
    private static final float TURN_END_DELAY = 0.5f;

    // Turn Timer System
    private float turnTimer = 30f;
    private float maxTurnTimer = 30f;
    private boolean timerWarningPlayed = false;
    private boolean timerCriticalPlayed = false;
    private BitmapFont timerFont;
    private float timerBtnX, timerBtnY, timerBtnW, timerBtnH;

    // Pause system
    private boolean isInitialized = false;
    private boolean isPaused = false;
    private final ConfirmDialog confirmDialog = new ConfirmDialog();

    // Pause menu button bounds
    private float pauseX, pauseY, pauseW, pauseH;
    private float pauseResumeX, pauseResumeY, pauseResumeW, pauseResumeH;
    private float pauseRestartX, pauseRestartY, pauseRestartW, pauseRestartH;
    private float pauseHowToPlayX, pauseHowToPlayY, pauseHowToPlayW, pauseHowToPlayH;
    private float pauseSettingsX, pauseSettingsY, pauseSettingsW, pauseSettingsH;
    private float pauseMenuX, pauseMenuY, pauseMenuW, pauseMenuH;
    private float pauseExitX, pauseExitY, pauseExitW, pauseExitH;

    // Floating toast notification system
    private String toastText = null;
    private float toastTimer = 0f;
    private Color toastColor = new Color(1f, 0.88f, 0.25f, 1f);

    // Status message
    private String statusMessage = "";

    // Screen dimensions — virtual (480×800)
    private int screenWidth  = (int) VW;
    private int screenHeight = (int) VH;

    // Animation timer
    private float stateTime = 0f;

    // Top-right Menu/pause button
    private float menuBtnX, menuBtnY;
    private float menuBtnW, menuBtnH;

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
        if (!isInitialized) {
            camera   = ScreenScale.newCamera();
            viewport = ScreenScale.newViewport(camera);
            shapeRenderer = new ShapeRenderer();
            spriteBatch = new SpriteBatch();
            glyphLayout = new GlyphLayout();

            screenWidth  = (int) VW;
            screenHeight = (int) VH;
            generateFonts();

            // Initialize renderers with virtual dimensions
            boardRenderer = new BoardRenderer();
            boardRenderer.recalculateLayout(screenWidth, screenHeight);

            diceRenderer = new DiceRenderer();
            diceRenderer.setScreenSize(screenWidth, screenHeight);
            float[] boardRect = boardRenderer.getBoardRect();
            diceRenderer.setBoardRect(boardRect[0], boardRect[1], boardRect[2]);

            pieceRenderer = new PieceRenderer(boardRenderer);

            inputHandler = new UnifiedInputHandler(boardRenderer, diceRenderer);
            inputHandler.setPieceRenderer(pieceRenderer);
            inputHandler.setCallback(this);
            inputHandler.setScreenHeight(screenHeight);

            // Game engine
            EventBus eventBus = new EventBus();
            moveValidator = new MoveValidator();
            botController = new LudoBotController(moveValidator);
            gameEngine = new GameEngine(new RandomDiceRoller(), moveValidator, eventBus);
            powerEngine = PowerEngineFactory.createPowerEngine();
            powerEngine.registerWithEventBus(eventBus);

            if (providedState != null) {
                gameState = providedState;
            } else {
                gameState = gameEngine.initializeSession(4);
            }
            if (gameState.getBoard() != null && gameState.getBoard().getCornerConfig() != null) {
                boardRenderer.setCornerConfig(gameState.getBoard().getCornerConfig());
                boardRenderer.recalculateLayout(screenWidth, screenHeight);
                float[] bRect = boardRenderer.getBoardRect();
                diceRenderer.setBoardRect(bRect[0], bRect[1], bRect[2]);
            }
            inputHandler.setGameState(gameState);

            powerEngine.setGameState(gameState);
            setupPowerHud();
            gameEngine.beginTurn(gameState);
            resetTurnTimer();
            uiState = UIState.WAITING_FOR_ROLL;
            updateDiceForActivePlayer();
            updateStatusMessage();

            layoutPauseMenu();
            isInitialized = true;
        }

        Gdx.input.setInputProcessor(createViewportInputAdapter());
    }

    private void layoutPauseMenu() {
        pauseW = VW * 0.82f;
        pauseH = VH * 0.50f;
        pauseX = (VW - pauseW) / 2f;
        pauseY = (VH - pauseH) / 2f;

        float btnW = pauseW * 0.82f;
        float btnH = VH * 0.054f;
        float btnX = pauseX + (pauseW - btnW) / 2f;
        float btnGap = VH * 0.015f;
        float btnStep = btnH + btnGap;
        float startY = pauseY + VH * 0.038f;

        pauseExitX = btnX; pauseExitY = startY; pauseExitW = btnW; pauseExitH = btnH;
        pauseSettingsX = btnX; pauseSettingsY = startY + btnStep; pauseSettingsW = btnW; pauseSettingsH = btnH;
        pauseHowToPlayX = btnX; pauseHowToPlayY = startY + btnStep * 2; pauseHowToPlayW = btnW; pauseHowToPlayH = btnH;
        pauseRestartX = btnX; pauseRestartY = startY + btnStep * 3; pauseRestartW = btnW; pauseRestartH = btnH;
        pauseResumeX = btnX; pauseResumeY = startY + btnStep * 4; pauseResumeW = btnW; pauseResumeH = btnH;
    }

    private com.badlogic.gdx.InputProcessor createViewportInputAdapter() {
        return new com.badlogic.gdx.InputAdapter() {
            private final Vector3 tmp = new Vector3();
            private int[] virt(int x, int y) {
                tmp.set(x, y, 0);
                viewport.unproject(tmp);
                return new int[]{(int) tmp.x, (int) tmp.y};
            }

            @Override
            public boolean touchDown(int x, int y, int p, int b) {
                int[] v = virt(x, y);

                // 1. Confirm dialog intercepts all touches if visible
                if (confirmDialog.isVisible()) {
                    return confirmDialog.touchDown(v[0], v[1]);
                }

                // 2. Pause menu handles clicks if paused
                if (isPaused) {
                    float px = v[0];
                    float py = v[1];

                    // Resume
                    if (px >= pauseResumeX && px <= pauseResumeX + pauseResumeW &&
                        py >= pauseResumeY && py <= pauseResumeY + pauseResumeH) {
                        AudioManager.getInstance().playButtonClick();
                        isPaused = false;
                        return true;
                    }
                    // Restart
                    if (px >= pauseRestartX && px <= pauseRestartX + pauseRestartW &&
                        py >= pauseRestartY && py <= pauseRestartY + pauseRestartH) {
                        AudioManager.getInstance().playButtonClick();
                        confirmDialog.show("RESTART MATCH", "Restart the match?\nCurrent progress will be lost.",
                                "RESTART", "CANCEL", true, new ConfirmDialog.ConfirmListener() {
                                    @Override
                                    public void onConfirm() {
                                        isPaused = false;
                                        if (gameState != null && gameState.getPlayers() != null) {
                                            game.startPowerSelection(gameState.getPlayers());
                                        } else {
                                            game.showGameSetup();
                                        }
                                    }
                                    @Override public void onCancel() {}
                                });
                        return true;
                    }
                    // How To Play
                    if (px >= pauseHowToPlayX && px <= pauseHowToPlayX + pauseHowToPlayW &&
                        py >= pauseHowToPlayY && py <= pauseHowToPlayY + pauseHowToPlayH) {
                        AudioManager.getInstance().playButtonClick();
                        game.showHowToPlay(GamePlayScreen.this);
                        return true;
                    }
                    // Settings
                    if (px >= pauseSettingsX && px <= pauseSettingsX + pauseSettingsW &&
                        py >= pauseSettingsY && py <= pauseSettingsY + pauseSettingsH) {
                        AudioManager.getInstance().playButtonClick();
                        game.showSettings(GamePlayScreen.this);
                        return true;
                    }
                    // Exit Match -> Confirmation -> Clean & Main Menu
                    if (px >= pauseExitX && px <= pauseExitX + pauseExitW &&
                        py >= pauseExitY && py <= pauseExitY + pauseExitH) {
                        AudioManager.getInstance().playButtonClick();
                        confirmDialog.show("EXIT MATCH", "Exit current match and return to Main Menu?\nCurrent match progress will be lost.",
                                "EXIT MATCH", "CANCEL", true, new ConfirmDialog.ConfirmListener() {
                                    @Override
                                    public void onConfirm() {
                                        cleanAndExitMatch();
                                    }
                                    @Override public void onCancel() {}
                                });
                        return true;
                    }

                    // Absorb any other touch to prevent board clicks while paused
                    return true;
                }

                // 3. Top-right Menu button
                if (v[0] >= menuBtnX && v[0] <= menuBtnX + menuBtnW &&
                    v[1] >= menuBtnY && v[1] <= menuBtnY + menuBtnH) {
                    AudioManager.getInstance().playButtonClick();
                    togglePause();
                    return true;
                }

                return inputHandler.touchDown(v[0], v[1], p, b);
            }

            @Override
            public boolean touchUp(int x, int y, int p, int b) {
                if (confirmDialog.isVisible() || isPaused) return true;
                int[] v = virt(x, y);
                return inputHandler.touchUp(v[0], v[1], p, b);
            }

            @Override
            public boolean touchDragged(int x, int y, int p) {
                if (confirmDialog.isVisible() || isPaused) return true;
                int[] v = virt(x, y);
                return inputHandler.touchDragged(v[0], v[1], p);
            }

            @Override
            public boolean mouseMoved(int x, int y) {
                if (confirmDialog.isVisible() || isPaused) return false;
                int[] v = virt(x, y);
                return inputHandler.mouseMoved(v[0], v[1]);
            }

            @Override
            public boolean keyDown(int k) {
                if (k == Input.Keys.ESCAPE || k == Input.Keys.BACK) {
                    if (confirmDialog.isVisible()) {
                        confirmDialog.hide();
                        return true;
                    }
                    togglePause();
                    return true;
                }
                if (isPaused) return true;
                return inputHandler.keyDown(k);
            }

            @Override public boolean keyUp(int k)    { return isPaused || inputHandler.keyUp(k); }
            @Override public boolean keyTyped(char c){ return isPaused || inputHandler.keyTyped(c); }
            @Override public boolean scrolled(float ax, float ay){ return isPaused || inputHandler.scrolled(ax, ay); }
        };
    }

    private void togglePause() {
        isPaused = !isPaused;
        AudioManager.getInstance().playButtonClick();
    }

    private void cleanAndExitMatch() {
        isPaused = false;
        uiState = UIState.GAME_OVER;
        turnTimer = 0f;
        movablePieces = null;
        lastMovedPiece = null;
        if (inputHandler != null) {
            inputHandler.setInputEnabled(false);
            inputHandler.setSelectablePieces(null);
        }
        game.showMainMenu();
    }

    private void generateFonts() {
        if (font           != null) font.dispose();
        if (smallFont      != null) smallFont.dispose();
        if (topBarFont     != null) topBarFont.dispose();
        if (menuBtnFont    != null) menuBtnFont.dispose();
        if (pauseTitleFont != null) pauseTitleFont.dispose();
        if (timerFont      != null) timerFont.dispose();

        font           = ScreenScale.font(VW * 0.050f, Color.WHITE, true);
        smallFont      = ScreenScale.font(VW * 0.036f, Color.WHITE, false);
        topBarFont     = ScreenScale.font(VW * 0.042f, new Color(1f, 0.88f, 0.28f, 1f), true);
        menuBtnFont    = ScreenScale.font(VW * 0.034f, new Color(0.90f, 0.86f, 0.95f, 1f), true);
        pauseTitleFont = ScreenScale.font(VW * 0.056f, new Color(1f, 0.88f, 0.28f, 1f), true);
        timerFont      = ScreenScale.font(VW * 0.034f, Color.WHITE, true);
        menuBtnW       = VW * 0.146f;
        menuBtnH       = VH * 0.040f;
    }

    public void triggerToast(String text) {
        triggerToast(text, new Color(1f, 0.88f, 0.25f, 1f));
    }

    public void triggerToast(String text, Color color) {
        this.toastText = text;
        this.toastTimer = 2.2f;
        this.toastColor = color;
    }

    @Override
    public void render(float delta) {
        stateTime += delta;
        update(delta);

        Gdx.gl.glClearColor(0.05f, 0.04f, 0.12f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // Apply virtual viewport + set projection matrices
        viewport.apply();
        shapeRenderer.setProjectionMatrix(camera.combined);
        spriteBatch.setProjectionMatrix(camera.combined);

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

        // Render toast notification banner if active
        if (toastTimer > 0) {
            renderToast();
        }

        // Render Pause Menu overlay if active
        if (isPaused) {
            renderPauseMenu();
        }

        // Render ConfirmDialog if active
        if (confirmDialog.isVisible()) {
            confirmDialog.render(shapeRenderer, spriteBatch, topBarFont, smallFont, menuBtnFont);
        }
    }

    private void update(float delta) {
        if (confirmDialog.isVisible()) {
            confirmDialog.update(delta);
            return;
        }

        if (isPaused) {
            return;
        }

        if (toastTimer > 0) {
            toastTimer -= delta;
        }

        if (powerHud != null) powerHud.update(delta);

        // Turn Timer countdown (only active during player decision states)
        if (uiState == UIState.WAITING_FOR_ROLL || uiState == UIState.WAITING_FOR_PIECE_SELECTION) {
            turnTimer -= delta;

            // 10s Warning state: subtle notification chime
            if (turnTimer <= 10.0f && !timerWarningPlayed) {
                timerWarningPlayed = true;
                AudioManager.getInstance().playTimerWarning();
            }

            // 5s Critical state: subtle urgent ping
            if (turnTimer <= 5.0f && !timerCriticalPlayed) {
                timerCriticalPlayed = true;
                AudioManager.getInstance().playTimerCritical();
            }

            // Zero timeout: auto-execute valid move so game never freezes
            if (turnTimer <= 0f) {
                turnTimer = 0f;
                onTurnTimeout();
            }
        }

        // Automated AI bot turn execution
        Player activePlayer = gameState != null ? gameState.getActivePlayer() : null;
        if (activePlayer != null && activePlayer.isAi()) {
            botActionTimer += delta;
            float actionDelay = GamePreferences.getInstance().isFastAi() ? 0.25f : 0.65f;
            if (uiState == UIState.WAITING_FOR_ROLL && botActionTimer >= actionDelay) {
                botActionTimer = 0f;
                onDiceClicked();
            } else if (uiState == UIState.WAITING_FOR_PIECE_SELECTION && botActionTimer >= actionDelay) {
                botActionTimer = 0f;
                if (movablePieces != null && !movablePieces.isEmpty()) {
                    Piece chosen = botController.choosePiece(gameState, activePlayer, movablePieces,
                            gameState.getCurrentTurn().getDiceResult());
                    if (chosen != null) {
                        onPieceClicked(chosen);
                    }
                }
            }
        } else {
            botActionTimer = 0f;
        }

        switch (uiState) {
            case ROLLING:
                boolean rollComplete = diceRenderer.update(delta);
                pieceRenderer.update(delta);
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
                pieceRenderer.update(delta);
                break;
        }
    }

    private void resetTurnTimer() {
        maxTurnTimer = GamePreferences.getInstance().getTurnTimerDuration();
        turnTimer = maxTurnTimer;
        timerWarningPlayed = false;
        timerCriticalPlayed = false;
    }

    private void onTurnTimeout() {
        if (isPaused || confirmDialog.isVisible() || uiState == UIState.GAME_OVER) return;

        Player activePlayer = gameState != null ? gameState.getActivePlayer() : null;
        if (activePlayer == null) return;

        triggerToast(colorName(activePlayer.getColor()) + " turn timed out! Auto-played move.",
                new Color(1f, 0.40f, 0.35f, 1f));

        if (uiState == UIState.WAITING_FOR_ROLL) {
            onDiceClicked();
        } else if (uiState == UIState.WAITING_FOR_PIECE_SELECTION) {
            if (movablePieces != null && !movablePieces.isEmpty()) {
                Piece chosen = botController.choosePiece(gameState, activePlayer, movablePieces,
                        gameState.getCurrentTurn().getDiceResult());
                if (chosen != null) {
                    onPieceClicked(chosen);
                } else {
                    onPieceClicked(movablePieces.get(0));
                }
            } else {
                handleNoValidMoves();
            }
        }
    }

    // ========== Input Callbacks ==========

    @Override
    public void onDiceClicked() {
        if (isPaused || (confirmDialog != null && confirmDialog.isVisible())) return;
        if (powerHud != null && powerHud.isBusy()) return;
        if (uiState != UIState.WAITING_FOR_ROLL) return;

        gameEngine.rollDice(gameState);
        TurnState turn = gameState.getCurrentTurn();
        int result = turn.getDiceResult();
        AudioManager.getInstance().playDiceRoll();

        if (gameEngine.isThirdConsecutiveSix(turn)) {
            gameEngine.handleThirdConsecutiveSix(gameState);
            diceRenderer.startRoll(result);
            AudioManager.getInstance().playInvalidMove();
            triggerToast("Three consecutive 6s! Turn lost.", new Color(1f, 0.35f, 0.35f, 1f));
            statusMessage = getActivePlayerName() + " rolled three 6s! Turn lost.";
            uiState = UIState.ROLLING;
            return;
        }

        diceRenderer.startRoll(result);
        uiState = UIState.ROLLING;
    }

    @Override
    public void onPieceClicked(Piece piece) {
        if (isPaused || (confirmDialog != null && confirmDialog.isVisible())) return;
        if (powerHud != null && powerHud.isBusy()) return;
        if (uiState != UIState.WAITING_FOR_PIECE_SELECTION) return;
        if (movablePieces == null || !movablePieces.contains(piece)) return;
        AudioManager.getInstance().playPieceMove();

        LocationType fromLocationType = piece.getLocation().getType();
        Vector2 fromPos = pieceRenderer.getPieceScreenPosition(piece, gameState);

        lastMovedPiece = piece;
        gameEngine.movePiece(gameState, piece);

        Vector2 toPos = pieceRenderer.getPieceScreenPosition(piece, gameState);

        if (fromPos != null && toPos != null) {
            int cellCount = (fromLocationType == LocationType.STARTING_AREA) ? 1 : gameState.getCurrentTurn().getDiceResult();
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
            inputHandler.setSelectablePieces(movablePieces);
            uiState = UIState.WAITING_FOR_PIECE_SELECTION;
            statusMessage = getActivePlayerName() + " rolled " + diceValue + ". Select a piece to move.";
            if (turnTimer <= 0f) {
                // If timed out on roll, provide 5-second window to select piece before auto-moving
                turnTimer = 5.0f;
                timerWarningPlayed = true;
                timerCriticalPlayed = false;
            }
        }
    }

    private void onMoveAnimationComplete() {
        TurnState turn = gameState.getCurrentTurn();

        CaptureResult captureResult = CaptureResult.noCapture();

        if (lastMovedPiece != null) {
            captureResult = gameEngine.checkCapture(gameState, lastMovedPiece);
            if (captureResult.isCaptureOccurred()) {
                gameEngine.executeCapture(gameState, captureResult);
                AudioManager.getInstance().playCapture();
                Vector2 capPos = pieceRenderer.getPieceScreenPosition(lastMovedPiece, gameState);
                if (capPos != null) {
                    pieceRenderer.triggerCaptureVfx(capPos, lastMovedPiece.getOwner());
                }
                String capColStr = !captureResult.getCapturedPieces().isEmpty()
                        ? colorName(captureResult.getCapturedPieces().get(0).getOwner())
                        : "Opponent";
                triggerToast(getActivePlayerName() + " captured " + capColStr + "!");
                statusMessage = getActivePlayerName() + " captured!";
            } else {
                if (lastMovedPiece.getLocation().getType() == LocationType.SHARED_PATH) {
                    int cellIdx = lastMovedPiece.getLocation().getCellIndex();
                    if (GameConfig.SAFE_CELL_INDICES.contains(cellIdx)) {
                        AudioManager.getInstance().playSafeZone();
                        triggerToast(getActivePlayerName() + " safe in Star Zone!");
                    }
                } else if (lastMovedPiece.getLocation().getType() == LocationType.FINAL_HOME) {
                    AudioManager.getInstance().playSafeZone();
                    triggerToast(getActivePlayerName() + " piece reached HOME!", new Color(0.35f, 0.95f, 0.45f, 1f));
                }
            }
        }

        gameEngine.checkAndUpdateRankings(gameState);

        if (gameEngine.isGameOver(gameState)) {
            uiState = UIState.GAME_OVER;
            turnTimer = 0f;
            if (inputHandler != null) {
                inputHandler.setInputEnabled(false);
                inputHandler.setSelectablePieces(null);
            }
            statusMessage = "Game Over! " + getWinnerName() + " wins!";
            game.showVictory(gameState.getRankings(), gameState);
            return;
        }

        if (gameEngine.shouldGrantBonusTurn(turn, captureResult, lastMovedPiece)) {
            gameEngine.beginBonusTurn(gameState);
            resetTurnTimer();
            diceRenderer.reset();
            movablePieces = null;
            lastMovedPiece = null;
            inputHandler.setSelectablePieces(null);
            uiState = UIState.WAITING_FOR_ROLL;
            AudioManager.getInstance().playTurnChange();
            triggerToast(getActivePlayerName() + " gets a Bonus Turn! Roll again.");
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
            resetTurnTimer();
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
        resetTurnTimer();
        diceRenderer.reset();
        movablePieces = null;
        lastMovedPiece = null;
        botActionTimer = 0f;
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

    private void drawPlayerPanels() {
        float panelW = VW * 0.220f;
        float panelH = VH * 0.073f;
        float margin = VW * 0.020f;
        float r      = VW * 0.021f;

        PlayerColor activeColor = gameState.getActivePlayer().getColor();
        float pulse = 0.40f + 0.28f * com.badlogic.gdx.math.MathUtils.sin(stateTime * 3.5f);

        for (Player player : gameState.getPlayers()) {
            PlayerColor color = player.getColor();
            boolean isActive     = (color == activeColor);
            boolean isEliminated = player.isEliminated();

            float px, py;
            float bottomPanelY = VH * 0.103f;
            float topPanelY    = screenHeight - panelH - VH * 0.065f;
            int corner = gameState.getBoard() != null && gameState.getBoard().getCornerConfig() != null
                    ? gameState.getBoard().getCornerConfig().getCornerForColor(color)
                    : color.ordinal();
            switch (corner) {
                case 0: px = margin;                         py = bottomPanelY; break; // Bottom-Left
                case 1: px = margin;                         py = topPanelY;    break; // Top-Left
                case 2: px = screenWidth - panelW - margin; py = topPanelY;    break; // Top-Right
                case 3: px = screenWidth - panelW - margin; py = bottomPanelY; break; // Bottom-Right
                default: continue;
            }

            Color pc = BoardRenderer.getPlayerColor(color);

            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

            if (isActive) {
                shapeRenderer.setColor(new Color(pc.r, pc.g, pc.b, pulse));
                UiSkin.drawRR(shapeRenderer,
                        px - VW*0.013f, py - VH*0.008f, panelW + VW*0.025f, panelH + VH*0.015f, r + VW*0.008f);
            }

            float alpha = isEliminated ? 0.35f : 0.92f;
            shapeRenderer.setColor(new Color(0.08f, 0.06f, 0.18f, alpha));
            UiSkin.drawRR(shapeRenderer, px, py, panelW, panelH, r);

            shapeRenderer.setColor(new Color(pc.r, pc.g, pc.b, isEliminated ? 0.3f : 0.9f));
            UiSkin.drawRR(shapeRenderer, px, py + panelH - VH*0.008f, panelW, VH*0.008f, r);

            float dotR = VW * 0.027f;
            float dotX = px + VW*0.038f;
            float dotY = py + panelH / 2f - VH*0.005f;
            shapeRenderer.setColor(new Color(0f, 0f, 0f, 0.4f));
            shapeRenderer.circle(dotX, dotY, dotR + VW*0.004f);
            shapeRenderer.setColor(isEliminated ? new Color(pc.r, pc.g, pc.b, 0.3f) : pc);
            shapeRenderer.circle(dotX, dotY, dotR);

            if (isActive && !isEliminated) {
                float timerFrac = MathUtils.clamp(turnTimer / Math.max(1f, maxTurnTimer), 0f, 1f);
                Color timerBarCol = turnTimer > 10f
                        ? new Color(0.25f, 0.90f, 0.45f, 0.95f)
                        : turnTimer > 5f
                        ? new Color(1.0f, 0.70f, 0.15f, 0.95f)
                        : new Color(1.0f, 0.28f, 0.28f, 1.0f);
                shapeRenderer.setColor(timerBarCol);
                shapeRenderer.rect(px + VW*0.010f, py + VH*0.003f, (panelW - VW*0.020f) * timerFrac, VH*0.005f);
            }

            com.hiddenpower.ludo.power.PowerInstance[] powers = player.getPowers();
            for (int pi = 0; pi < 2; pi++) {
                float pdX = px + panelW - VW*0.046f + pi * VW*0.029f;
                float pdY = py + VH * 0.018f;
                boolean hasPower  = powers != null && pi < powers.length && powers[pi] != null;
                boolean consumed  = hasPower && powers[pi].isRevealed();
                shapeRenderer.setColor(hasPower && !consumed
                    ? new Color(0.30f, 0.90f, 0.40f, 0.90f)
                    : new Color(0.40f, 0.36f, 0.45f, 0.60f));
                shapeRenderer.circle(pdX, pdY, VW * 0.010f);
            }

            shapeRenderer.end();

            spriteBatch.begin();
            String name;
            String disp = player.getDisplayName();
            if (disp != null && !disp.trim().isEmpty() && !disp.equalsIgnoreCase(color.name())) {
                name = disp;
            } else {
                name = player.isAi() ? colorName(color) + " (AI)" : colorName(color);
            }
            smallFont.setColor(isEliminated
                ? new Color(0.45f, 0.42f, 0.55f, 0.7f)
                : new Color(isActive ? 1f : 0.82f, isActive ? 0.95f : 0.88f,
                            isActive ? 0.60f : 0.96f, 1f));
            smallFont.draw(spriteBatch, isEliminated ? name + " OUT" : name,
                    px + VW*0.070f, py + panelH - VH*0.015f);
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

    private void drawStatusBar() {
        float barH    = VH * 0.060f;
        float stripH  = VH * 0.045f;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(new Color(0.07f, 0.05f, 0.15f, 0.92f));
        shapeRenderer.rect(0, screenHeight - barH, screenWidth, barH);
        Color ac = BoardRenderer.getPlayerColor(gameState.getActivePlayer().getColor());
        shapeRenderer.setColor(new Color(ac.r, ac.g, ac.b, 0.85f));
        shapeRenderer.rect(0, screenHeight - barH - VH*0.004f, screenWidth, VH*0.004f);

        shapeRenderer.setColor(new Color(0.07f, 0.05f, 0.15f, 0.88f));
        shapeRenderer.rect(0, 0, screenWidth, stripH);
        shapeRenderer.setColor(new Color(1f, 0.82f, 0.20f, 0.5f));
        shapeRenderer.rect(0, stripH - VH*0.003f, screenWidth, VH*0.003f);

        menuBtnX = screenWidth - menuBtnW - VW*0.017f;
        menuBtnY = screenHeight - menuBtnH - VH*0.010f;
        shapeRenderer.setColor(new Color(0.18f, 0.15f, 0.30f, 0.90f));
        UiSkin.drawRR(shapeRenderer, menuBtnX, menuBtnY, menuBtnW, menuBtnH, VW*0.013f);
        shapeRenderer.setColor(new Color(0.60f, 0.55f, 0.80f, 0.80f));
        shapeRenderer.rect(menuBtnX + VW*0.004f, menuBtnY + VH*0.003f, menuBtnW - VW*0.008f, VH*0.003f);

        // Turn Timer Badge
        timerBtnW = VW * 0.21f;
        timerBtnH = VH * 0.040f;
        timerBtnX = menuBtnX - timerBtnW - VW * 0.018f;
        timerBtnY = menuBtnY;

        int secLeft = (int) Math.max(0, Math.ceil(turnTimer));
        float timerFrac = MathUtils.clamp(turnTimer / Math.max(1f, maxTurnTimer), 0f, 1f);
        Color timerColor;
        if (turnTimer > 10f) {
            timerColor = new Color(0.25f, 0.90f, 0.45f, 1f);
        } else if (turnTimer > 5f) {
            float p = 0.85f + 0.15f * MathUtils.sin(stateTime * 6f);
            timerColor = new Color(1.0f * p, 0.70f * p, 0.18f, 1f);
        } else {
            float p = 0.80f + 0.20f * MathUtils.sin(stateTime * 12f);
            timerColor = new Color(1.0f * p, 0.25f * p, 0.25f, 1f);
        }

        // Timer badge backplate
        shapeRenderer.setColor(new Color(0.12f, 0.09f, 0.22f, 0.95f));
        UiSkin.drawRR(shapeRenderer, timerBtnX, timerBtnY, timerBtnW, timerBtnH, VW*0.013f);

        // Timer progress fill
        shapeRenderer.setColor(timerColor);
        shapeRenderer.rect(timerBtnX + VW*0.004f, timerBtnY + VH*0.003f, (timerBtnW - VW*0.008f) * timerFrac, VH*0.0035f);
        shapeRenderer.end();

        spriteBatch.begin();
        Player ap = gameState.getActivePlayer();
        String activeLabel = getAnimalName(ap.getColor()) + " (" + colorName(ap.getColor()) + ")" + (ap.isAi() ? " [AI]" : "") + "'s Turn";
        topBarFont.setColor(ac);
        topBarFont.draw(spriteBatch, activeLabel, VW*0.025f, screenHeight - VH*0.020f);

        smallFont.setColor(new Color(0.88f, 0.86f, 0.96f, 0.9f));
        smallFont.draw(spriteBatch, statusMessage, VW*0.025f, stripH * 0.75f);

        // Timer text
        timerFont.setColor(timerColor);
        String timerStr = "TIME " + secLeft + "s";
        glyphLayout.setText(timerFont, timerStr);
        timerFont.draw(spriteBatch, timerStr,
                timerBtnX + (timerBtnW - glyphLayout.width) / 2f,
                timerBtnY + timerBtnH / 2f + glyphLayout.height / 2f);

        menuBtnFont.setColor(new Color(0.80f, 0.78f, 0.92f, 1f));
        glyphLayout.setText(menuBtnFont, "PAUSE");
        menuBtnFont.draw(spriteBatch, "PAUSE",
                menuBtnX + (menuBtnW - glyphLayout.width) / 2f,
                menuBtnY + menuBtnH / 2f + glyphLayout.height / 2f);
        spriteBatch.end();
    }

    private void renderUI() {
        spriteBatch.begin();

        TurnState turn = gameState.getCurrentTurn();
        Player activePlayer = gameState.getActivePlayer();
        smallFont.setColor(new Color(1f, 1f, 0.9f, 0.9f));
        switch (uiState) {
            case WAITING_FOR_ROLL:
                String rollPrompt = activePlayer.isAi() ? "AI is thinking..." : "Tap dice to roll";
                glyphLayout.setText(smallFont, rollPrompt);
                smallFont.draw(spriteBatch, rollPrompt,
                        VW / 2f - glyphLayout.width / 2f, VH * 0.125f);
                break;
            case WAITING_FOR_PIECE_SELECTION:
                String piecePrompt = activePlayer.isAi() ? "AI choosing piece..." : "Select a piece";
                glyphLayout.setText(smallFont, piecePrompt);
                smallFont.draw(spriteBatch, piecePrompt,
                        VW / 2f - glyphLayout.width / 2f, VH * 0.125f);
                break;
            case GAME_OVER:
                font.setColor(new Color(1f, 0.85f, 0.2f, 1f));
                glyphLayout.setText(font, "GAME OVER");
                font.draw(spriteBatch, "GAME OVER",
                        VW / 2f - glyphLayout.width / 2f, VH * 0.525f);
                font.setColor(Color.WHITE);
                glyphLayout.setText(font, getWinnerName() + " wins!");
                font.draw(spriteBatch, getWinnerName() + " wins!",
                        VW / 2f - glyphLayout.width / 2f, VH * 0.475f);
                break;
            default:
                break;
        }

        if (turn != null && turn.getDiceResult() > 0 && !diceRenderer.isRolling()) {
            smallFont.setColor(Color.WHITE);
            float[] bounds = diceRenderer.getBounds();
            smallFont.draw(spriteBatch, "" + turn.getDiceResult(),
                    bounds[0] + bounds[2] / 2f - VW*0.008f,
                    bounds[1] + bounds[3] + VH*0.023f);
        }

        if (showCellNumbers) {
            smallFont.setColor(new Color(0.2f, 0.2f, 0.2f, 0.85f));
            smallFont.getData().setScale(0.6f);
            int cs = boardRenderer.getCellSize();
            for (int i = 0; i < 52; i++) {
                Vector2 cellPos = boardRenderer.getSharedPathPosition(i);
                smallFont.draw(spriteBatch, String.valueOf(i),
                        cellPos.x + cs * 0.15f, cellPos.y + cs * 0.75f);
            }
            smallFont.getData().setScale(1f);
        }

        spriteBatch.end();
    }

    private void renderToast() {
        if (toastText == null || toastTimer <= 0) return;
        float alpha = Math.min(1f, toastTimer * 2.5f);
        float tw = VW * 0.84f;
        float th = VH * 0.052f;
        float tx = (VW - tw) / 2f;
        float ty = VH * 0.74f;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(new Color(0.06f, 0.04f, 0.16f, 0.92f * alpha));
        UiSkin.drawRR(shapeRenderer, tx, ty, tw, th, VW * 0.025f);

        Color tc = toastColor != null ? toastColor : Color.WHITE;
        shapeRenderer.setColor(new Color(tc.r, tc.g, tc.b, 0.80f * alpha));
        UiSkin.drawRR(shapeRenderer,
                tx - VW * 0.004f, ty - VH * 0.003f, tw + VW * 0.008f, th + VH * 0.006f, VW * 0.028f);
        shapeRenderer.setColor(new Color(0.08f, 0.06f, 0.18f, 0.95f * alpha));
        UiSkin.drawRR(shapeRenderer, tx, ty, tw, th, VW * 0.025f);
        shapeRenderer.end();

        spriteBatch.begin();
        smallFont.setColor(new Color(tc.r, tc.g, tc.b, alpha));
        glyphLayout.setText(smallFont, toastText);
        smallFont.draw(spriteBatch, toastText,
                tx + (tw - glyphLayout.width) / 2f,
                ty + th / 2f + glyphLayout.height / 2f);
        spriteBatch.end();
    }

    private void renderPauseMenu() {
        // Scrim
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(new Color(0.02f, 0.02f, 0.06f, 0.80f));
        shapeRenderer.rect(0, 0, screenWidth, screenHeight);

        // Card glow & background
        float pulse = 0.45f + 0.25f * com.badlogic.gdx.math.MathUtils.sin(stateTime * 3f);
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.20f, pulse * 0.45f));
        UiSkin.drawRR(shapeRenderer,
                pauseX - VW * 0.015f, pauseY - VH * 0.010f, pauseW + VW * 0.030f, pauseH + VH * 0.020f, VW * 0.035f);

        shapeRenderer.setColor(new Color(0.09f, 0.07f, 0.20f, 0.98f));
        UiSkin.drawRR(shapeRenderer, pauseX, pauseY, pauseW, pauseH, VW * 0.030f);

        // Accent line
        shapeRenderer.setColor(new Color(1f, 0.84f, 0.20f, 0.80f));
        shapeRenderer.rect(pauseX + VW * 0.04f, pauseY + pauseH - VH * 0.003f, pauseW - VW * 0.08f, VH * 0.003f);
        shapeRenderer.end();

        // Buttons (5 clean focused choices)
        UiSkin.drawButtonSR(shapeRenderer, "green",  pauseResumeX,    pauseResumeY,    pauseResumeW,    pauseResumeH);
        UiSkin.drawButtonSR(shapeRenderer, "yellow", pauseRestartX,   pauseRestartY,   pauseRestartW,   pauseRestartH);
        UiSkin.drawButtonSR(shapeRenderer, "grey",   pauseHowToPlayX, pauseHowToPlayY, pauseHowToPlayW, pauseHowToPlayH);
        UiSkin.drawButtonSR(shapeRenderer, "grey",   pauseSettingsX,  pauseSettingsY,  pauseSettingsW,  pauseSettingsH);
        UiSkin.drawButtonSR(shapeRenderer, "red",    pauseExitX,      pauseExitY,      pauseExitW,      pauseExitH);

        // Button texts & Title
        spriteBatch.begin();
        pauseTitleFont.setColor(new Color(1f, 0.88f, 0.28f, 1f));
        glyphLayout.setText(pauseTitleFont, "GAME PAUSED");
        pauseTitleFont.draw(spriteBatch, "GAME PAUSED",
                pauseX + (pauseW - glyphLayout.width) / 2f, pauseY + pauseH - VH * 0.030f);

        Player cur = gameState != null ? gameState.getActivePlayer() : null;
        String curStr = cur != null ? (colorName(cur.getColor()) + "'s Turn" + (cur.isAi() ? " [AI]" : "")) : "";
        smallFont.setColor(new Color(0.85f, 0.82f, 0.94f, 0.90f));
        glyphLayout.setText(smallFont, curStr);
        smallFont.draw(spriteBatch, curStr,
                pauseX + (pauseW - glyphLayout.width) / 2f, pauseY + pauseH - VH * 0.075f);

        drawCenteredButtonText("RESUME", pauseResumeX, pauseResumeY, pauseResumeW, pauseResumeH, new Color(0.06f, 0.18f, 0.04f, 1f));
        drawCenteredButtonText("RESTART MATCH", pauseRestartX, pauseRestartY, pauseRestartW, pauseRestartH, new Color(0.12f, 0.08f, 0.02f, 1f));
        drawCenteredButtonText("HOW TO PLAY", pauseHowToPlayX, pauseHowToPlayY, pauseHowToPlayW, pauseHowToPlayH, new Color(0.92f, 0.90f, 0.96f, 1f));
        drawCenteredButtonText("SETTINGS", pauseSettingsX, pauseSettingsY, pauseSettingsW, pauseSettingsH, new Color(0.92f, 0.90f, 0.96f, 1f));
        drawCenteredButtonText("EXIT MATCH", pauseExitX, pauseExitY, pauseExitW, pauseExitH, Color.WHITE);

        spriteBatch.end();
    }

    private void drawCenteredButtonText(String text, float bx, float by, float bw, float bh, Color col) {
        menuBtnFont.setColor(col);
        glyphLayout.setText(menuBtnFont, text);
        menuBtnFont.draw(spriteBatch, text,
                bx + (bw - glyphLayout.width) / 2f,
                by + bh / 2f + glyphLayout.height / 2f);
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
        Player ap = gameState.getActivePlayer();
        statusMessage = getAnimalName(ap.getColor())
                + " (" + getActivePlayerName() + (ap.isAi() ? " AI" : "") + ") - Tap dice to roll.";
    }

    private String getActivePlayerName() {
        return gameState.getActivePlayer().getColor().name();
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

    private void onPowerResolved(boolean insteadOfMove) {
        inputHandler.setGameState(gameState);
        if (insteadOfMove) {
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
        viewport.update(width, height, true);
        if (powerHud != null) powerHud.setScreenSize(screenWidth, screenHeight);
    }

    @Override public void pause() { }
    @Override public void resume() { }
    @Override public void hide() {
        // Preserved so screen can be resumed seamlessly
    }

    @Override
    public void dispose() {
        if (powerHud       != null) powerHud.dispose();
        if (shapeRenderer  != null) shapeRenderer.dispose();
        if (spriteBatch    != null) spriteBatch.dispose();
        if (font           != null) font.dispose();
        if (smallFont      != null) smallFont.dispose();
        if (topBarFont     != null) topBarFont.dispose();
        if (menuBtnFont    != null) menuBtnFont.dispose();
        if (pauseTitleFont != null) pauseTitleFont.dispose();
        if (timerFont      != null) timerFont.dispose();
    }
}
