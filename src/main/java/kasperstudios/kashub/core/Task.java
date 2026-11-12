package kasperstudios.kashub.core;

import kasperstudios.kashub.api.NavigationAPI;
import kasperstudios.kashub.util.ScriptLogger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

public class Task {
    private static final Logger LOGGER = LoggerFactory.getLogger(Task.class);
    private final int id;
    private final String name;
    private final String code;
    private final Set<String> tags;
    private long startTime;
    private final Type type;

    private State state;
    private long lastTickTime;
    private long endTime = 0L;
    private String lastError;
    private int priority;
    private int executedCommands;

    private final Context context;
    private Thread thread;
    private final AtomicBoolean isStopped = new AtomicBoolean(false);

    /**
     * The task whose script is currently executing on this thread.
     * <p>
     * {@link #pause()} used to flip a field that nothing ever read, so a paused {@code while} loop
     * kept printing at full speed and the API still said "paused". The interpreter and the loop
     * commands call {@link #awaitIfPaused()} to actually block here.
     */
    private static final ThreadLocal<Task> CURRENT = new ThreadLocal<>();

    /** The task executing on this thread, or null when nothing is running. */
    public static Task getCurrent() {
        return CURRENT.get();
    }

    /** Test seam: register a task as the current one on this thread. */
    static void setCurrentForTest(Task task) {
        CURRENT.set(task);
    }

    /**
     * Blocks the calling script thread for as long as the running task is paused.
     * <p>
     * Polls instead of using a monitor so that Stop, which can arrive from the API thread, is
     * honoured while paused — a paused script must still be killable.
     */
    public static void awaitIfPaused() {
        Task task = CURRENT.get();
        if (task == null) return;
        while (task.state == State.PAUSED && !task.isStopped.get()) {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    public Task(int id, String name, String code, Set<String> tags, Type type, ExecutionOrigin origin, List<String> args, boolean sudo, boolean su) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.tags = tags != null ? new HashSet<>(tags) : new HashSet<>();
        this.type = type;
        this.startTime = System.currentTimeMillis();
        this.lastTickTime = startTime;
        this.state = State.RUNNING;
        this.priority = 0;
        this.executedCommands = 0;

        this.context = new Context();
        this.context.setOrigin(origin != null ? origin : ExecutionOrigin.USER);
        this.context.setSudo(sudo);
        this.context.setSu(su);
        this.context.setVariable("SCRIPT_NAME", Value.of(name));
        // Stable per-task identity: OnEventCommand uses this as the registration owner, so a script
        // that registers the same event twice replaces its own handler instead of stacking one more
        // copy every time it runs. Without it the owner was identityHashCode(ctx), which differs on
        // every start and made old handlers impossible to remove.
        this.context.setVariable("EVENT_OWNER", Value.of("task:" + id));
        this.context.setVariable("SCRIPT_PATH", Value.of(name + ".kh"));
        
        // Pass arguments to the script
        List<Value> argValues = new ArrayList<>();
        if (args != null) {
            for (String arg : args) argValues.add(Value.of(arg));
        }
        this.context.setVariable("args", Value.of(argValues));
    }

    public void setVariable(String name, String value) {
        context.setVariable(name, Value.of(value));
    }

    public void tick() {
        if (state == State.RUNNING) {
            lastTickTime = System.currentTimeMillis();

            if (thread != null && !thread.isAlive()) {
                if (state != State.ERROR && state != State.STOPPED) {
                    markFinished();
                    state = State.STOPPED;
                    ScriptLogger.getInstance().info("Task " + id + " (" + name + ") finished execution");
                }
            }
        }
    }

    public void start() {
        if (thread != null && thread.isAlive()) {
            return;
        }

        isStopped.set(false);
        state = State.RUNNING;
        lastError = null;
        executedCommands = 0;
        // A restart starts a new lifetime: reset the clock and unfreeze the uptime.
        startTime = System.currentTimeMillis();
        lastTickTime = startTime;
        endTime = 0L;

        thread = new Thread(this::execute, "Kashub-Task-" + id);
        thread.setDaemon(true);
        thread.start();

        ScriptLogger.getInstance().info("Task " + id + " (" + name + ") started in background thread");
        broadcastStateChange();
    }

    private void broadcastStateChange() {
        try {
            kasperstudios.kashub.api.server.KashubAPIServer.broadcast(
                new kasperstudios.kashub.api.server.events.TaskStateChangeEvent(
                    id, name, state.name().toLowerCase(), System.currentTimeMillis()
                )
            );
        } catch (Throwable ignored) {}
    }

    private void execute() {
        CURRENT.set(this);
        try {
            List<String> lines = Arrays.asList(code.split("\n"));
            Interpreter.executeBlock(lines, context);

            if (!isStopped.get()) {
                markFinished();
                state = State.STOPPED;
                broadcastStateChange();
            }
        } catch (Exception e) {
            markFinished();
            state = State.ERROR;
            lastError = e.getMessage();
            ScriptLogger.getInstance().error("Task " + id + " (" + name + ") error: " + e.getMessage());
            LOGGER.error("Task {} ({}) execution error", id, name, e);
            broadcastStateChange();
            try {
                kasperstudios.kashub.api.server.KashubAPIServer.broadcast(
                    new kasperstudios.kashub.api.server.events.ScriptErrorEvent(
                        id, e.getMessage(), 0, System.currentTimeMillis()
                    )
                );
            } catch (Throwable ignored) {}
        } finally {
            CURRENT.remove();
        }
    }

    public void pause() {
        if (state == State.RUNNING) {
            state = State.PAUSED;
            ScriptLogger.getInstance().info("Task " + id + " (" + name + ") paused");
            broadcastStateChange();
        }
    }

    public void resume() {
        if (state == State.PAUSED) {
            state = State.RUNNING;
            ScriptLogger.getInstance().info("Task " + id + " (" + name + ") resumed");
            broadcastStateChange();
        }
    }

    public void stop() {
        isStopped.set(true);
        markFinished();
        state = State.STOPPED;
        broadcastStateChange();

        if (thread != null && thread.isAlive()) {
            thread.interrupt();
        }

        context.stop();

        // A stopped script must stop reacting to events; leaving its registrations behind meant a
        // 'stopped' handler kept printing on every tick, and restarting the script added a second
        // live copy. Note this only runs on an explicit stop: a script that simply finishes goes
        // through markFinished() instead, so an onEvent subscription's handlers survive normally.
        kasperstudios.kashub.core.events.EventManager.getInstance().unregisterByOwner("task:" + id);

        // Clean up navigation and player input
        NavigationAPI.getInstance().stopMovement();
        kasperstudios.kashub.services.PathfindingService.getInstance().stop();
        
        // Clear player input and keys on main thread
        Minecraft client = Minecraft.getInstance();
        if (client != null) {
            client.execute(() -> {
                LocalPlayer player = client.player;
                if (player != null && player.input != null) {
                    player.input.forwardImpulse = 0;
                    player.input.leftImpulse = 0;
                    player.input.up = false;
                    player.input.down = false;
                    player.input.left = false;
                    player.input.right = false;
                    player.input.jumping = false;
                    player.input.shiftKeyDown = false;
                }
                
                // Also clear key bindings
                client.options.keyUp.setDown(false);
                client.options.keyDown.setDown(false);
                client.options.keyLeft.setDown(false);
                client.options.keyRight.setDown(false);
                client.options.keyJump.setDown(false);
                client.options.keyShift.setDown(false);
            });
        }

        ScriptLogger.getInstance().info("Task " + id + " (" + name + ") stopped");
    }

    public void restart() {
        stop();
        start();
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCode() {
        return code;
    }

    public Set<String> getTags() {
        return Collections.unmodifiableSet(tags);
    }

    public State getState() {
        return state;
    }

    public long getStartTime() {
        return startTime;
    }

    public long getLastTickTime() {
        return lastTickTime;
    }

    public String getLastError() {
        return lastError;
    }

    public int getPriority() {
        return priority;
    }

    public int getCurrentLine() {
        return context.getCurrentLine();
    }

    public int getExecutedCommands() {
        return executedCommands;
    }

    public boolean isProcessing() {
        return thread != null && thread.isAlive();
    }

    public Type getType() {
        return type;
    }

    public long getUptime() {
        // Frozen once the task leaves the RUNNING/PAUSED state, otherwise the timer
        // keeps counting forever for terminated processes.
        long reference = (endTime > 0L) ? endTime : System.currentTimeMillis();
        return Math.max(0L, reference - startTime);
    }

    /**
     * Freezes the uptime counter. Must be called whenever the task terminates
     * (natural finish, explicit stop, error) so the UI reports a final duration.
     */
    private void markFinished() {
        if (endTime == 0L) {
            endTime = System.currentTimeMillis();
        }
    }

    /**
     * @return true once the task has terminated and no longer runs.
     */
    public boolean isFinished() {
        return state == State.STOPPED || state == State.ERROR;
    }

    public String getUptimeFormatted() {
        long uptime = getUptime();
        long seconds = (uptime / 1000) % 60;
        long minutes = (uptime / (1000 * 60)) % 60;
        long hours = uptime / (1000 * 60 * 60);

        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%d:%02d", minutes, seconds);
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public void addTag(String tag) {
        tags.add(tag);
    }

    public void removeTag(String tag) {
        tags.remove(tag);
    }

    public boolean hasTag(String tag) {
        return tags.contains(tag);
    }

    public Map<String, String> getVariables() {
        Map<String, String> vars = new HashMap<>();
        context.getLocalVariables().forEach((k, v) -> vars.put(k, v.asString()));
        return vars;
    }

    public Context getContext() {
        return context;
    }
}
