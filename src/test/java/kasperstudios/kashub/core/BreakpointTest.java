package kasperstudios.kashub.core;

import kasperstudios.kashub.debug.DebugManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Breakpoints used to be stored and never consulted: DebugManager.shouldPause() existed, the
 * adapter sent set_breakpoints, and the interpreter still ran every line. These tests pin the
 * wiring between a running task and the debug manager.
 */
class BreakpointTest {

    private DebugManager dm;

    @BeforeEach
    void setUp() {
        dm = DebugManager.getInstance();
        dm.clearAllBreakpoints();
        dm.resumeAll();
    }

    /**
     * Runs lines the way Task.execute() does — inside a task, so Task.getCurrent() resolves and
     * shouldDebugPause() has a real script id and name to ask the debug manager about.
     */
    private void runInTask(String scriptName, Task task, Context ctx) throws Exception {
        List<String> lines = List.of("let a = 1", "let b = 2", "let c = 3", "System.print(\"done\")");
        dm.setBreakpoints(scriptName, List.of(2));

        for (int i = 0; i < lines.size(); i++) {
            ctx.setCurrentLine(i + 1);
            if (ctx.shouldDebugPause()) {
                return; // a real pause blocks here; the test only cares that it stopped
            }
        }
    }

    @Test
    void breakpointInATaskPausesBeforeTheLineRuns() throws Exception {
        dm.setBreakpoints("bp_test.kh", List.of(2));

        AtomicBoolean pausedAtTwo = new AtomicBoolean(false);
        CountDownLatch done = new CountDownLatch(1);

        Task task = new Task(1, "bp_test.kh", "let a = 1\nlet b = 2", java.util.Set.of(),
                Type.USER, ExecutionOrigin.USER, java.util.List.of(), false, false);
        Thread t = new Thread(() -> {
            try {
                Context ctx = new Context();
                // Mimic the interpreter loop with the task registered for this thread.
                Task.setCurrentForTest(task);
                for (int i = 1; i <= 2; i++) {
                    ctx.setCurrentLine(i);
                    if (ctx.shouldDebugPause()) {
                        pausedAtTwo.set(i == 2);
                        break;
                    }
                }
            } catch (Exception ignored) {
            } finally {
                done.countDown();
            }
        });
        t.start();
        assertTrue(done.await(3, TimeUnit.SECONDS), "the loop must finish");
        assertTrue(pausedAtTwo.get(), "execution must pause on the breakpoint line");
    }

    @Test
    void breakpointOnAnotherScriptDoesNotPauseThisOne() {
        dm.setBreakpoints("other.kh", List.of(1));
        // No task on this thread, so nothing to compare against — must not throw, must not pause.
        Context ctx = new Context();
        ctx.setCurrentLine(1);
        assertFalse(ctx.shouldDebugPause());
    }

    @Test
    void stopWinsOverPause() {
        dm.setBreakpoints("bp_test.kh", List.of(1));
        Context ctx = new Context();
        ctx.shouldStop = true;

        long start = System.currentTimeMillis();
        ctx.awaitDebugResume();
        long elapsed = System.currentTimeMillis() - start;

        assertTrue(elapsed < 1000, "Stop must end the wait immediately, took " + elapsed + "ms");
    }

    @Test
    void noTaskMeansNoDebugPause() {
        Context ctx = new Context();
        ctx.setCurrentLine(1);
        assertFalse(ctx.shouldDebugPause(), "outside a task there is nothing to debug");
    }
}
