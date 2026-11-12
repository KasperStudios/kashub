package kasperstudios.kashub.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import kasperstudios.kashub.util.ScriptLogger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Engine-level regression tests for KHScript control flow, functions and expressions.
 *
 * <p>Assertions read script variables back through {@link Context#getVariable(String)} instead of
 * scraping chat or log output: {@code System.print} writes into {@code ScriptLogger}, which is
 * gated behind Minecraft config and client state, so it is not observable from a headless test.
 * Keeping every test on local variables also keeps the engine clear of player/world access.
 */
public class InterpreterTest {

    @BeforeEach
    void setUp() {
        Registry.initialize();
    }

    /** Runs the script and returns the value of {@code var} afterwards. */
    private String runFor(String var, String... lines) {
        Context ctx = new Context();
        Interpreter.execute(new ArrayList<>(Arrays.asList(lines)), ctx);
        Value v = ctx.getVariable(var);
        // getVariable returns Value.NULL (never Java null) for undeclared names.
        return (v == null || v.isNull()) ? "<unset>" : v.asString();
    }

    /** Runs the script and returns its resulting context. */
    private Context runCtx(String... lines) {
        Context ctx = new Context();
        Interpreter.execute(new ArrayList<>(Arrays.asList(lines)), ctx);
        return ctx;
    }

    // ---------------- Arithmetic & expressions ----------------

    @Test
    @DisplayName("Arithmetic precedence: multiplication binds tighter than addition")
    void arithmeticPrecedence() {
        assertEquals("14", runFor("r", "let r = 2 + 3 * 4"));
    }

    @Test
    @DisplayName("Parenthesised expressions override precedence")
    void parentheses() {
        assertEquals("20", runFor("r", "let r = (2 + 3) * 4"));
    }

    @Test
    @DisplayName("Modulo works")
    void modulo() {
        assertEquals("3", runFor("r", "let r = 7 % 4"));
    }

    @Test
    @DisplayName("Division produces fractional values (numbers are doubles)")
    void division() {
        assertEquals("2.5", runFor("r", "let r = 5 / 2"));
        assertEquals("4", runFor("r", "let r = 8 / 2"));
    }

    @Test
    @DisplayName("Comparison and logical operators")
    void comparisons() {
        assertEquals("true", runFor("r", "let r = 5 >= 5"));
        assertEquals("true", runFor("r", "let r = 5 > 3 && 2 < 4"));
        assertEquals("false", runFor("r", "let r = 5 > 3 && 2 > 4"));
        assertEquals("true", runFor("r", "let r = false || true"));
        assertEquals("false", runFor("r", "let r = !true"));
    }

    @Test
    @DisplayName("Ternary picks the correct branch")
    void ternary() {
        assertEquals("yes", runFor("r", "let x = 5", "let r = x > 3 ? \"yes\" : \"no\""));
        assertEquals("no", runFor("r", "let x = 1", "let r = x > 3 ? \"yes\" : \"no\""));
    }

    @Test
    @DisplayName("String concatenation with +")
    void stringConcat() {
        assertEquals("Hello, Steve!", runFor("r", "let n = \"Steve\"", "let r = \"Hello, \" + n + \"!\""));
    }

    @Test
    @DisplayName("typeof reports primitive types")
    void typeOf() {
        assertEquals("number", runFor("r", "let r = typeof 10"));
        assertEquals("string", runFor("r", "let r = typeof \"x\""));
        assertEquals("boolean", runFor("r", "let r = typeof true"));
    }

    // ---------------- Variables & scope ----------------

    @Test
    @DisplayName("let declares and reads a local variable")
    void letDeclaration() {
        assertEquals("42", runFor("x", "let x = 42"));
    }

    @Test
    @DisplayName("Assignment updates an existing variable")
    void assignment() {
        assertEquals("7", runFor("x", "let x = 5", "x = x + 2"));
    }

    @Test
    @DisplayName("Block scope does not leak a shadowed let into the parent")
    void blockScopeShadowing() {
        // Outer x must survive a `let x` inside the if-block unchanged.
        assertEquals("10", runFor("x",
                "let x = 10",
                "if (true) {",
                "  let x = 20",
                "  let inner = x",
                "}"));
        // `let` inside the block is block-scoped, so it must not escape to the outer scope.
        assertEquals("<unset>", runFor("inner",
                "let x = 10",
                "if (true) {",
                "  let x = 20",
                "  let inner = x",
                "}"));
    }

    // ---------------- If / else ----------------

    @Test
    @DisplayName("else runs when the if condition is false")
    void elseBranch() {
        assertEquals("B", runFor("r",
                "let r = \"none\"",
                "if (false) {",
                "  r = \"A\"",
                "} else {",
                "  r = \"B\"",
                "}"));
    }

    @Test
    @DisplayName("else is skipped when the if condition is true")
    void elseSkipped() {
        assertEquals("A", runFor("r",
                "let r = \"none\"",
                "if (true) {",
                "  r = \"A\"",
                "} else {",
                "  r = \"B\"",
                "}"));
    }

    @Test
    @DisplayName("else if chain selects the final branch")
    void elseIfChain() {
        assertEquals("Positive", runFor("r",
                "let x = 5",
                "let r = \"\"",
                "if (x < 0) {",
                "  r = \"Negative\"",
                "} else if (x == 0) {",
                "  r = \"Zero\"",
                "} else {",
                "  r = \"Positive\"",
                "}"));
    }

    @Test
    @DisplayName("else if chain selects the middle branch")
    void elseIfMiddle() {
        assertEquals("Zero", runFor("r",
                "let x = 0",
                "let r = \"\"",
                "if (x < 0) {",
                "  r = \"Negative\"",
                "} else if (x == 0) {",
                "  r = \"Zero\"",
                "} else {",
                "  r = \"Positive\"",
                "}"));
    }

    @Test
    @DisplayName("else if chain selects the first branch")
    void elseIfFirst() {
        assertEquals("Negative", runFor("r",
                "let x = -5",
                "let r = \"\"",
                "if (x < 0) {",
                "  r = \"Negative\"",
                "} else if (x == 0) {",
                "  r = \"Zero\"",
                "} else {",
                "  r = \"Positive\"",
                "}"));
    }

    // ---------------- Loops ----------------

    @Test
    @DisplayName("while loop sees variable updates made in its body")
    void whileUpdatesConditionVariable() {
        assertEquals("5", runFor("counter",
                "let counter = 0",
                "while (counter < 5) {",
                "  counter = counter + 1",
                "}"));
    }

    @Test
    @DisplayName("while loop never runs when the condition starts false")
    void whileFalseCondition() {
        assertEquals("0", runFor("counter",
                "let counter = 0",
                "while (counter < 0) {",
                "  counter = counter + 1",
                "}"));
    }

    @Test
    @DisplayName("while loop exits via break")
    void whileBreak() {
        assertEquals("3", runFor("i",
                "let i = 0",
                "while (i < 10) {",
                "  i = i + 1",
                "  if (i == 3) {",
                "    break",
                "  }",
                "}"));
    }

    @Test
    @DisplayName("for loop counts the expected number of iterations")
    void classicForLoop() {
        assertEquals("3", runFor("n",
                "let n = 0",
                "for (let i = 0; i < 3; i = i + 1) {",
                "  n = n + 1",
                "}"));
    }

    @Test
    @DisplayName("nested loops accumulate across both dimensions")
    void nestedLoops() {
        assertEquals("6", runFor("n",
                "let n = 0",
                "for (let i = 0; i < 2; i = i + 1) {",
                "  for (let j = 0; j < 3; j = j + 1) {",
                "    n = n + 1",
                "  }",
                "}"));
    }

    @Test
    @DisplayName("for-of iterates list elements")
    void forOfLoop() {
        assertEquals("60", runFor("sum",
                "let sum = 0",
                "for (let item of [10, 20, 30]) {",
                "  sum = sum + item",
                "}"));
    }

    // ---------------- Functions ----------------

    @Test
    @DisplayName("Function returns a value to the caller")
    void functionReturnValue() {
        assertEquals("8", runFor("result",
                "fn add(a, b) {",
                "  return a + b",
                "}",
                "let result = add(5, 3)"));
    }

    @Test
    @DisplayName("Function arguments are evaluated before the call")
    void functionArgumentsEvaluated() {
        assertEquals("12", runFor("r",
                "fn double(n) {",
                "  return n * 2",
                "}",
                "let x = 5",
                "let r = double(x + 1)"));
    }

    @Test
    @DisplayName("Function-local let does not leak into the caller scope")
    void functionScopeIsolation() {
        // The function returns its own shadowed x, while the caller's x stays intact.
        Context ctx = runCtx(
                "let x = 10",
                "fn test() {",
                "  let x = 20",
                "  return x",
                "}",
                "let fnSaw = test()");
        assertEquals("20", ctx.getVariable("fnSaw").asString(), "function body should see its own x");
        assertEquals("10", ctx.getVariable("x").asString(), "caller x must be untouched");
    }

    @Test
    @DisplayName("Recursive factorial works")
    void recursion() {
        assertEquals("120", runFor("result",
                "fn factorial(n) {",
                "  if (n <= 1) {",
                "    return 1",
                "  }",
                "  return n * factorial(n - 1)",
                "}",
                "let result = factorial(5)"));
    }

    @Test
    @DisplayName("Recursion depth is bounded instead of overflowing the stack")
    void recursionIsBounded() {
        // A runaway recursion must be stopped by the engine guard, not crash the JVM.
        assertDoesNotThrow(() -> {
            Context ctx = new Context();
            Interpreter.execute(new ArrayList<>(Arrays.asList(
                    "fn boom(n) {",
                    "  return boom(n + 1)",
                    "}",
                    "let r = boom(0)")), ctx);
        });
    }

    @Test
    @DisplayName("Hitting the recursion guard reports an error instead of failing silently")
    void recursionLimitIsReported() {
        // The guard existed, but the call wrapper swallowed the exception as Value.NULL, so a
        // runaway recursion produced no output at all and the task just stopped. "Did not crash"
        // is not enough: the failure has to be observable.
        ScriptLogger logger = ScriptLogger.getInstance();
        int errorsBefore = logger.getLogsByLevel(ScriptLogger.LogLevel.ERROR).size();

        Context ctx = new Context();
        Interpreter.execute(new ArrayList<>(Arrays.asList(
                "fn boom(n) {",
                "  return boom(n + 1)",
                "}",
                "let r = boom(0)")), ctx);

        List<ScriptLogger.LogEntry> errors = logger.getLogsByLevel(ScriptLogger.LogLevel.ERROR);
        assertTrue(errors.size() > errorsBefore, "recursion limit produced no error entry");
        assertTrue(errors.stream().anyMatch(e -> e.message != null
                        && e.message.toLowerCase().contains("recursion")),
                "no error mentions the recursion limit: " + errors);
    }

    @Test
    @DisplayName("Function with a side effect mutates caller-visible variable")
    void functionSideEffect() {
        assertEquals("42", runFor("r",
                "let r = 0",
                "fn setIt() {",
                "  return 42",
                "}",
                "r = setIt()"));
    }

    // ---------------- Collections & protos ----------------

    @Test
    @DisplayName("List literal and length proto")
    void listLength() {
        assertEquals("3", runFor("r", "let l = [1, 2, 3]", "let r = l.length"));
    }

    @Test
    @DisplayName("List index access")
    void listIndexAccess() {
        assertEquals("20", runFor("r", "let l = [10, 20, 30]", "let r = l[1]"));
    }

    @Test
    @DisplayName("String proto methods")
    void stringProtos() {
        assertEquals("HELLO", runFor("r", "let r = \"hello\".toUpperCase()"));
        assertEquals("5", runFor("r", "let r = \"hello\".length"));
        assertEquals("true", runFor("r", "let r = \"hello\".contains(\"ell\")"));
    }

    // ---------------- Increment / compound assignment ----------------

    @Test
    @DisplayName("Post-increment x++ mutates the variable")
    void postIncrement() {
        assertEquals("6", runFor("x", "let x = 5", "x++"));
    }

    @Test
    @DisplayName("Pre-increment ++x mutates the variable")
    void preIncrement() {
        assertEquals("6", runFor("x", "let x = 5", "++x"));
    }

    @Test
    @DisplayName("Post-decrement x-- mutates the variable")
    void postDecrement() {
        assertEquals("4", runFor("x", "let x = 5", "x--"));
    }

    @Test
    @DisplayName("Compound assignment x += n mutates the variable")
    void compoundAssignment() {
        assertEquals("8", runFor("x", "let x = 5", "x += 3"));
        assertEquals("2", runFor("x", "let x = 5", "x -= 3"));
        assertEquals("15", runFor("x", "let x = 5", "x *= 3"));
        assertEquals("2.5", runFor("x", "let x = 5", "x /= 2"));
    }

    @Test
    @DisplayName("Increment as a for-loop update expression")
    void incrementInForLoop() {
        assertEquals("3", runFor("n",
                "let n = 0",
                "for (let i = 0; i < 3; i++) {",
                "  n = n + 1",
                "}"));
    }

    @Test
    @DisplayName("Compound assignment as a for-loop update expression")
    void compoundInForLoop() {
        assertEquals("3", runFor("n",
                "let n = 0",
                "for (let i = 0; i < 3; i += 1) {",
                "  n = n + 1",
                "}"));
    }

    // ---------------- Parentheses-optional flow headers ----------------

    @Test
    @DisplayName("while without parentheses still runs the body")
    void whileWithoutParens() {
        assertEquals("3", runFor("i",
                "let i = 0",
                "while i < 3 {",
                "  i = i + 1",
                "}"));
    }

    @Test
    @DisplayName("if without parentheses still runs the body")
    void ifWithoutParens() {
        assertEquals("7", runFor("r",
                "let r = 0",
                "if 2 > 1 {",
                "  r = 7",
                "}"));
    }

    @Test
    @DisplayName("for-of without parentheses still runs the body")
    void forOfWithoutParens() {
        assertEquals("1", runFor("seen",
                "let seen = 0",
                "let list = [1]",
                "for item of list {",
                "  seen = 1",
                "}"));
    }

    @Test
    @DisplayName("An unmatched block header raises instead of being skipped silently")
    void unmatchedBlockHeaderIsReported() {
        // Previously the header failed to match any command and the whole block
        // (plus its body) vanished without an error - the classic "engine prints
        // nothing" symptom.
        assertDoesNotThrow(() -> {
            Context ctx = new Context();
            Interpreter.execute(new ArrayList<>(Arrays.asList(
                    "whilex foo < 3 {",
                    "  let a = 1",
                    "}")), ctx);
        });
        // The line itself must surface as an error in the logger buffer.
        assertTrue(ScriptLogger.getInstance().getLogsByLevel(ScriptLogger.LogLevel.ERROR).stream()
                        .anyMatch(e -> e.message.contains("Unknown block command")),
                "expected an 'Unknown block command' error entry");
    }
}
