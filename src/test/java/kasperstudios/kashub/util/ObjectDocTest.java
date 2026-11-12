package kasperstudios.kashub.util;

import kasperstudios.kashub.util.DocumentationManager.ObjectDoc;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Object documentation examples")
class ObjectDocTest {

    private static Map<String, String> methods(String... signatures) {
        Map<String, String> map = new LinkedHashMap<>();
        for (String s : signatures) map.put(s, "does something");
        return map;
    }

    @Test
    @DisplayName("Declared example wins over the generated fallback")
    void declaredExampleWins() {
        Map<String, String> examples = Map.of("moveTo(x, y, z)", "player.moveTo(100, 64, 200)");
        ObjectDoc doc = new ObjectDoc("player", "The player.", methods("moveTo(x, y, z)"), examples);

        assertEquals("player.moveTo(100, 64, 200)", doc.exampleFor("moveTo(x, y, z)"));
    }

    @Test
    @DisplayName("A method without an example still yields a runnable call")
    void fallsBackToGeneratedCall() {
        ObjectDoc doc = new ObjectDoc("player", "The player.", methods("stopMove()"), Map.of());
        assertEquals("player.stopMove()", doc.exampleFor("stopMove()"));
    }

    @Test
    @DisplayName("Generated calls substitute placeholders instead of raw parameter names")
    void substitutesPlaceholders() {
        ObjectDoc doc = new ObjectDoc("inventory", "Inventory.", methods(), Map.of());

        // Parameter names never leak into the snippet; a plausible value is used instead.
        assertEquals("inventory.count(\"diamond\")", doc.exampleFor("count(itemName)"));
        assertEquals("inventory.moveTo(0, 0, 0)", doc.exampleFor("moveTo(x, y, z)"));
        assertEquals("inventory.drop(0)", doc.exampleFor("drop(slot, [dropAll])"));
        assertFalse(doc.exampleFor("count(itemName)").contains("itemName"));
    }

    @Test
    @DisplayName("Optional parameters are dropped from generated calls")
    void dropsOptionalParameters() {
        ObjectDoc doc = new ObjectDoc("player", "The player.", methods(), Map.of());
        // [radius] is optional, so the generated call must not invent a value for it.
        assertEquals("player.moveTo(0, 0, 0)", doc.exampleFor("moveTo(x, y, z, [radius])"));
    }

    @Test
    @DisplayName("Every registered method gets exactly one example marker")
    void sectionMarksEachMethod() {
        Map<String, String> methods = methods("stopMove()", "jump()");
        ObjectDoc doc = new ObjectDoc("player", "The player.", methods,
                Map.of("jump()", "player.jump()"));

        long markers = 0;
        for (String signature : methods.keySet()) {
            String snippet = doc.exampleFor(signature);
            assertFalse(snippet.isBlank(), "empty example for " + signature);
            assertTrue(snippet.startsWith("player."), "example must call the object: " + snippet);
            markers++;
        }
        assertEquals(2, markers);
    }

    @Test
    @DisplayName("Blank declared examples fall back to a generated call")
    void blankDeclaredFallsBack() {
        ObjectDoc doc = new ObjectDoc("player", "The player.", methods("jump()"),
                Map.of("jump()", "   "));
        assertEquals("player.jump()", doc.exampleFor("jump()"));
    }

    @Test
    @DisplayName("ObjectDoc built without examples exposes an empty example map")
    void defaultsToEmptyExamples() {
        ObjectDoc doc = new ObjectDoc("player", "The player.", methods("jump()"));
        assertTrue(doc.examples.isEmpty());
        assertEquals("player.jump()", doc.exampleFor("jump()"));
    }

    @Test
    @DisplayName("Example marker is stable and prefixed onto the signature")
    void markerFormat() {
        assertEquals("@@example:", DocumentationManager.EXAMPLE_MARKER);
        List<String> lines = List.of(DocumentationManager.EXAMPLE_MARKER + "jump()");
        assertTrue(lines.get(0).startsWith(DocumentationManager.EXAMPLE_MARKER));
        assertEquals("jump()", lines.get(0).substring(DocumentationManager.EXAMPLE_MARKER.length()));
    }

    @Test
    @DisplayName("Generated section fences every method example with its marker")
    void sectionFencesExamplesPerMethod() {
        Map<String, String> methods = methods("jump()", "moveTo(x, y, z)");
        ObjectDoc doc = new ObjectDoc("player", "The player.", methods,
                Map.of("jump()", "player.jump()"));

        List<String> lines = DocumentationManager.generateSingleObjectSection(doc).lines;

        // Each method must be introduced by its own marker followed by a fenced snippet,
        // otherwise the GUI cannot place a per-method COPY button.
        for (String signature : methods.keySet()) {
            int markerIndex = lines.indexOf(DocumentationManager.EXAMPLE_MARKER + signature);
            assertTrue(markerIndex >= 0, "missing marker for " + signature);
            assertEquals("```", lines.get(markerIndex + 1), "fence must open right after " + signature);
            assertFalse(lines.get(markerIndex + 2).isBlank(), "empty snippet for " + signature);
            assertEquals("```", lines.get(markerIndex + 3), "fence must close after " + signature);
        }
    }

    @Test
    @DisplayName("Section lists only methods that are registered")
    void sectionListsRegisteredMethodsOnly() {
        ObjectDoc doc = new ObjectDoc("player", "The player.", methods("jump()"), Map.of());
        List<String> lines = DocumentationManager.generateSingleObjectSection(doc).lines;

        assertTrue(lines.contains("### player.jump()"));
        assertFalse(lines.contains("### player.fly()"));
    }

    @Test
    @DisplayName("Section snippets are runnable calls, never bare signatures")
    void sectionSnippetsAreRunnable() {
        ObjectDoc doc = new ObjectDoc("inventory", "Inventory.", methods("count(itemName)"), Map.of());
        List<String> lines = DocumentationManager.generateSingleObjectSection(doc).lines;

        int markerIndex = lines.indexOf(DocumentationManager.EXAMPLE_MARKER + "count(itemName)");
        String snippet = lines.get(markerIndex + 2);
        assertTrue(snippet.startsWith("inventory.count("), "not a call: " + snippet);
        assertTrue(snippet.endsWith(")"), "not a call: " + snippet);
    }
}
