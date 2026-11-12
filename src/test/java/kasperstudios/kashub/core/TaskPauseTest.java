package kasperstudios.kashub.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code pause()} used to set a flag that nothing read: a paused {@code while} loop kept printing at
 * full speed while the API reported "paused". These tests hold the pause to actually blocking.
 * <p>
 * Progress is measured with an {@link AtomicInteger} the script itself increments through a
 * registered function, so the test does not depend on log capture.
 */
class TaskPauseTest {

    private final AtomicInteger ticks = new AtomicInteger();

    @BeforeEach
    void setUp() {
        Registry.initialize();
    }

    private Task task(String code) {
        Task t = new Task(1, "pause-test", code, Set.of(), Type.USER,
                ExecutionOrigin.USER, List.of(), false, false);
        t.getContext().setVariable("tick_test", Value.of((Callable)
                (c, args) -> { ticks.incrementAndGet(); return Value.NULL; }));
        return t;
    }

    private static final String LOOP =
            "i = 0\nwhile (true) {\n  tick_test()\n  i = i + 1\n  wait(20)\n}";

    @Test
    void pausedLoopStopsRunning() throws Exception {
        Task t = task(LOOP);
        t.start();
        Thread.sleep(300);
        assertTrue(ticks.get() > 0, "loop never started, the test proves nothing");

        t.pause();
        Thread.sleep(150);            // let any in-flight iteration finish
        int atPause = ticks.get();
        Thread.sleep(400);            // pause window

        assertEquals(atPause, ticks.get(),
                "a paused task kept running - pause() is only a label again");

        t.stop();
    }

    @Test
    void resumeContinuesTheLoop() throws Exception {
        Task t = task(LOOP);
        t.start();
        Thread.sleep(200);

        t.pause();
        Thread.sleep(150);
        int paused = ticks.get();
        Thread.sleep(300);
        assertEquals(paused, ticks.get(), "loop ran while paused");

        t.resume();
        Thread.sleep(400);
        assertTrue(ticks.get() > paused, "resume did not restart the loop");
        assertEquals(State.RUNNING, t.getState());

        t.stop();
    }

    @Test
    void pausedTaskCanStillBeStopped() throws Exception {
        Task t = task(LOOP);
        t.start();
        Thread.sleep(200);

        t.pause();
        Thread.sleep(300);

        t.stop();
        Thread.sleep(300);
        int after = ticks.get();
        Thread.sleep(200);

        assertEquals(State.STOPPED, t.getState());
        assertEquals(after, ticks.get(), "a stopped paused task kept running");
    }
}
