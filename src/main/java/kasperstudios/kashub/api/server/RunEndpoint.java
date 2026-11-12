package kasperstudios.kashub.api.server;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import kasperstudios.kashub.Kashub;
import kasperstudios.kashub.api.server.events.ScriptOutputEvent;
import kasperstudios.kashub.core.Task;
import kasperstudios.kashub.core.TaskManager;
import net.minecraft.client.Minecraft;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class RunEndpoint {

    private static final String KEY_SUCCESS = "success";
    private static final String KEY_ERROR = "error";

    public static void handle(HttpExchange exchange, Gson gson) {
        try {
            String body = KashubAPIServer.readRequestBody(exchange);
            Map<String, Object> request = gson.fromJson(body, Map.class);

            String code = (String) request.get("code");
            String filename = (String) request.getOrDefault("filename", "vscode_script");

            if (code == null || code.isEmpty()) {
                KashubAPIServer.sendResponse(exchange, 400, "{\"error\":\"No code provided\"}");
                return;
            }

            Minecraft mc = Minecraft.getInstance();
            // An onEvent script only registers a handler; it does not touch the world at start, so
            // it must be allowed before the player exists. Otherwise a script cannot subscribe to
            // onPlayerJoin during the one moment that event matters. Scripts that actually use the
            // player still fail at runtime, which is reported normally.
            boolean eventOnly = code.matches("(?s).*\\bon(Event|Tick|Damage|Heal|Hunger|Death|Respawn|"
                    + "Chat|BlockBreak|BlockPlace|Attack|PlayerJoin|PlayerLeave|Jump|Sneak|Sprint|"
                    + "ItemUse|InventoryChange)\\b.*");
            if (mc.player == null && !eventOnly) {
                Map<String, Object> response = new HashMap<>();
                response.put(KEY_SUCCESS, false);
                response.put(KEY_ERROR, "Player not in world");
                KashubAPIServer.sendResponse(exchange, 400, gson.toJson(response));
                return;
            }

            List<ValidateEndpoint.ValidationError> errors = ValidateEndpoint.validate(code);
            long errorCount = errors.stream().filter(e -> "error".equals(e.severity)).count();

            if (errorCount > 0) {
                Map<String, Object> response = new HashMap<>();
                response.put(KEY_SUCCESS, false);
                response.put(KEY_ERROR, "Script has " + errorCount + " error(s)");
                response.put("errors", errors);
                KashubAPIServer.sendResponse(exchange, 400, gson.toJson(response));
                return;
            }

            CompletableFuture<Task> future = new CompletableFuture<>();

            mc.execute(() -> {
                try {
                    Task task = TaskManager.getInstance().startScript(filename, code);
                    if (task != null) {
                        future.complete(task);

                        KashubAPIServer.broadcast(new ScriptOutputEvent(
                                task.getId(),
                                "Script '" + filename + "' started",
                                "info",
                                System.currentTimeMillis()));
                    } else {
                        future.completeExceptionally(new RuntimeException("Failed to start script"));
                    }
                } catch (Exception e) {
                    future.completeExceptionally(e);
                }
            });

            try {
                Task task = future.get(5, TimeUnit.SECONDS);

                Map<String, Object> response = new HashMap<>();
                response.put(KEY_SUCCESS, true);
                response.put("taskId", task.getId());
                response.put("message", "Script started successfully");
                response.put("state", task.getState().toString());

                KashubAPIServer.sendResponse(exchange, 200, gson.toJson(response));

            } catch (Exception e) {
                Map<String, Object> response = new HashMap<>();
                response.put(KEY_SUCCESS, false);
                response.put(KEY_ERROR, e.getMessage());
                KashubAPIServer.sendResponse(exchange, 500, gson.toJson(response));
            }

        } catch (Exception e) {
            Kashub.LOGGER.error("Error in run endpoint", e);
            KashubAPIServer.sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
}
