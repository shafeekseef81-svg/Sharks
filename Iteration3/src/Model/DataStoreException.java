package Model;

/**
 * The game's data file could not be read or written (T3-01). Unchecked, so the screens can catch it in one
 * place and fall back to the built-in questions with a message instead of stopping (NFR-11).
 */
public class DataStoreException extends RuntimeException {

    public DataStoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
