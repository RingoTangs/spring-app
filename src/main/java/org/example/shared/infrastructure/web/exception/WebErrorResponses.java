package org.example.shared.infrastructure.web.exception;

import org.example.exception.CommonError;
import org.example.exception.ErrorCode;
import org.example.exception.ErrorResponse;
import org.example.exception.RequestError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

public final class WebErrorResponses {
    private static final Logger log = LoggerFactory.getLogger(WebErrorResponses.class);

    private WebErrorResponses() {}

    static ResponseEntity<ErrorResponse> from(ErrorCode error) {
        return switch (error) {
            case RequestError request -> of(HttpStatus.BAD_REQUEST, request);
            case CommonError common ->
                    of(
                            switch (common) {
                                case BAD_REQUEST -> HttpStatus.BAD_REQUEST;
                                case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
                                case FORBIDDEN -> HttpStatus.FORBIDDEN;
                                case NOT_FOUND -> HttpStatus.NOT_FOUND;
                                case CONFLICT -> HttpStatus.CONFLICT;
                                case INTERNAL_SERVER_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
                            },
                            common);
            default -> {
                log.error("Unmapped business error type={}", error.getClass().getName());
                yield of(HttpStatus.INTERNAL_SERVER_ERROR, CommonError.INTERNAL_SERVER_ERROR);
            }
        };
    }

    public static ResponseEntity<ErrorResponse> of(HttpStatus status, ErrorCode error) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(error.getCode(), error.getMessage()));
    }
}
