package org.example.framework;

import org.example.shared.BusinessException;
import org.example.shared.CommonError;
import org.example.shared.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(2)
public class BusinessExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(BusinessExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException exception) {
        ErrorCode error = exception.getError();
        HttpStatus status = error.getHttpStatus();
        if (status == null || !status.is4xxClientError()) {
            // Keep the original throw site without logging untrusted messages or causes.
            var failure = new IllegalStateException("Business error requires a 4xx HTTP status");
            failure.setStackTrace(exception.getStackTrace());
            log.error(
                    "Invalid business error configuration: type={}, status={}",
                    error.getClass().getName(),
                    status,
                    failure);
            return response(HttpStatus.INTERNAL_SERVER_ERROR, CommonError.INTERNAL_SERVER_ERROR);
        }
        return response(status, error);
    }

    private ResponseEntity<ErrorResponse> response(HttpStatus status, ErrorCode error) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(error.getCode(), error.getMessage()));
    }
}
