package com.hiddenpower.ludo;

import com.badlogic.gdx.Game;
import com.hiddenpower.ludo.screen.GamePlayScreen;

/**
 * Main entry point for Hidden Powers Ludo.
 * Extends LibGDX Game to manage screen transitions.
 */
public class HiddenPowersLudo extends Game {

    @Override
    public void create() {
        setScreen(new GamePlayScreen(this));
    }
}
