package kasperstudios.kashub.core.events;

import kasperstudios.kashub.core.Context;
import kasperstudios.kashub.core.Value;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import kasperstudios.kashub.core.Interpreter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class EventManager {
    private static final String EVENT_ON_TICK = "onTick";
    private static final String EVENT_ON_DAMAGE = "onDamage";
    private static final String EVENT_ON_HEAL = "onHeal";
    private static final String EVENT_ON_HUNGER = "onHunger";
    private static final String EVENT_ON_DEATH = "onDeath";
    private static final String EVENT_ON_RESPAWN = "onRespawn";
    private static final String EVENT_ON_JUMP = "onJump";
    private static final String EVENT_ON_SNEAK = "onSneak";
    private static final String EVENT_ON_SPRINT = "onSprint";

    private static EventManager instance;

    private final Map<String, List<EventHandler>> handlers = new ConcurrentHashMap<>();

    /**
     * Registrations per event. A single event may be handled by several scripts (a player script
     * plus a modpack/global hook), so this is a list rather than a single slot: the old
     * {@code Map<String, String>} silently let the second registration overwrite the first.
     */
    private final Map<String, List<Registration>> registrations = new ConcurrentHashMap<>();

    /** One script registered for an event, identified by its owner so it can be removed alone. */
    private record Registration(String owner, String code) {
    }

    private static final Set<String> IMPLEMENTED_EVENTS = Set.of(
            EVENT_ON_TICK,
            EVENT_ON_DAMAGE,
            EVENT_ON_HEAL,
            EVENT_ON_HUNGER,
            EVENT_ON_DEATH,
            EVENT_ON_RESPAWN,
            // Fired from mixins: ChatMixin, InteractionMixin, PlayerListMixin.
            "onChat",
            "onBlockBreak",
            "onBlockPlace",
            "onAttack",
            "onPlayerJoin",
            "onPlayerLeave",
            // Movement edges come from EventManager's own tick, item use from InteractionMixin,
            // inventory from the container packets in PlayerListMixin.
            "onJump",
            "onSneak",
            "onSprint",
            "onItemUse",
            "onInventoryChange");

    /**
     * Events that are declared and can be registered, but nothing fires them yet.
     * <p>
     * Registration warns about these so a script cannot look like it is running when it is not.
     * Empty now that every advertised event has a real fire site; kept so that re-adding a
     * declaration without a hook is one line here instead of silently lying to scripts.
     */
    private static final Set<String> WIP_EVENTS = Set.of();

    private float lastHealth = 20.0f;
    private int lastFood = 20;
    private int tickCounter = 0;
    private boolean wasDying = false;
    private boolean wasAirborne = false;
    private boolean wasSneaking = false;
    private boolean wasSprinting = false;

    private EventManager() {
        initializeDefaultEvents();
    }

    public static EventManager getInstance() {
        if (instance == null) {
            instance = new EventManager();
        }
        return instance;
    }

    private void initializeDefaultEvents() {

        handlers.put(EVENT_ON_TICK, new ArrayList<>());
        handlers.put(EVENT_ON_DAMAGE, new ArrayList<>());
        handlers.put(EVENT_ON_HEAL, new ArrayList<>());
        handlers.put(EVENT_ON_HUNGER, new ArrayList<>());
        handlers.put("onChat", new ArrayList<>());
        handlers.put(EVENT_ON_DEATH, new ArrayList<>());
        handlers.put("onRespawn", new ArrayList<>());
        handlers.put("onJump", new ArrayList<>());
        handlers.put("onSneak", new ArrayList<>());
        handlers.put("onSprint", new ArrayList<>());
        handlers.put("onAttack", new ArrayList<>());
        handlers.put("onBlockBreak", new ArrayList<>());
        handlers.put("onBlockPlace", new ArrayList<>());
        handlers.put("onItemUse", new ArrayList<>());
        handlers.put("onInventoryChange", new ArrayList<>());
    }

    public void registerEventScript(String eventName, String scriptCode) {
        registerEventScript(eventName, scriptCode, null);
    }

    /**
     * v0.9.0: Register event with owner tracking for proper isolation
     */
    public void registerEventScript(String eventName, String scriptCode, String ownerScriptName) {
        // Check if event is known
        if (!IMPLEMENTED_EVENTS.contains(eventName) && !WIP_EVENTS.contains(eventName)) {
            kasperstudios.kashub.util.ScriptLogger.getInstance().warn(
                    "Unknown event '" + eventName + "'. Available events: " +
                            String.join(", ", getAvailableEvents()));
            return;
        }

        if (WIP_EVENTS.contains(eventName)) {
            kasperstudios.kashub.util.ScriptLogger.getInstance().warn(
                    "Event '" + eventName + "' is declared but not yet implemented (WIP).");
            kasperstudios.kashub.util.ScriptLogger.getInstance().warn(
                    "The script will be registered but may not trigger until the event is implemented.");
        }

        String owner = (ownerScriptName != null) ? ownerScriptName : "anonymous";
        List<Registration> list = registrations.computeIfAbsent(eventName, k -> new CopyOnWriteArrayList<>());
        // Re-registering the same owner replaces its entry instead of stacking duplicates on reload.
        list.removeIf(r -> r.owner().equals(owner));
        list.add(new Registration(owner, scriptCode));
        kasperstudios.kashub.util.ScriptLogger.getInstance().debug(
                "EventManager: Registered script for " + eventName +
                        " (owner: " + owner + "), registrations: " + list.size());
    }

    /** Removes every script registered for this event. */
    public void unregisterEventScript(String eventName) {
        registrations.remove(eventName);
    }

    /**
     * Removes only the registration owned by {@code owner}, leaving other scripts on the same event
     * untouched. Used by script stop/reload and by {@code GlobalEventHooks.unregisterHook} — passing
     * the event name alone used to wipe every other script's handler for that event.
     */
    public void unregisterEventScript(String eventName, String owner) {
        List<Registration> list = registrations.get(eventName);
        if (list == null) return;
        list.removeIf(r -> r.owner().equals(owner));
        if (list.isEmpty()) registrations.remove(eventName);
    }

    /**
     * Removes every registration owned by {@code owner} across all events. Task.stop() calls this so
     * a stopped script stops reacting; before it existed, stopping a task left its handlers live.
     */
    public int unregisterByOwner(String owner) {
        int removed = 0;
        for (Map.Entry<String, List<Registration>> entry : registrations.entrySet()) {
            List<Registration> list = entry.getValue();
            int before = list.size();
            list.removeIf(r -> r.owner().equals(owner));
            removed += before - list.size();
        }
        registrations.entrySet().removeIf(e -> e.getValue().isEmpty());
        if (removed > 0) {
            kasperstudios.kashub.util.ScriptLogger.getInstance().debug(
                    "EventManager: unregistered " + removed + " handler(s) for " + owner);
        }
        return removed;
    }

    public void registerHandler(String eventName, EventHandler handler) {
        handlers.computeIfAbsent(eventName, k -> new ArrayList<>()).add(handler);
    }

    public void unregisterHandler(String eventName, EventHandler handler) {
        List<EventHandler> eventHandlers = handlers.get(eventName);
        if (eventHandlers != null) {
            eventHandlers.remove(handler);
        }
    }

    public void fireEvent(String eventName, Map<String, Object> data) {
        // Fire to registered handlers
        List<EventHandler> eventHandlers = handlers.get(eventName);
        if (eventHandlers != null) {
            for (EventHandler handler : eventHandlers) {
                try {
                    handler.handle(data);
                } catch (Exception e) {
                    kasperstudios.kashub.util.ScriptLogger.getInstance().error(
                            "Error in event handler for " + eventName + ": " + e.getMessage());
                }
            }
        }

        List<Registration> list = registrations.get(eventName);
        if (list == null || list.isEmpty()) {
            if (eventName.equals(EVENT_ON_TICK)) {
                kasperstudios.kashub.util.ScriptLogger.getInstance().debug(
                        "EventManager: onTick fired but no script registered");
            }
            return;
        }

        for (Registration registration : list) {
            String script = registration.code();
            if (script == null || script.isEmpty()) continue;
            try {
                // Each registration gets its own context so one script's variables cannot leak into
                // another script handling the same event.
                Context eventContext = new Context();
                eventContext.setVariable("EVENT_OWNER", Value.of(registration.owner()));

                for (Map.Entry<String, Object> entry : data.entrySet()) {
                    eventContext.setVariable("event_" + entry.getKey(),
                            Value.of(String.valueOf(entry.getValue())));
                }

                List<String> lines = Arrays.asList(script.split("\\r?\\n"));
                Interpreter.executeBlock(lines, eventContext);

            } catch (Exception e) {
                kasperstudios.kashub.util.ScriptLogger.getInstance().error(
                        "Error executing event script for " + eventName +
                                " (owner: " + registration.owner() + "): " + e.getMessage());
            }
        }
    }

    public void tick() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;

        if (player == null)
            return;

        tickCounter++;

        if (tickCounter % 20 == 0) {
            Map<String, Object> tickData = new HashMap<>();
            tickData.put("tick", tickCounter);
            tickData.put("time", System.currentTimeMillis());
            kasperstudios.kashub.util.ScriptLogger.getInstance().debug(
                    "EventManager.tick(): Firing onTick event, registrations: "
                            + registrations.values().stream().mapToInt(List::size).sum());
            fireEvent(EVENT_ON_TICK, tickData);
        }

        float currentHealth = player.getHealth();
        if (currentHealth < lastHealth) {
            Map<String, Object> damageData = new HashMap<>();
            damageData.put("damage", lastHealth - currentHealth);
            damageData.put("health", currentHealth);
            damageData.put("maxHealth", player.getMaxHealth());
            fireEvent(EVENT_ON_DAMAGE, damageData);
        } else if (currentHealth > lastHealth) {
            Map<String, Object> healData = new HashMap<>();
            healData.put("healed", currentHealth - lastHealth);
            healData.put("health", currentHealth);
            healData.put("maxHealth", player.getMaxHealth());
            fireEvent(EVENT_ON_HEAL, healData);
        }
        lastHealth = currentHealth;

        int currentFood = player.getFoodData().getFoodLevel();
        if (currentFood != lastFood) {
            Map<String, Object> hungerData = new HashMap<>();
            hungerData.put("food", currentFood);
            hungerData.put("previousFood", lastFood);
            hungerData.put("saturation", player.getFoodData().getSaturationLevel());
            fireEvent(EVENT_ON_HUNGER, hungerData);
        }
        lastFood = currentFood;

        // Movement edges. These are read off the player state every tick rather than hooked, so they
        // stay in one place with the other player-state events.
        //
        // Jump is detected from the ground transition plus upward velocity, not from the input bit:
        // player.jump() calls jumpFromGround() and never touches input.jumping, so an input-only
        // check reported nothing for scripted jumps. 0.3 is above any step-up or swim velocity and
        // below the 0.42 a real jump starts with.
        boolean airborne = !player.onGround();
        boolean rising = player.getDeltaMovement().y > 0.3;
        if (airborne && rising && !wasAirborne) {
            Map<String, Object> jumpData = new HashMap<>();
            jumpData.put("position_x", player.getX());
            jumpData.put("position_y", player.getY());
            jumpData.put("position_z", player.getZ());
            jumpData.put("onGround", false);
            fireEvent(EVENT_ON_JUMP, jumpData);
        }
        wasAirborne = airborne;

        // isShiftKeyDown reads the physical key, input.shiftKeyDown is what player.input(...) sets.
        // Checking both means a scripted sneak is reported the same as a real one.
        boolean sneaking = player.isShiftKeyDown() || player.input.shiftKeyDown;
        if (sneaking != wasSneaking) {
            Map<String, Object> sneakData = new HashMap<>();
            sneakData.put("sneaking", sneaking);
            sneakData.put("position_x", player.getX());
            sneakData.put("position_y", player.getY());
            sneakData.put("position_z", player.getZ());
            fireEvent(EVENT_ON_SNEAK, sneakData);
        }
        wasSneaking = sneaking;

        boolean sprinting = player.isSprinting();
        if (sprinting != wasSprinting) {
            Map<String, Object> sprintData = new HashMap<>();
            sprintData.put("sprinting", sprinting);
            sprintData.put("position_x", player.getX());
            sprintData.put("position_y", player.getY());
            sprintData.put("position_z", player.getZ());
            fireEvent(EVENT_ON_SPRINT, sprintData);
        }
        wasSprinting = sprinting;

        // Edge-triggered: the player stays "dead" for several ticks, so firing on the raw boolean
        // ran onDeath every tick of the death screen instead of once per death.
        boolean dyingNow = player.isDeadOrDying();
        if (dyingNow && !wasDying) {
            Map<String, Object> deathData = new HashMap<>();
            deathData.put("position_x", player.getX());
            deathData.put("position_y", player.getY());
            deathData.put("position_z", player.getZ());
            fireEvent(EVENT_ON_DEATH, deathData);
        } else if (!dyingNow && wasDying) {
            // onRespawn was declared, listed as available and had a handler list, but nothing ever
            // fired it, so an `onEvent onRespawn` script could never run. The transition out of
            // the dying state is the only observable respawn signal the client gets.
            Map<String, Object> respawnData = new HashMap<>();
            respawnData.put("position_x", player.getX());
            respawnData.put("position_y", player.getY());
            respawnData.put("position_z", player.getZ());
            respawnData.put("health", player.getHealth());
            fireEvent(EVENT_ON_RESPAWN, respawnData);

            // Health/food jump from 0 back to full on respawn, which used to be reported as a
            // bogus onHeal/onHunger for a tick that never happened in gameplay terms.
            lastHealth = currentHealth;
            lastFood = player.getFoodData().getFoodLevel();
        }
        wasDying = dyingNow;
    }

    public void clear() {
        kasperstudios.kashub.util.ScriptLogger.getInstance().debug(
                "EventManager: Clearing all events (had " + registrations.size() + " event types)");
        for (List<EventHandler> handlerList : handlers.values()) {
            handlerList.clear();
        }
        registrations.clear();
    }

    /** True when at least one script is registered for the event. */
    public boolean hasRegistrations(String eventName) {
        List<Registration> list = registrations.get(eventName);
        return list != null && !list.isEmpty();
    }

    /**
     * True when any event still has a registration owned by {@code owner}. TaskManager uses this to
     * decide that a finished task is worth keeping: an onEvent subscription's whole purpose is its
     * registrations, so evicting it would leave a live handler with no way to stop it.
     */
    public boolean hasRegistrationsForOwner(String owner) {
        for (List<Registration> list : registrations.values()) {
            for (Registration r : list) {
                if (r.owner().equals(owner)) return true;
            }
        }
        return false;
    }

    /** How many scripts currently handle the event; used by tests and diagnostics. */
    public int getRegistrationCount(String eventName) {
        List<Registration> list = registrations.get(eventName);
        return list == null ? 0 : list.size();
    }

    public Set<String> getAvailableEvents() {
        Set<String> allEvents = new java.util.HashSet<>();
        allEvents.addAll(IMPLEMENTED_EVENTS);
        allEvents.addAll(WIP_EVENTS);
        return allEvents;
    }

    public Set<String> getImplementedEvents() {
        return new java.util.HashSet<>(IMPLEMENTED_EVENTS);
    }

    public boolean isEventImplemented(String eventName) {
        return IMPLEMENTED_EVENTS.contains(eventName);
    }

    @FunctionalInterface
    public interface EventHandler {
        void handle(Map<String, Object> data);
    }
}
