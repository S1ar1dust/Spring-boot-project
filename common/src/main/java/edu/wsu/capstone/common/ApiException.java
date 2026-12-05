package edu.wsu.capstone.common;

/** Application exception carrying an HTTP status. */
public class ApiException extends RuntimeException {
    private final int status;
    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }
    public int status() { return status; }
}
