package kasperstudios.kashub.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Script path handling")
class ScriptPathsTest {

    private static final Path SCRIPTS = Path.of("/tmp/kashub-test/scripts");

    @Test
    @DisplayName("VFS home prefix is stripped from script names")
    void stripsHomePrefix() {
        assertEquals("ponos.kh", ScriptPaths.stripHomePrefix("~/ponos.kh"));
        assertEquals("ponos.kh", ScriptPaths.stripHomePrefix("~ponos.kh"));
        assertEquals("sub/ponos.kh", ScriptPaths.stripHomePrefix("~/sub/ponos.kh"));
        assertEquals("ponos.kh", ScriptPaths.stripHomePrefix("ponos.kh"));
        assertEquals("ponos.kh", ScriptPaths.stripHomePrefix("/ponos.kh"));
    }

    @Test
    @DisplayName("Null and empty names are rejected instead of resolving to the root")
    void rejectsEmptyNames() {
        assertNull(ScriptPaths.resolveInside(SCRIPTS, null));
        assertNull(ScriptPaths.resolveInside(SCRIPTS, ""));
        assertNull(ScriptPaths.resolveInside(SCRIPTS, "~"));
        assertNull(ScriptPaths.resolveInside(SCRIPTS, "~/"));
    }

    @Test
    @DisplayName("A tilde-prefixed name never creates a literal '~' directory")
    void noLiteralTildeDirectory() {
        Path resolved = ScriptPaths.resolveInside(SCRIPTS, "~/ponos.kh");
        assertEquals(SCRIPTS.resolve("ponos.kh"), resolved);
        // The regression: the old code produced <scripts>/~/ponos.kh
        assertTrue(resolved.toString().indexOf("~") < 0,
                "resolved path must not contain a literal tilde: " + resolved);
    }

    @Test
    @DisplayName("Names that escape the scripts directory via '..' are blocked")
    void blocksTraversal() {
        assertNull(ScriptPaths.resolveInside(SCRIPTS, "../config.json"));
        assertNull(ScriptPaths.resolveInside(SCRIPTS, "~/../../etc/passwd"));
        assertEquals(SCRIPTS.resolve("ponos.kh"), ScriptPaths.resolveInside(SCRIPTS, "~/ponos.kh"));
    }

    @Test
    @DisplayName("Subdirectories inside the scripts root still resolve")
    void allowsSubdirectories() {
        Path resolved = ScriptPaths.resolveInside(SCRIPTS, "~/lib/helpers.kh");
        assertEquals(SCRIPTS.resolve("lib/helpers.kh"), resolved);
    }
}
