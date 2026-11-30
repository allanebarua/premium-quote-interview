package ke.apa.api.common;

/** Base for requests that clash with current state (duplicates, invalid transitions); maps to 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
