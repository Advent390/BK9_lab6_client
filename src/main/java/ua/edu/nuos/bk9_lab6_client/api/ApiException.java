package ua.edu.nuos.bk9_lab6_client.api;

/** Помилка під час звернення до сервера. status = 0, якщо до сервера не вдалося достукатись. */
public class ApiException extends RuntimeException {

    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
