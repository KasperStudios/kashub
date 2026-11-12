package kasperstudios.kashub.api.server;

import kasperstudios.kashub.core.events.EventManager;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The validator used to accept any syntactically shaped event name, so a script subscribing to
 * {@code onNonsense} was reported as valid and then silently never fired. These tests pin the
 * name check to the live registry so the two cannot drift apart again.
 */
class ValidateEndpointTest {

    private boolean hasErrorMentioning(String code, String needle) {
        List<ValidateEndpoint.ValidationError> errors = ValidateEndpoint.validate(code);
        return errors.stream()
                .anyMatch(e -> "error".equals(e.severity) && e.message.contains(needle));
    }

    @Test
    void unknownEventIsAnError() {
        assertTrue(hasErrorMentioning("onEvent onNonsense {\n  System.print(\"x\")\n}",
                        "onNonsense"),
                "a subscription to an event nothing fires must not validate clean");
    }

    @Test
    void everyAdvertisedEventValidatesClean() {
        for (String event : EventManager.getInstance().getAvailableEvents()) {
            String code = "onEvent " + event + " {\n  System.print(\"x\")\n}";
            List<ValidateEndpoint.ValidationError> errors = ValidateEndpoint.validate(code);
            assertTrue(errors.stream().noneMatch(e -> "error".equals(e.severity)),
                    "advertised event " + event + " was rejected: " + errors);
        }
    }

    @Test
    void unclosedBraceIsStillAnError() {
        assertTrue(hasErrorMentioning("while true {\n  System.print(\"x\")", "Unclosed brace"));
    }
}
