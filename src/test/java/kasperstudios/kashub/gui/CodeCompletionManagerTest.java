package kasperstudios.kashub.gui;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import kasperstudios.kashub.core.Registry;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests for completion sources.
 *
 * <p>These guard the two ways completion previously returned nothing: object member resolution
 * (prefix after a dot) and top-level keyword/command lookup. The provider itself lives in the
 * editor integration, so these tests pin down the data layer it depends on.
 */
public class CodeCompletionManagerTest {

    @BeforeEach
    void setUp() {
        // CodeCompletionManager initialises itself in a static block; refresh the V2 object
        // members so the tests do not depend on load order.
        Registry.initialize();
        CodeCompletionManager.refreshCompletions();
    }

    @Test
    @DisplayName("Top-level keyword completion resolves")
    void keywordCompletion() {
        List<String> items = CodeCompletionManager.getCompletions("whi");
        assertTrue(items.stream().anyMatch(s -> s.equalsIgnoreCase("while")),
                "expected 'while' in " + items);
    }

    @Test
    @DisplayName("Object member completion resolves for a known object")
    void objectMemberCompletion() {
        List<String> all = CodeCompletionManager.getCompletions("player.");
        assertFalse(all.isEmpty(), "player. should list members");

        String first = all.get(0);
        assertTrue(first.startsWith("player."), "members must be fully qualified: " + first);

        String member = first.substring("player.".length());
        List<String> filtered = CodeCompletionManager.getCompletions("player." + member.substring(0, 2));
        assertTrue(filtered.contains(first), "prefix " + member.substring(0, 2) + " should keep " + first);
    }

    @Test
    @DisplayName("Object names are matched case-insensitively")
    void objectNameIsCaseInsensitive() {
        List<String> lower = CodeCompletionManager.getCompletions("system.");
        List<String> mixed = CodeCompletionManager.getCompletions("System.");
        assertEquals(lower.size(), mixed.size(), "System. and system. must resolve identically");
        assertFalse(lower.isEmpty(), "System should expose members");
    }

    @Test
    @DisplayName("Unknown object yields no members instead of throwing")
    void unknownObject() {
        assertDoesNotThrow(() -> {
            List<String> items = CodeCompletionManager.getCompletions("nosuchobject.");
            assertTrue(items.isEmpty());
        });
    }

    @Test
    @DisplayName("Empty prefix does not throw")
    void emptyPrefix() {
        assertDoesNotThrow(() -> CodeCompletionManager.getCompletions(""));
        assertDoesNotThrow(() -> CodeCompletionManager.getCompletions(null));
    }
}
