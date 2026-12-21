package org.example.framework;

import org.example.shared.CommonError;
import org.example.shared.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
@Order(1)
public class WebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(WebExceptionHandler.class);

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handleValidation(BindException exception) {
        return errorResponse(RequestError.VALIDATION_FAILED);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(
            MissingServletRequestParameterException exception) {
        return errorResponse(RequestError.MISSING_PARAMETER);
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponse> handleMissingHeader(
            MissingRequestHeaderException exception) {
        return errorResponse(RequestError.MISSING_HEADER);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleInvalidParameterType(
            MethodArgumentTypeMismatchException exception) {
        return errorResponse(RequestError.INVALID_PARAMETER_TYPE);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequestBody(
            HttpMessageNotReadableException exception) {
        return errorResponse(RequestError.INVALID_REQUEST_BODY);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(
            HandlerMethodValidationException exception) {
        if (exception.isForReturnValue()) {
            log.error("Controller return value validation failed", exception);
            return errorResponse(CommonError.INTERNAL_SERVER_ERROR);
        }
        return errorResponse(RequestError.VALIDATION_FAILED);
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ErrorResponse> handleNotFound(
            org.springframework.web.ErrorResponse exception) {
        return errorResponse(RequestError.NOT_FOUND, exception.getHeaders());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(
            HttpRequestMethodNotSupportedException exception) {
        return errorResponse(RequestError.METHOD_NOT_ALLOWED, exception.getHeaders());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException exception) {
        return errorResponse(RequestError.UNSUPPORTED_MEDIA_TYPE, exception.getHeaders());
    }

    @ExceptionHandler(
            value = HttpMediaTypeNotAcceptableException.class,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ErrorResponse> handleNotAcceptable(
            HttpMediaTypeNotAcceptableException exception) {
        return errorResponse(RequestError.NOT_ACCEPTABLE, exception.getHeaders());
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<Void> handleNonJsonAccept(HttpMediaTypeNotAcceptableException exception) {
        return ResponseEntity.status(exception.getStatusCode())
                .headers(exception.getHeaders())
                .build();
    }

    private ResponseEntity<ErrorResponse> errorResponse(ErrorCode error) {
        return errorResponse(error, HttpHeaders.EMPTY);
    }

    private ResponseEntity<ErrorResponse> errorResponse(ErrorCode error, HttpHeaders headers) {
        return ResponseEntity.status(error.getHttpStatus())
                .headers(headers)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ErrorResponse(error.getCode(), error.getMessage()));
    }
}
