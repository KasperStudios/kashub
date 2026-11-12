package kasperstudios.kashub.core.objects;

import java.util.Collections;
import java.util.Map;

/**
 * Interface for built-in objects to provide dynamic documentation for the Kashub IDE.
 *
 * <p>Everything the in-game Docs dialog shows is derived from these methods: the object list,
 * the per-method entries and the copyable snippets. Markdown files are optional supplementary
 * reading only — they are not the source of truth for what the language actually supports.
 */
public interface Documentable {

    /**
     * @return The variable name of the object in the script (e.g., "player", "world").
     */
    String getObjectName();

    /**
     * @return A brief summary of the object's purpose and capabilities.
     */
    String getObjectDescription();

    /**
     * @return A map where keys are method signatures (e.g., "moveTo(x, y, z)")
     *         and values are descriptions of what the method does.
     */
    Map<String, String> getMethodDescriptions();

    /**
     * Runnable snippets keyed by method signature, used by the per-method COPY button.
     *
     * <p>When a signature has no entry the docs fall back to a generated call built from the
     * signature, so every registered method still has something copyable.
     *
     * @return example snippets keyed by method signature; empty map by default
     */
    default Map<String, String> getMethodExamples() {
        return Collections.emptyMap();
    }
}
