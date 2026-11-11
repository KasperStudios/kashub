package kasperstudios.kashub.core.commands;

import kasperstudios.kashub.core.Command;
import kasperstudios.kashub.core.Context;
import kasperstudios.kashub.core.Metadata;
import kasperstudios.kashub.core.events.EventManager;
import kasperstudios.kashub.util.ScriptLogger;

import java.util.List;
import java.util.regex.Matcher;

/**
 * OnEventCommand - Handles 'onEvent' blocks for the KHScript engine.
 *
 * <p>Usage:
 * <pre>
 * onEvent onTick {
 *     System.print("tick")
 * }
 * </pre>
 *
 * <p>The block body is registered with {@link EventManager} and re-executed whenever the event
 * fires. Registration is keyed by the context's {@code EVENT_OWNER}, so a script reload replaces
 * its own handler without disturbing handlers other scripts registered for the same event.
 *
 * <p>Previously the engine had no way to register events from a script at all: only Java code and
 * modpack hooks could, which silently made every {@code onEvent} block a no-op.
 */
public class OnEventCommand implements Command {

    @Override
    public String getName() {
        return "onEvent";
    }

    @Override
    public String getCategory() {
        return "Events";
    }

    @Override
    public String getRegex() {
        return "^onEvent\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*\\{$";
    }

    @Override
    public Metadata getMetadata() {
        return new Metadata(
                "onEvent",
                "Events",
                getRegex(),
                "onEvent <eventName> { ... }",
                "Registers the enclosed block to run whenever the named event fires. "
                        + "Event data is exposed as event_<field> variables.",
                List.of("eventName"));
    }

    @Override
    public void execute(Context ctx, String line, List<String> blockBody) throws Exception {
        Matcher m = getMatcher(line);
        if (!m.find()) {
            throw new IllegalArgumentException("Malformed onEvent block: " + line);
        }
        String eventName = m.group(1);

        if (blockBody == null || blockBody.isEmpty()) {
            throw new IllegalArgumentException("onEvent " + eventName + " has an empty body");
        }

        EventManager manager = EventManager.getInstance();
        if (!manager.isEventImplemented(eventName)
                && !manager.getAvailableEvents().contains(eventName)) {
            throw new IllegalArgumentException("Unknown event '" + eventName + "'. Available: "
                    + String.join(", ", manager.getAvailableEvents()));
        }

        // Owner identifies this script so a reload swaps its handler rather than stacking a new one.
        String owner = ownerOf(ctx);
        String code = String.join("\n", blockBody);
        manager.registerEventScript(eventName, code, owner);

        ScriptLogger.getInstance().debug("onEvent registered '" + eventName + "' for " + owner);
    }

    /** Resolves the registering script's name, falling back to a stable per-context label. */
    private String ownerOf(Context ctx) {
        var owner = ctx.getVariable("EVENT_OWNER");
        if (owner != null && owner != kasperstudios.kashub.core.Value.NULL && !owner.asString().isEmpty()) {
            return owner.asString();
        }
        return "script:" + System.identityHashCode(ctx);
    }
}
