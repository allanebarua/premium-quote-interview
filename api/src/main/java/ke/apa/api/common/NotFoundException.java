package ke.apa.api.common;

/** Base for "this resource does not exist" errors; feature exceptions extend it and map to 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
