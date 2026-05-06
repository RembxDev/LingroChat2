package pl.lingrochat.core.exception;

/**
 * Wyjątek rzucany gdy zasób nie został znaleziony
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String resource, Long id) {
        super(resource + " o id " + id + " nie zostal znaleziony");
    }
}
