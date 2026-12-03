package de.cadentem.quality_food.gametest;

import net.minecraft.gametest.framework.GameTestHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Steps of a test which run (at least) one tick apart <br>
 * Needed since some things are only updated at the end of the tick instead of immediately (e.g. FastBench updates the crafting result, the light engine updates the light level) <br>
 * The test succeeds after the last step - the cleanup runs in any case (also if a step fails)
 */
public class TestSteps {
    private final List<Step> steps = new ArrayList<>();

    private record Step(int delay, Runnable action) { }

    /** The step runs one tick after the previous one (the first step runs immediately) */
    public TestSteps then(final Runnable step) {
        return thenAfter(1, step);
    }

    /** The step runs the given amount of ticks after the previous one */
    public TestSteps thenAfter(int ticks, final Runnable step) {
        steps.add(new Step(steps.isEmpty() ? 0 : ticks, step));
        return this;
    }

    public void run(final GameTestHelper helper, final Runnable cleanup) {
        if (steps.isEmpty()) {
            cleanup.run();
            helper.succeed();
            return;
        }

        // All steps are scheduled upfront - scheduling while the scheduled steps are being run is not supported
        int tick = 0;

        for (int index = 0; index < steps.size(); index++) {
            Step step = steps.get(index);
            Runnable action = wrap(step.action(), index == steps.size() - 1, helper, cleanup);
            tick += step.delay();

            if (tick == 0) {
                action.run();
            } else {
                helper.runAfterDelay(tick, action);
            }
        }
    }

    private static Runnable wrap(final Runnable step, boolean isLast, final GameTestHelper helper, final Runnable cleanup) {
        return () -> {
            try {
                step.run();
            } catch (RuntimeException | Error exception) {
                cleanup.run();
                throw exception;
            }

            if (isLast) {
                cleanup.run();
                helper.succeed();
            }
        };
    }
}
