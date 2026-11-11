package kasperstudios.kashub.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.ArrayList;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Performance and stress guards for the interpreter.
 *
 * <p>These are not micro-benchmarks. They exist to catch the two failure modes that actually hurt
 * players: a loop that never terminates (freezes the client) and per-iteration cost that grows with
 * workload. The assertions are deliberately generous — they must stay green on slow CI machines —
 * while still failing loudly on a real regression such as an O(n^2) change in variable lookup.
 */
public class InterpreterPerformanceTest {

    @BeforeEach
    void setUp() {
        Registry.initialize();
    }

    /** Runs the given lines and returns how long it took in milliseconds. */
    private long timeRun(String... lines) {
        long start = System.nanoTime();
        Context ctx = new Context();
        Interpreter.execute(new ArrayList<>(Arrays.asList(lines)), ctx);
        return (System.nanoTime() - start) / 1_000_000L;
    }

    @Test
    @DisplayName("A 10k-iteration loop completes quickly")
    void loopThroughput() {
        long ms = timeRun(
                "let sum = 0",
                "for (let i = 0; i < 10000; i++) {",
                "  sum = sum + i",
                "}");

        // 10k iterations is trivial work; even a slow CI box should finish well under 10s.
        assertTrue(ms < 10_000, "10k iterations took " + ms + "ms");
    }

    @Test
    @DisplayName("Cost scales roughly linearly with iteration count")
    void linearScaling() {
        long small = timeRun(
                "let a = 0",
                "for (let i = 0; i < 1000; i++) {",
                "  a = a + 1",
                "}");

        long large = timeRun(
                "let b = 0",
                "for (let i = 0; i < 8000; i++) {",
                "  b = b + 1",
                "}");

        // 8x the work must not cost 8x squared. Allow a wide margin for JIT warmup on the first run.
        long budget = Math.max(small * 30, 2_000);
        assertTrue(large < budget,
                "8x workload cost " + large + "ms vs " + small + "ms for 1x (budget " + budget + "ms)");
    }

    @Test
    @DisplayName("Deep but legitimate recursion still works")
    void deepRecursionWithinLimit() {
        assertDoesNotThrow(() -> timeRun(
                "fn count(n) {",
                "  if (n <= 0) { return 0 }",
                "  return count(n - 1)",
                "}",
                "let r = count(100)"));
    }

    @Test
    @DisplayName("Runaway recursion is contained as a script error, not a JVM crash")
    void runawayRecursionIsContained() {
        // Interpreter.execute catches Exception per line and logs it via ScriptLogger, so a guarded
        // overflow never reaches the caller. A StackOverflowError is an Error and would NOT be
        // caught there - it used to propagate and take the whole client down. Asserting that the
        // run simply returns is therefore the real contract: the depth guard converted the crash
        // into a logged script error.
        assertDoesNotThrow(() -> timeRun(
                "fn boom(n) {",
                "  return boom(n + 1)",
                "}",
                "let x = boom(0)"),
                "runaway recursion escaped the interpreter and would crash the client");
    }

    @Test
    @DisplayName("Recursion beyond the depth limit stops instead of recursing forever")
    void recursionDepthIsBounded() {
        // Each call increments its argument, so reaching the limit is guaranteed. If the guard were
        // missing this would recurse until the JVM stack died; the time budget catches that too.
        long ms = timeRun(
                "fn boom(n) {",
                "  return boom(n + 1)",
                "}",
                "let x = boom(0)");
        assertTrue(ms < 10_000, "bounded recursion took " + ms + "ms");
    }

    @Test
    @DisplayName("Many variables do not degrade lookup into a scan")
    void manyVariables() {
        long ms = timeRun(
                "let v0 = 0",
                "let v1 = 0", "let v2 = 0", "let v3 = 0", "let v4 = 0",
                "let v5 = 0", "let v6 = 0", "let v7 = 0", "let v8 = 0", "let v9 = 0",
                "for (let i = 0; i < 5000; i++) {",
                "  v0 = v0 + v1 + v2 + v3 + v4 + v5 + v6 + v7 + v8 + v9",
                "}");

        assertTrue(ms < 10_000, "5000 iterations over 10 variables took " + ms + "ms");
    }
}
