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

    // 请求对象绑定或校验失败。
    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handleValidation(BindException exception) {
        return errorResponse(RequestError.VALIDATION_FAILED);
    }

    // 缺少必填的请求参数。
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(
            MissingServletRequestParameterException exception) {
        return errorResponse(RequestError.MISSING_PARAMETER);
    }

    // 缺少必填的请求头。
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponse> handleMissingHeader(
            MissingRequestHeaderException exception) {
        return errorResponse(RequestError.MISSING_HEADER);
    }

    // 请求参数类型转换失败，例如无法将 abc 转换为整数。
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleInvalidParameterType(
            MethodArgumentTypeMismatchException exception) {
        return errorResponse(RequestError.INVALID_PARAMETER_TYPE);
    }

    // 请求体缺失、JSON 格式错误或反序列化失败。
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequestBody(
            HttpMessageNotReadableException exception) {
        return errorResponse(RequestError.INVALID_REQUEST_BODY);
    }

    // Controller 参数校验失败返回 400，返回值校验失败属于服务端错误，返回 500。
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(
            HandlerMethodValidationException exception) {
        if (exception.isForReturnValue()) {
            log.error("Controller return value validation failed", exception);
            return errorResponse(CommonError.INTERNAL_SERVER_ERROR);
        }
        return errorResponse(RequestError.VALIDATION_FAILED);
    }

    // 请求的接口或静态资源不存在。
    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ErrorResponse> handleNotFound(
            org.springframework.web.ErrorResponse exception) {
        return errorResponse(RequestError.NOT_FOUND, exception.getHeaders());
    }

    // 接口不支持当前 HTTP 请求方法，保留 Allow 响应头。
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(
            HttpRequestMethodNotSupportedException exception) {
        return errorResponse(RequestError.METHOD_NOT_ALLOWED, exception.getHeaders());
    }

    // 接口不支持请求的 Content-Type。
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException exception) {
        return errorResponse(RequestError.UNSUPPORTED_MEDIA_TYPE, exception.getHeaders());
    }

    // 无法提供客户端期望的响应格式，但客户端接受 JSON 时仍可返回统一错误信息。
    @ExceptionHandler(
            value = HttpMediaTypeNotAcceptableException.class,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ErrorResponse> handleNotAcceptable(
            HttpMediaTypeNotAcceptableException exception) {
        return errorResponse(RequestError.NOT_ACCEPTABLE, exception.getHeaders());
    }

    // 客户端不接受 JSON 时，返回 406 和空响应体。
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
