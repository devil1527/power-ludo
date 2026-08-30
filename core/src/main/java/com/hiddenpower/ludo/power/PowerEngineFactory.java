package com.hiddenpower.ludo.power;

import com.hiddenpower.ludo.power.handlers.MoveToHandler;
import com.hiddenpower.ludo.power.handlers.ProtectHandler;
import com.hiddenpower.ludo.power.handlers.PullHandler;
import com.hiddenpower.ludo.power.handlers.PushBackHandler;
import com.hiddenpower.ludo.power.handlers.RerollHandler;
import com.hiddenpower.ludo.power.handlers.SendHomeHandler;

import java.util.Random;

/**
 * Assembles a fully-wired PowerEngine with all standard effect handlers,
 * eligibility evaluator, effect resolver, and duration tracker.
 * <p>No power is referenced by name; only generic action-type handlers are registered.</p>
 */
public final class PowerEngineFactory {

    private PowerEngineFactory() { }

    /** Builds the registry of all standard effect action handlers. */
    public static EffectHandlerRegistry createEffectHandlerRegistry() {
        EffectHandlerRegistry reg = new EffectHandlerRegistry();
        reg.register("MOVE_TO", new MoveToHandler());
        reg.register("PROTECT", new ProtectHandler());
        reg.register("PULL", new PullHandler());
        reg.register("PUSH_BACK", new PushBackHandler());
        reg.register("SEND_HOME", new SendHomeHandler());
        reg.register("REROLL", new RerollHandler(new Random()));
        return reg;
    }

    /** Builds a fully-wired PowerEngine ready for gameplay. */
    public static PowerEngine createPowerEngine() {
        EligibilityEvaluator evaluator = new EligibilityEvaluator();
        EffectResolver resolver = new EffectResolver(createEffectHandlerRegistry());
        DurationTracker tracker = new DurationTracker();
        return new PowerEngine(evaluator, resolver, tracker);
    }
}
