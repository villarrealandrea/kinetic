package com.kinetic.docproc.web;

import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * RFC 7807 {@link ProblemDetail} responses for consistent API errors ({@code application/problem+json}
 * when negotiated).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> handleApi(ApiException ex) {
        return respond(ex.getStatus(), titleFor(ex.getStatus()), ex.getMessage(), "application-error");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex) {
        String detail =
                ex.getBindingResult().getFieldErrors().stream()
                        .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                        .collect(Collectors.joining("; "));
        if (detail.isEmpty()) {
            detail = "Request validation failed.";
        }
        return respond(HttpStatus.BAD_REQUEST, "Validation failed", detail, "validation-failed");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleNotReadable(HttpMessageNotReadableException ex) {
        String detail =
                "Malformed JSON request body. Check syntax (e.g. escape backslashes in Windows paths as \\\\ or use /).";
        Throwable cause = ex.getMostSpecificCause();
        if (cause != null && cause.getMessage() != null && !cause.getMessage().isBlank()) {
            String msg = cause.getMessage();
            if (msg.length() <= 240) {
                detail = detail + " Parser said: " + msg;
            }
        }
        return respond(HttpStatus.BAD_REQUEST, "Invalid JSON", detail, "malformed-json");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArg(IllegalArgumentException ex) {
        return respond(HttpStatus.BAD_REQUEST, "Bad request", ex.getMessage(), "illegal-argument");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String detail = "Invalid parameter '" + ex.getName() + "': " + ex.getMessage();
        return respond(HttpStatus.BAD_REQUEST, "Invalid parameter", detail, "type-mismatch");
    }

    private static String titleFor(HttpStatus status) {
        return status.getReasonPhrase() != null ? status.getReasonPhrase() : status.name();
    }

    private ResponseEntity<ProblemDetail> respond(HttpStatus status, String title, String detail, String errorCode) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(title);
        pd.setProperty("errorCode", errorCode);
        return ResponseEntity.status(status).body(pd);
    }
}
