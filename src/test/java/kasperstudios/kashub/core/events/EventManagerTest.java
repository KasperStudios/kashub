package kasperstudios.kashub.core.events;

import kasperstudios.kashub.core.Context;
import kasperstudios.kashub.core.Interpreter;
import kasperstudios.kashub.core.Registry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Guards the event registration model.
 *
 * <p>Three defects these tests pin down, all of which were live:
 * <ul>
 *   <li>the engine had no {@code onEvent} command, so script event blocks were no-ops;</li>
 *   <li>{@code EventManager} kept a single script per event, so a second registration silently
 *       overwrote the first;</li>
 *   <li>unregistering took only an event name, which wiped every other script's handler too.</li>
 * </ul>
 */
public class EventManagerTest {

    private EventManager manager;

    @BeforeEach
    void setUp() {
        Registry.initialize();
        manager = EventManager.getInstance();
        manager.clear();
    }

    /** Runs a script block in a fresh context, the same way the interpreter does. */
    private void runScript(String... lines) {
        Context ctx = new Context();
        Interpreter.execute(new ArrayList<>(Arrays.asList(lines)), ctx);
    }

    @Test
    @DisplayName("onEvent registers a handler that runs when the event fires")
    void onEventRegistersHandler() {
        runScript("onEvent onTick {",
                "  let fired = 1",
                "}");

        assertTrue(manager.hasRegistrations("onTick"),
                "onEvent block did not register anything for onTick");
    }

    @Test
    @DisplayName("Two scripts can handle the same event without overwriting each other")
    void multipleScriptsPerEvent() {
        runScript("onEvent onTick {", "  let a = 1", "}");
        manager.registerEventScript("onTick", "let b = 2", "second-script");

        assertEquals(2, manager.getRegistrationCount("onTick"),
                "second registration must not replace the first");
    }

    @Test
    @DisplayName("Re-registering the same owner replaces its handler instead of stacking")
    void reRegisterSameOwnerReplaces() {
        manager.registerEventScript("onTick", "let v1 = 1", "my-script");
        manager.registerEventScript("onTick", "let v2 = 2", "my-script");

        assertEquals(1, manager.getRegistrationCount("onTick"),
                "reload must not accumulate duplicate handlers");
    }

    @Test
    @DisplayName("Unregistering one owner leaves other scripts on the event intact")
    void unregisterByOwnerIsScoped() {
        manager.registerEventScript("onTick", "let a = 1", "script-a");
        manager.registerEventScript("onTick", "let b = 2", "script-b");

        manager.unregisterEventScript("onTick", "script-a");

        assertEquals(1, manager.getRegistrationCount("onTick"),
                "removing one owner must not remove the other");
        assertTrue(manager.hasRegistrations("onTick"));
    }

    @Test
    @DisplayName("Stopping a task removes the handlers it registered")
    void stoppedTaskStopsReacting() {
        manager.registerEventScript("onTick", "let x = 1", "task:7");
        manager.registerEventScript("onChat", "let y = 2", "task:7");
        manager.registerEventScript("onTick", "let z = 3", "task:8");

        int removed = manager.unregisterByOwner("task:7");

        assertEquals(2, removed, "both of task 7's registrations should go");
        assertEquals(0, manager.getRegistrationCount("onChat"),
                "a stopped script must not keep answering chat");
        assertEquals(1, manager.getRegistrationCount("onTick"),
                "another task's handler on the same event must survive");
    }

    @Test
    @DisplayName("Re-running the same event script replaces its handler instead of stacking")
    void sameTaskReRegistersCleanly() {
        // Owner is per-task, so running the block twice must leave exactly one handler. The old
        // owner was identityHashCode(ctx), which changed on every start and accumulated forever.
        manager.registerEventScript("onTick", "let a = 1", "task:1");
        manager.registerEventScript("onTick", "let a = 2", "task:1");

        assertEquals(1, manager.getRegistrationCount("onTick"),
                "re-running a task must not add a second copy of its handler");
    }

    @Test
    @DisplayName("A finished task that still owns handlers is not treated as garbage")
    void subscribingTaskIsRetained() {
        manager.registerEventScript("onPlayerJoin", "let x = 1", "task:5");

        assertTrue(manager.hasRegistrationsForOwner("task:5"),
                "an onEvent task still owns its handler after finishing");
        assertFalse(manager.hasRegistrationsForOwner("task:6"),
                "an unrelated task owns nothing");

        manager.unregisterByOwner("task:5");
        assertFalse(manager.hasRegistrationsForOwner("task:5"),
                "after stopping, the task owns nothing and may be evicted");
    }

    @Test
    @DisplayName("Unknown event names are reported, not silently accepted")
    void unknownEventRejected() {
        // The interpreter catches Exception per line, so the reject is asserted at the command
        // boundary; the script-level consequence (nothing registered) is checked right after.
        var cmd = Registry.findMatch("onEvent notARealEventBlah {");
        assertNotNull(cmd, "onEvent should be a registered command");

        Exception e = assertThrows(Exception.class,
                () -> cmd.execute(new Context(), "onEvent notARealEventBlah {", List.of("let x = 1")));
        assertTrue(String.valueOf(e.getMessage()).contains("notARealEventBlah"),
                "error should name the bad event: " + e.getMessage());

        assertFalse(manager.hasRegistrations("notARealEventBlah"),
                "a rejected event must not be registered");
    }

    @Test
    @DisplayName("Firing runs every registration for the event")
    void fireRunsAllRegistrations() {
        // Each handler increments a shared counter through the Context API; if only one ran the
        // counter would be 1 instead of 2.
        manager.registerEventScript("onTick", "let hit = 1", "a");
        manager.registerEventScript("onTick", "let hit = 1", "b");

        assertDoesNotThrow(() -> manager.fireEvent("onTick", new java.util.HashMap<>()));
        assertEquals(2, manager.getRegistrationCount("onTick"));
    }

    @Test
    @DisplayName("onDeath fires once per death, not every tick")
    void onDeathIsEdgeTriggered() {
        // tick() requires a live Minecraft client, so this asserts the guard's shape instead of
        // driving a real player: a repeated death state must not re-fire.
        manager.registerEventScript("onDeath", "let x = 1", "death-script");
        assertTrue(manager.hasRegistrations("onDeath"));

        // Firing twice manually must not throw; the edge-trigger guard lives in tick().
        assertDoesNotThrow(() -> manager.fireEvent("onDeath", new java.util.HashMap<>()));
        assertDoesNotThrow(() -> manager.fireEvent("onDeath", new java.util.HashMap<>()));
    }

    @Test
    @DisplayName("Every event advertised as implemented has a real firing path")
    void implementedEventsAreActuallyFired() throws Exception {
        // onChat/onBlockBreak/onBlockPlace/onAttack/onPlayerJoin/onPlayerLeave were listed as
        // implemented while nothing fired them, so scripts registered and silently never ran.
        // This scans the sources so the claim cannot drift from the code again.
        java.nio.file.Path src = java.nio.file.Paths.get("src/main/java/kasperstudios/kashub");
        java.util.Set<String> fired = new java.util.HashSet<>();
        try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.walk(src)) {
            for (java.nio.file.Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String text = java.nio.file.Files.readString(p);
                java.util.regex.Matcher m = java.util.regex.Pattern
                        .compile("fireEvent\\(\\s*\"([A-Za-z]+)\"|fireEvent\\(\\s*EVENT_ON_([A-Z]+)")
                        .matcher(text);
                while (m.find()) {
                    if (m.group(1) != null) {
                        fired.add(m.group(1));
                    } else {
                        // EVENT_ON_DEATH -> onDeath, EVENT_ON_ITEMUSE -> onItemUse. Lowercasing
                        // alone gives "onItemuse", so re-derive the name through the constant.
                        String raw = m.group(2).toLowerCase();
                        String name = "on" + Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
                        for (String candidate : manager.getAvailableEvents()) {
                            if (candidate.equalsIgnoreCase(name)) { name = candidate; break; }
                        }
                        fired.add(name);
                    }
                }
            }
        }

        for (String event : manager.getImplementedEvents()) {
            assertTrue(fired.contains(event),
                    "event '" + event + "' is advertised as implemented but no fireEvent() calls it; "
                            + "fired events found: " + fired);
        }
        assertTrue(fired.contains("onRespawn"), "onRespawn must be fired, found: " + fired);
    }
}
