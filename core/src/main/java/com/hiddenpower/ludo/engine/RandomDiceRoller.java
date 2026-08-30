package com.hiddenpower.ludo.engine;

import com.badlogic.gdx.math.MathUtils;

/**
 * Production dice roller using LibGDX's MathUtils for uniform random
 * results in the range [1, 6].
 */
public class RandomDiceRoller implements IDiceRoller {

    @Override
    public int roll() {
        return MathUtils.random(1, 6);
    }
}
