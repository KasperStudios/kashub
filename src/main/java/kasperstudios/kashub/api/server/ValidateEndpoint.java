package kasperstudios.kashub.api.server;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import kasperstudios.kashub.Kashub;
import kasperstudios.kashub.core.Registry;
import kasperstudios.kashub.core.events.EventManager;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ValidateEndpoint {

    private static final Pattern LET_PATTERN = Pattern.compile("^\\s*let\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*(.+)$");
    private static final Pattern CONST_PATTERN = Pattern.compile("^\\s*const\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*(.+)$");
    private static final Pattern IF_PATTERN = Pattern.compile("^\\s*if\\s+.+\\s*\\{\\s*$|^\\s*if\\s*\\(.+\\)\\s*\\{?\\s*$");
    private static final Pattern WHILE_PATTERN = Pattern.compile("^\\s*while\\s+.+\\s*\\{\\s*$|^\\s*while\\s*\\(.+\\)\\s*\\{?\\s*$");
    private static final Pattern FOR_PATTERN = Pattern.compile("^\\s*for\\s*\\(.+\\)\\s*\\{?\\s*$");
    private static final Pattern LOOP_PATTERN = Pattern.compile("^\\s*loop(?:\\s+\\d+)?\\s*\\{?\\s*$");
    private static final Pattern FUNCTION_PATTERN = Pattern.compile("^\\s*(?:fn|function)\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\(.*\\)\\s*\\{?\\s*$");
    private static final Pattern ELSE_PATTERN = Pattern.compile("^\\s*\\}?\\s*else\\s*\\{?\\s*$");
    private static final Pattern ELSE_IF_PATTERN = Pattern.compile("^\\s*\\}?\\s*else\\s+if\\s+.+\\s*\\{\\s*$");
    private static final Pattern CLOSE_BRACE = Pattern.compile("^\\s*\\}\\s*$");
    private static final Pattern EVENT_PATTERN = Pattern.compile("^\\s*onEvent\\s+[A-Za-z_][A-Za-z0-9_]*\\s*\\{?\\s*$");
    private static final Pattern EVENT_NAME = Pattern.compile("^\\s*onEvent\\s+([A-Za-z_][A-Za-z0-9_]*)");
    private static final Pattern COMMENT_PATTERN = Pattern.compile("^\\s*//.*$");
    private static final Pattern BLOCK_COMMENT_START = Pattern.compile("/\\*");
    private static final Pattern BLOCK_COMMENT_END = Pattern.compile("\\*/");
    
    // Known object names from V2 API
    /**
     * Objects the interpreter injects into every root context. Keep this in sync with
     * {@code Interpreter.execute}: anything missing here is reported as "Unknown object", which
     * made the validator reject perfectly valid scripts (e.g. {@code System.print}).
     */
    private static final Set<String> KNOWN_OBJECTS = new HashSet<>(Arrays.asList(
        "player", "inventory", "world", "scanner", "vision", "game",
        "system", "terminal", "vfs", "math", "tag"
    ));

    /** Global functions injected by {@code Interpreter.execute}. */
    private static final Set<String> KNOWN_FUNCTIONS = new HashSet<>(Arrays.asList(
        "print", "chat", "wait", "time", "random"
    ));

    public static void handle(HttpExchange exchange, Gson gson) {
        try {
            String body = KashubAPIServer.readRequestBody(exchange);
            Map<String, Object> request = gson.fromJson(body, Map.class);
            String code = (String) request.get("code");

            if (code == null || code.isEmpty()) {
                KashubAPIServer.sendResponse(exchange, 400, "{\"error\":\"No code provided\"}");
                return;
            }

            List<ValidationError> errors = validate(code);

            Map<String, Object> response = new HashMap<>();
            response.put("valid", errors.isEmpty());
            response.put("errors", errors);
            response.put("errorCount", errors.stream().filter(e -> "error".equals(e.severity)).count());
            response.put("warningCount", errors.stream().filter(e -> "warning".equals(e.severity)).count());

            String json = gson.toJson(response);
            KashubAPIServer.sendResponse(exchange, 200, json);

        } catch (Exception e) {
            Kashub.LOGGER.error("Error in validate endpoint", e);
            KashubAPIServer.sendResponse(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    public static List<ValidationError> validate(String code) {
        List<ValidationError> errors = new ArrayList<>();
        String[] lines = code.split("\\r?\\n");

        int braceDepth = 0;
        boolean inBlockComment = false;
        Set<String> declaredVariables = new HashSet<>();
        Set<String> declaredFunctions = new HashSet<>();

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.trim();
            int lineNum = i + 1;

            if (inBlockComment) {
                if (BLOCK_COMMENT_END.matcher(line).find()) {
                    inBlockComment = false;
                }
                continue;
            }

            if (BLOCK_COMMENT_START.matcher(line).find()) {
                if (!BLOCK_COMMENT_END.matcher(line).find()) {
                    inBlockComment = true;
                }
                continue;
            }

            if (trimmed.isEmpty() || COMMENT_PATTERN.matcher(trimmed).matches()) {
                continue;
            }

            int openBraces = countChar(line, '{');
            int closeBraces = countChar(line, '}');
            braceDepth += openBraces - closeBraces;

            if (braceDepth < 0) {
                errors.add(new ValidationError(lineNum, 0, "Unexpected closing brace", "error"));
                braceDepth = 0;
            }

            Matcher letMatcher = LET_PATTERN.matcher(trimmed);
            Matcher constMatcher = CONST_PATTERN.matcher(trimmed);

            if (letMatcher.matches()) {
                String varName = letMatcher.group(1);
                if (declaredVariables.contains(varName)) {
                    errors.add(new ValidationError(lineNum, 0, "Variable '" + varName + "' already declared", "warning"));
                }
                declaredVariables.add(varName);
                continue;
            }

            if (constMatcher.matches()) {
                String varName = constMatcher.group(1);
                if (declaredVariables.contains(varName)) {
                    errors.add(new ValidationError(lineNum, 0, "Constant '" + varName + "' already declared", "error"));
                }
                declaredVariables.add(varName);
                continue;
            }

            Matcher funcMatcher = FUNCTION_PATTERN.matcher(trimmed);
            if (funcMatcher.matches()) {
                String funcName = funcMatcher.group(1);
                if (declaredFunctions.contains(funcName)) {
                    errors.add(new ValidationError(lineNum, 0, "Function '" + funcName + "' already declared", "error"));
                }
                declaredFunctions.add(funcName);
                continue;
            }

            if (EVENT_PATTERN.matcher(trimmed).matches()) {
                // The regex only proves the shape. An unknown name registers fine and then never
                // fires, which is the exact silent failure the event system was fixed to stop
                // advertising — so report it here instead of saying "valid".
                java.util.regex.Matcher ev = EVENT_NAME.matcher(trimmed);
                if (ev.find()) {
                    String name = ev.group(1);
                    if (!EventManager.getInstance().getAvailableEvents().contains(name)) {
                        errors.add(new ValidationError(lineNum, 0,
                                "Unknown event '" + name + "'", "error"));
                    }
                }
                continue;
            }

            if (IF_PATTERN.matcher(trimmed).matches() ||
                WHILE_PATTERN.matcher(trimmed).matches() ||
                FOR_PATTERN.matcher(trimmed).matches() ||
                LOOP_PATTERN.matcher(trimmed).matches() ||
                ELSE_PATTERN.matcher(trimmed).matches() ||
                ELSE_IF_PATTERN.matcher(trimmed).matches() ||
                CLOSE_BRACE.matcher(trimmed).matches()) {
                continue;
            }

            // Assignment, including compound forms (x += 1, x -= 1, ...) and object writes
            // (player.x = 1). The old pattern only matched a bare "name = ...", so every
            // "x += 1" was reported as "Unknown command: x".
            if (trimmed.matches("^[a-zA-Z_$][a-zA-Z0-9_.]*\\s*(?:[-+*/%])?=\\s*[^=].*$")) {
                continue;
            }

            // Postfix/prefix increment and decrement statements.
            if (trimmed.matches("^(?:[a-zA-Z_$][a-zA-Z0-9_.]*(?:\\+\\+|--)|(?:\\+\\+|--)[a-zA-Z_$][a-zA-Z0-9_.]*)$")) {
                continue;
            }

            String[] parts = trimmed.split("\\s+", 2);
            String commandName = parts[0].toLowerCase();

            if (commandName.equals("break") || commandName.equals("continue") || commandName.equals("return")) {
                continue;
            }

            if (Registry.findMatch(commandName) == null) {

                // Check if it's an object method call (e.g., player.lookAt(...))
                if (trimmed.matches("^[a-zA-Z_][a-zA-Z0-9_]*\\.[a-zA-Z_][a-zA-Z0-9_]*.*$")) {
                    // Extract object name and validate it
                    String objectName = trimmed.split("\\.")[0];
                    if (KNOWN_OBJECTS.contains(objectName.toLowerCase()) || declaredVariables.contains(objectName)) {
                        // Valid object method call, skip validation
                        continue;
                    } else {
                        errors.add(new ValidationError(lineNum, 0, "Unknown object: " + objectName, "warning"));
                        continue;
                    }
                }

                // Check if it's a variable access (e.g., let x = player.getHealth())
                if (trimmed.contains(".") && !trimmed.startsWith(".")) {
                    // Likely an object member access, skip validation
                    continue;
                }

                if (trimmed.matches("^[a-zA-Z_][a-zA-Z0-9_]*\\s*\\(.*\\)\\s*$")) {
                    String funcName = trimmed.split("\\(")[0].trim();
                    if (!declaredFunctions.contains(funcName) && !KNOWN_FUNCTIONS.contains(funcName)) {
                        errors.add(new ValidationError(lineNum, 0, "Unknown function: " + funcName, "warning"));
                    }
                } else {
                    errors.add(new ValidationError(lineNum, 0, "Unknown command: " + commandName, "error"));
                }
            }
        }

        if (braceDepth > 0) {
            errors.add(new ValidationError(lines.length, 0, "Unclosed brace(s): " + braceDepth + " remaining", "error"));
        }

        if (inBlockComment) {
            errors.add(new ValidationError(lines.length, 0, "Unclosed block comment", "error"));
        }

        return errors;
    }

    private static int countChar(String str, char c) {
        int count = 0;
        for (char ch : str.toCharArray()) {
            if (ch == c) count++;
        }
        return count;
    }

    public static class ValidationError {
        public int line;
        public int column;
        public String message;
        public String severity;

        public ValidationError(int line, int column, String message, String severity) {
            this.line = line;
            this.column = column;
            this.message = message;
            this.severity = severity;
        }
    }
}
