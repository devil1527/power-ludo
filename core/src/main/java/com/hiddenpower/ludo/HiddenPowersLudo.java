package com.hiddenpower.ludo;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.hiddenpower.ludo.audio.AudioManager;
import com.hiddenpower.ludo.engine.GameEngine;
import com.hiddenpower.ludo.engine.MoveValidator;
import com.hiddenpower.ludo.engine.RandomDiceRoller;
import com.hiddenpower.ludo.event.EventBus;
import com.hiddenpower.ludo.model.GameState;
import com.hiddenpower.ludo.model.Player;
import com.hiddenpower.ludo.power.LoadResult;
import com.hiddenpower.ludo.power.PowerDefinition;
import com.hiddenpower.ludo.power.PowerLoader;
import com.hiddenpower.ludo.screen.GamePlayScreen;
import com.hiddenpower.ludo.screen.GameSetupScreen;
import com.hiddenpower.ludo.screen.MainMenuScreen;
import com.hiddenpower.ludo.screen.ModeSelectScreen;
import com.hiddenpower.ludo.screen.PlayerIntroScreen;
import com.hiddenpower.ludo.screen.PowerSelectionScreen;
import com.hiddenpower.ludo.screen.VictoryScreen;

import java.util.List;

public class HiddenPowersLudo extends Game {

    private List<PowerDefinition> loadedPowers;

    @Override
    public void create() {
        AudioManager.getInstance().load();
        loadPowers();
        showMainMenu();
    }

    private void loadPowers() {
        PowerLoader loader = new PowerLoader();
        FileHandle handle = Gdx.files.internal("powers.json");
        LoadResult result = loader.loadFromFile(handle);
        if (result.isFileError() || !result.hasValidDefinitions()) {
            Gdx.app.error("HiddenPowersLudo", "Failed to load powers.json");
            loadedPowers = java.util.Collections.emptyList();
        } else {
            loadedPowers = result.getValidDefinitions();
        }
    }

    public List<PowerDefinition> getLoadedPowers() {
        return loadedPowers != null ? loadedPowers : java.util.Collections.emptyList();
    }

    public void showMainMenu() {
        setScreen(new MainMenuScreen(this));
    }

    /** Shows the mode-selection screen (Offline active, Online coming soon). */
    public void showModeSelect() {
        setScreen(new ModeSelectScreen(this));
    }

    /** Shows the player-count setup screen (default pass & play). */
    public void showGameSetup() {
        showGameSetup(false);
    }

    /** Shows game setup with solo or pass & play mode. */
    public void showGameSetup(boolean soloMode) {
        setScreen(new GameSetupScreen(this, soloMode));
    }

    public void showSettings(com.badlogic.gdx.Screen returnScreen) {
        setScreen(new com.hiddenpower.ludo.screen.SettingsScreen(this, returnScreen));
    }

    public void showHowToPlay(com.badlogic.gdx.Screen returnScreen) {
        setScreen(new com.hiddenpower.ludo.screen.HowToPlayScreen(this, returnScreen, loadedPowers));
    }

    public void showAbout() {
        setScreen(new com.hiddenpower.ludo.screen.AboutScreen(this));
    }

    public void startPowerSelection(int playerCount) {
        EventBus eventBus = new EventBus();
        GameEngine engine = new GameEngine(new RandomDiceRoller(), new MoveValidator(), eventBus);
        final GameState gameState = engine.initializeSession(playerCount);
        startPowerSelection(gameState.getPlayers(), gameState);
    }

    public void startPowerSelection(final List<Player> configuredPlayers) {
        startPowerSelection(configuredPlayers, com.hiddenpower.ludo.config.BoardCornerConfig.createForPlayers(configuredPlayers));
    }

    public void startPowerSelection(final List<Player> configuredPlayers, final com.hiddenpower.ludo.config.BoardCornerConfig cornerConfig) {
        com.hiddenpower.ludo.config.BoardCornerConfig cfg = (cornerConfig != null)
                ? cornerConfig
                : com.hiddenpower.ludo.config.BoardCornerConfig.createForPlayers(configuredPlayers);
        com.hiddenpower.ludo.model.Board board = new com.hiddenpower.ludo.model.Board(cfg);
        final GameState gameState = new GameState(board, configuredPlayers);
        startPowerSelection(configuredPlayers, gameState);
    }

    private void startPowerSelection(final List<Player> players, final GameState gameState) {
        if (loadedPowers == null || loadedPowers.isEmpty()) {
            startGame(gameState);
            return;
        }
        PowerSelectionScreen selection = new PowerSelectionScreen(loadedPowers, players);
        selection.setSelectionCompleteListener(new PowerSelectionScreen.SelectionCompleteListener() {
            @Override
            public void onAllPlayersSelected(List<Player> selectedPlayers) {
                startGame(gameState);
            }
        });
        setScreen(selection);
    }

    public void startGame(final GameState gameState) {
        // Show dramatic player intro before gameplay
        PlayerIntroScreen intro = new PlayerIntroScreen(gameState.getPlayers());
        intro.setIntroCompleteListener(new PlayerIntroScreen.IntroCompleteListener() {
            @Override
            public void onIntroComplete() {
                showGameAfterIntro(gameState);
            }
        });
        setScreen(intro);
    }

    /** Starts the actual gameplay screen (called after intro finishes). */
    public void showGameAfterIntro(GameState gameState) {
        setScreen(new GamePlayScreen(this, gameState));
    }

    public void showVictory(List<Player> rankings) {
        setScreen(new VictoryScreen(this, rankings, null));
    }

    public void showVictory(List<Player> rankings, GameState state) {
        setScreen(new VictoryScreen(this, rankings, state));
    }

    public void exitGame() {
        Gdx.app.exit();
    }
}
