package controller;

public class ActionResult<T> {
    private final boolean success;
    private final String message;
    private final T payload;

    protected ActionResult(boolean success, String message, T payload) {
        this.success = success;
        this.message = message;
        this.payload = payload;
    }

    public static <T> ActionResult<T> success(String message, T payload) {
        return new ActionResult<>(true, message, payload);
    }

    public static <T> ActionResult<T> failure(String message) {
        return new ActionResult<>(false, message, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public T getPayload() {
        return payload;
    }
}
