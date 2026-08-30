package com.hiddenpower.ludo.android;

import android.os.Bundle;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.hiddenpower.ludo.HiddenPowersLudo;

/**
 * Android launcher for Hidden Powers Ludo.
 * Extends AndroidApplication (LibGDX standard pattern) to bootstrap
 * the game on Android devices.
 */
public class AndroidLauncher extends AndroidApplication {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useImmersiveMode = true;
        initialize(new HiddenPowersLudo(), config);
    }
}
