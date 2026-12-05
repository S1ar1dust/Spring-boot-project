package edu.wsu.capstone.common;

import java.time.Instant;

/** Uniform error body returned by the API. */
public record ErrorResponse(Instant timestamp, int status, String error, String message) {
    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(Instant.now(), status, error, message);
    }
}
