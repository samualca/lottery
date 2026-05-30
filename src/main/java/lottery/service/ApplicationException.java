package lottery.service;

public final class ApplicationException extends RuntimeException {
    private final int statusCode;

    public ApplicationException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public ApplicationException(int statusCode, String message, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
    }

    public int statusCode() {
        return statusCode;
    }
}
