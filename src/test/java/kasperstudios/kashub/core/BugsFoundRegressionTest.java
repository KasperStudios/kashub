package kasperstudios.kashub.core;

import kasperstudios.kashub.core.commands.FunctionDeclarationCommand.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Executable counterparts of the examples in BUGS_FOUND.md.
 *
 * <p>The current engine uses Context (not the removed VariableStore) and Parser for expressions.
 * Legacy {@code print x} and {@code "$name"} examples become {@code System.print(x)} and string
 * concatenation. Only the output sink is replaced: this does not test Minecraft chat or API output.
 */
@Timeout(5)
class BugsFoundRegressionTest {
    private Context context;
    private List<String> output;

    @BeforeEach
    void setUp() {
        Registry.initialize();
        context = new Context();
        output = new ArrayList<>();
        // A non-null player prevents Interpreter's game-object injection. No player API is used.
        context.declareVariable("player", Value.of(true));
        context.declareVariable("System", Value.of(Map.of("print", Value.of((Callable) (ctx, args) -> {
            output.add(args.isEmpty() ? "" : args.getFirst().asString());
            return Value.NULL;
        }))));
    }

    private void execute(String script) {
        Interpreter.execute(new ArrayList<>(script.lines().toList()), context);
    }

    @Test
    void greetingCallsOutputMethodRatherThanConflictingWithFunctionDispatch() {
        execute("""
                fn greet(name) {
                    System.print("Hello, " + name + "!")
                }
                greet("Steve")
                """);
        assertEquals(List.of("Hello, Steve!"), output);
    }

    @Test
    void returnYieldsValueAndSkipsRemainingStatements() {
        execute("""
                fn add(a, b) {
                    return a + b
                    System.print("unreachable")
                }
                let result = add(5, 3)
                System.print(result)
                System.print("caller resumed")
                """);
        assertEquals(8.0, context.getVariable("result").asDouble());
        assertEquals(List.of("8", "caller resumed"), output);
        assertFalse(context.shouldReturn, "callee return must not terminate its caller");
    }

    @Test
    void expressionsInEveryArgumentAreEvaluatedBeforeParameterBinding() {
        execute("""
                let x = 5
                let y = 3
                fn double(n) {
                    return n * 2
                }
                fn add(a, b) {
                    return a + b
                }
                System.print(double(x + 1))
                System.print(add(x + 1, y * 2))
                System.print(add(double(x + 1), y * 2))
                """);
        assertEquals(List.of("12", "12", "18"), output);
    }

    @Test
    void functionLocalsAndParametersDoNotEscapeAcrossCalls() {
        execute("""
                let x = 10
                fn inspect(x) {
                    let localOnly = x + 1
                    System.print(x)
                    return localOnly
                }
                let first = inspect(20)
                let second = inspect(30)
                System.print(x)
                """);
        assertEquals(List.of("20", "30", "10"), output);
        assertEquals(21.0, context.getVariable("first").asDouble());
        assertEquals(31.0, context.getVariable("second").asDouble());
        assertFalse(context.hasVariable("localOnly"));
        assertTrue(context.getVariable("localOnly").isNull());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 5, 7})
    void recursiveFactorialPreservesEachCallsParameter(int n) {
        execute("""
                fn factorial(n) {
                    if (n <= 1) {
                        return 1
                    }
                    return n * factorial(n - 1)
                }
                """);
        long expected = 1;
        for (int factor = 2; factor <= n; factor++) {
            expected *= factor;
        }
        // Exercise the real expression evaluator and Function.call, not a Java factorial helper.
        assertEquals((double) expected, Parser.evaluate("factorial(" + n + ")", context).asDouble());
        assertFalse(context.hasVariable("n"));
        assertFalse(context.shouldReturn);
    }

    @ParameterizedTest
    @CsvSource({"true,A", "false,B"})
    void ifElseExecutesExactlyOneBranch(boolean condition, String expected) {
        context.declareVariable("condition", Value.of(condition));
        execute("""
                if (condition) {
                    System.print("A")
                } else {
                    System.print("B")
                }
                System.print("after")
                """);
        assertEquals(List.of(expected, "after"), output);
    }

    @ParameterizedTest
    @CsvSource({"-5,Negative", "0,Zero", "5,Positive"})
    void elseIfSelectsExactlyOneBranch(int x, String expected) {
        context.declareVariable("x", Value.of(x));
        execute("""
                if (x < 0) {
                    System.print("Negative")
                } else if (x == 0) {
                    System.print("Zero")
                } else {
                    System.print("Positive")
                }
                """);
        assertEquals(List.of(expected), output);
    }

    @Test
    void whileReevaluatesCounterAndEmitsEveryIterationInOrder() {
        execute("""
                let counter = 0
                while (counter < 5) {
                    counter++
                    System.print(counter)
                }
                """);
        assertEquals(List.of("1", "2", "3", "4", "5"), output);
        assertEquals(5.0, context.getVariable("counter").asDouble());
    }

    @Test
    void expressionEvaluatorCallsArgumentsOnceInLeftToRightOrder() {
        List<String> calls = new ArrayList<>();
        context.declareVariable("next", Value.of((Callable) (ctx, args) -> {
            calls.add(args.getFirst().asString());
            return Value.of(calls.size());
        }));
        context.declareVariable("pair", Value.of((Callable) (ctx, args) -> {
            assertEquals(2, args.size());
            return Value.of(args.get(0).asDouble() * 10 + args.get(1).asDouble());
        }));
        assertEquals(12.0, Parser.evaluate("pair(next(\"first\"), next(\"second\"))", context).asDouble());
        assertEquals(List.of("first", "second"), calls);
    }

    @Test
    void contextDeclarationsShadowButAssignmentsUpdateExistingParentBindings() {
        context.declareVariable("x", Value.of(10));
        Context child = new Context(context, true);
        child.declareVariable("x", Value.of(20));
        child.setVariable("x", Value.of(21));
        child.declareVariable("localOnly", Value.of(1));
        assertEquals(10.0, context.getVariable("x").asDouble());
        assertEquals(21.0, child.getVariable("x").asDouble());
        assertFalse(context.hasVariable("localOnly"));

        context.declareVariable("shared", Value.of(1));
        child.setVariable("shared", Value.of(2));
        assertEquals(2.0, context.getVariable("shared").asDouble());
    }

    @Test
    void functionWithoutReturnProducesNullAndDoesNotLeakItsLocals() {
        Function function = new Function("noReturn", List.of("argument"), List.of("let localOnly = argument"));
        assertTrue(function.call(context, List.of(Value.of(7))).isNull());
        assertFalse(context.hasVariable("argument"));
        assertFalse(context.hasVariable("localOnly"));
    }
}
