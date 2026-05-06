package pl.lingrochat.core.exception;

/**
 * Wyjątek rzucany gdy nieprawidłowy klucz API
 */
public class InvalidApiKeyException extends RuntimeException {

    public InvalidApiKeyException(String message) {
        super(message);
    }
}
