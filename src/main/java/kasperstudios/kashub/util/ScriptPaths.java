package kasperstudios.kashub.util;

import java.nio.file.Path;

/**
 * Pure path helpers for script storage.
 *
 * <p>Kept free of Minecraft/KHWrapper references so the rules below can be unit tested.
 * Editor tabs carry VFS paths such as {@code ~/ponos.kh}; feeding those straight into
 * {@code SCRIPTS_DIR.resolve(...)} created a literal {@code ~} directory inside the
 * scripts folder, so saved files never appeared in the script list.
 */
public final class ScriptPaths {

    private ScriptPaths() {
    }

    /**
     * Strips the virtual home prefix ({@code ~/} or {@code ~}) and any leading slashes.
     *
     * @param name raw script name, possibly a VFS path like {@code ~/ponos.kh}
     * @return the bare file name, or {@code null} when {@code name} is {@code null}
     */
    public static String stripHomePrefix(String name) {
        if (name == null) return null;
        String stripped = name;
        if (stripped.startsWith("~/")) {
            stripped = stripped.substring(2);
        } else if (stripped.startsWith("~")) {
            stripped = stripped.substring(1);
        }
        while (stripped.startsWith("/")) {
            stripped = stripped.substring(1);
        }
        return stripped;
    }

    /**
     * Resolves a script name against the scripts directory without leaving it.
     *
     * @param scriptsDir the scripts root
     * @param name       raw or {@code ~}-prefixed script name
     * @return the resolved path, or {@code null} when the name is empty or escapes the root
     */
    public static Path resolveInside(Path scriptsDir, String name) {
        String filename = stripHomePrefix(name);
        if (filename == null || filename.isBlank()) return null;
        Path root = scriptsDir.toAbsolutePath().normalize();
        Path resolved = root.resolve(filename).normalize();
        return resolved.startsWith(root) ? resolved : null;
    }
}
