package ke.apa.api.common;

import java.util.Map;

/**
 * Validation failures found in code rather than by Bean Validation (cross-field rules, rules that
 * need the clock). Maps to the same 400 problem shape, with {@code errors} keyed by field name.
 */
public class RequestValidationException extends RuntimeException {

    private final Map<String, String> errors;

    public RequestValidationException(Map<String, String> errors) {
        super("Validation failed");
        this.errors = Map.copyOf(errors);
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
