package com.hiddenpower.ludo.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.hiddenpower.ludo.HiddenPowersLudo;

public class DesktopLauncher {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(800, 800);
        config.setTitle("Hidden Powers Ludo");
        config.setForegroundFPS(60);
        new Lwjgl3Application(new HiddenPowersLudo(), config);
    }
}
