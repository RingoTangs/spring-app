package org.example.framework;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import org.example.shared.BusinessException;
import org.example.shared.CommonError;
import org.example.shared.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(WebExceptionHandlerTest.TestController.class)
@Import({
    RequestIdConfiguration.class,
    WebExceptionHandler.class,
    WebExceptionFallbackConfiguration.class,
    WebExceptionHandlerTest.TestController.class
})
class WebExceptionHandlerTest {

    @Autowired private MockMvc mockMvc;

    @ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
        "BAD_REQUEST,400,Invalid request parameters",
        "UNAUTHORIZED,401,Authentication required",
        "FORBIDDEN,403,Access denied",
        "NOT_FOUND,404,Resource not found",
        "CONFLICT,409,Resource conflict",
        "INTERNAL_SERVER_ERROR,500,Internal server error"
    })
    void returnsBusinessStatusAndErrorBody(String status, int expected, String message)
            throws Exception {
        mockMvc.perform(get("/test/business-error").param("status", status))
                .andExpect(status().is(expected))
                .andExpect(
                        content()
                                .json(
"""
{"code":"COMMON_%s","message":"%s"}
"""
                                                .formatted(status, message),
                                        org.springframework.test.json.JsonCompareMode.STRICT));
    }

    @Test
    void returnsJsonForPlainTextEndpoint() throws Exception {
        mockMvc.perform(get("/test/plain-text-error").accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(
                        content()
                                .json(
                                        """
                        {"code":"COMMON_NOT_FOUND","message":"Resource not found"}
                        """,
                                        org.springframework.test.json.JsonCompareMode.STRICT));
    }

    @RestController
    static class TestController {

        @GetMapping("/test/business-error")
        String businessError(@RequestParam CommonError status) {
            throw BusinessException.of(status);
        }

        @GetMapping("/test/common-error")
        String commonError() {
            throw BusinessException.of(CommonError.NOT_FOUND);
        }

        @GetMapping("/test/null-status")
        String nullStatus() {
            throw BusinessException.of(new CustomError("INVALID", "Private details", null));
        }

        @GetMapping("/test/custom")
        String custom() {
            throw BusinessException.of(
                    new CustomError("CUSTOM_GONE", "Item expired", HttpStatus.GONE));
        }

        private record CustomError(String getCode, String getMessage, HttpStatus getHttpStatus)
                implements ErrorCode {}

        @GetMapping("/test/misconfigured")
        String misconfigured(@RequestParam(defaultValue = "OK") HttpStatus status) {
            throw BusinessException.of(
                    new ErrorCode() {
                        public HttpStatus getHttpStatus() {
                            return status;
                        }

                        public String getCode() {
                            return "COMMON_NOT_FOUND";
                        }

                        public String getMessage() {
                            return "SELECT private_data FROM secrets";
                        }
                    });
        }

        @GetMapping(value = "/test/plain-text-error", produces = MediaType.TEXT_PLAIN_VALUE)
        String plainTextError() {
            throw BusinessException.of(CommonError.NOT_FOUND);
        }

        @GetMapping({"/test/unexpected-error", "/test/unexpected-error/{ignored}"})
        String unexpectedError() {
            throw new IllegalStateException("internal-secret-details");
        }

        @GetMapping(
                value = "/test/plain-text-unexpected-error",
                produces = MediaType.TEXT_PLAIN_VALUE)
        String plainTextUnexpectedError() {
            throw new IllegalStateException("internal-secret-details");
        }
    }

    @Test
    void unexpectedErrorReturnsSafeJson() throws Exception {
        mockMvc.perform(get("/test/unexpected-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(
                        content()
                                .json(
                                        """
                        {"code":"COMMON_INTERNAL_SERVER_ERROR","message":"Internal server error"}
                        """,
                                        org.springframework.test.json.JsonCompareMode.STRICT));
    }

    @Test
    void unexpectedPlainTextErrorReturnsJson() throws Exception {
        mockMvc.perform(get("/test/plain-text-unexpected-error").accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(
                        content()
                                .json(
                                        """
                        {"code":"COMMON_INTERNAL_SERVER_ERROR","message":"Internal server error"}
                        """,
                                        org.springframework.test.json.JsonCompareMode.STRICT));
    }

    @Test
    void frameworkErrorsKeepTheirHttpStatus() throws Exception {
        mockMvc.perform(get("/test/business-error")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/test/business-error").param("status", "invalid"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/test/missing")).andExpect(status().isNotFound());
        mockMvc.perform(post("/test/business-error")).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void commonErrorFactoryReturnsExpectedResponse() throws Exception {
        mockMvc.perform(get("/test/common-error"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(
                        content()
                                .json(
                                        """
                        {"code":"COMMON_NOT_FOUND","message":"Resource not found"}
                        """,
                                        org.springframework.test.json.JsonCompareMode.STRICT));
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.NullSource
    @org.junit.jupiter.params.provider.ValueSource(
            strings = {"zh-CN", "en-US", "fr-FR", "ja-JP", "zh-CN,fr;q=0.8"})
    void stableEnglishResponses(String language) throws Exception {
        assertStable("/test/common-error", language, 404, "COMMON_NOT_FOUND", "Resource not found");
        assertStable(
                "/test/plain-text-error", language, 404, "COMMON_NOT_FOUND", "Resource not found");
        assertStable(
                "/test/business-error",
                language,
                400,
                "REQUEST_MISSING_PARAMETER",
                "Required request parameter is missing");
        for (String path :
                new String[] {
                    "/test/unexpected-error",
                    "/test/plain-text-unexpected-error",
                    "/test/misconfigured"
                }) {
            assertStable(
                    path, language, 500, "COMMON_INTERNAL_SERVER_ERROR", "Internal server error");
        }
    }

    private void assertStable(
            String path, String language, int expected, String code, String message)
            throws Exception {
        var request = get(path);
        if (language != null) request.header("Accept-Language", language);
        mockMvc.perform(request)
                .andExpect(status().is(expected))
                .andExpect(header().exists("X-Request-ID"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(
                        content()
                                .json(
"""
{"code":"%s","message":"%s"}
"""
                                                .formatted(code, message),
                                        org.springframework.test.json.JsonCompareMode.STRICT));
    }

    @org.junit.jupiter.api.parallel.ResourceLock(org.junit.jupiter.api.parallel.Resources.LOCALE)
    @Test
    void defaultLanguageDoesNotDependOnSystemLocale() throws Exception {
        java.util.Locale previous = java.util.Locale.getDefault();
        try {
            java.util.Locale.setDefault(java.util.Locale.SIMPLIFIED_CHINESE);
            assertStable("/test/common-error", null, 404, "COMMON_NOT_FOUND", "Resource not found");
            assertStable(
                    "/test/business-error",
                    null,
                    400,
                    "REQUEST_MISSING_PARAMETER",
                    "Required request parameter is missing");
            assertStable(
                    "/test/common-error", "de-DE", 404, "COMMON_NOT_FOUND", "Resource not found");
        } finally {
            java.util.Locale.setDefault(previous);
        }
    }

    @Test
    void unexpectedErrorLogsThrowableWithoutRawRequestContext() throws Exception {
        Logger logger = (Logger) LoggerFactory.getLogger(WebExceptionFallbackConfiguration.class);
        ListAppender<ILoggingEvent> appender =
                new ListAppender<>() {
                    @Override
                    protected void append(ILoggingEvent event) {
                        event.prepareForDeferredProcessing();
                        super.append(event);
                    }
                };
        appender.start();
        logger.addAppender(appender);
        try {
            var result =
                    mockMvc.perform(
                                    get("/test/unexpected-error/private-uri-marker")
                                            .queryParam("token", "private-query-marker")
                                            .header(
                                                    "Authorization",
                                                    "Bearer private-header-marker"))
                            .andExpect(status().isInternalServerError())
                            .andExpect(
                                    content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                            .andExpect(
                                    content()
                                            .json(
                                                    "{\"code\":\"COMMON_INTERNAL_SERVER_ERROR\",\"message\":\"Internal server error\"}",
                                                    org.springframework.test.json.JsonCompareMode
                                                            .STRICT))
                            .andReturn();
            String requestId = result.getResponse().getHeader(RequestIdFilter.HEADER_NAME);
            assertNotNull(requestId);
            assertEquals(4, java.util.UUID.fromString(requestId).version());
            assertNull(MDC.get(RequestIdFilter.MDC_KEY));
            assertEquals(1, appender.list.size());
            ILoggingEvent event = appender.list.getFirst();
            assertEquals(Level.ERROR, event.getLevel());
            assertEquals(requestId, event.getMDCPropertyMap().get(RequestIdFilter.MDC_KEY));
            assertEquals("Unhandled exception during HTTP request", event.getFormattedMessage());
            assertTrue(event.getArgumentArray() == null || event.getArgumentArray().length == 0);
            var throwable = event.getThrowableProxy();
            assertNotNull(throwable);
            assertEquals(IllegalStateException.class.getName(), throwable.getClassName());
            assertEquals("internal-secret-details", throwable.getMessage());
            assertTrue(throwable.getStackTraceElementProxyArray().length > 0);
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    void expectedBusinessAndRequestErrorsDoNotLogErrorStacks() throws Exception {
        Logger handler = (Logger) LoggerFactory.getLogger(WebExceptionHandler.class);
        Logger fallback = (Logger) LoggerFactory.getLogger(WebExceptionFallbackConfiguration.class);
        ListAppender<ILoggingEvent> appender =
                new ListAppender<>() {
                    @Override
                    protected void append(ILoggingEvent event) {
                        event.prepareForDeferredProcessing();
                        super.append(event);
                    }
                };
        appender.start();
        handler.addAppender(appender);
        fallback.addAppender(appender);
        try {
            mockMvc.perform(get("/test/common-error")).andExpect(status().isNotFound());
            mockMvc.perform(get("/test/business-error")).andExpect(status().isBadRequest());
            mockMvc.perform(get("/test/business-error").param("status", "invalid"))
                    .andExpect(status().isBadRequest());
            assertTrue(
                    appender.list.stream()
                            .noneMatch(event -> event.getLevel().isGreaterOrEqual(Level.ERROR)));
        } finally {
            handler.detachAppender(appender);
            fallback.detachAppender(appender);
            appender.stop();
        }
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
        "/test/common-error,404",
        "/test/business-error,400",
        "/test/missing,404"
    })
    void errorResponsesIncludeRequestId(String path, int expectedStatus) throws Exception {
        var response =
                mockMvc.perform(get(path))
                        .andExpect(status().is(expectedStatus))
                        .andReturn()
                        .getResponse();
        String id = response.getHeader(RequestIdFilter.HEADER_NAME);
        assertNotNull(id);
        assertEquals(4, java.util.UUID.fromString(id).version());
        assertNull(MDC.get(RequestIdFilter.MDC_KEY));
    }

    @Test
    void methodNotAllowedIncludesRequestId() throws Exception {
        var response =
                mockMvc.perform(post("/test/business-error"))
                        .andExpect(status().isMethodNotAllowed())
                        .andReturn()
                        .getResponse();
        assertNotNull(response.getHeader(RequestIdFilter.HEADER_NAME));
    }

    @Test
    void rejectsNullStatusSafely() throws Exception {
        assertStable(
                "/test/null-status",
                "zh-CN",
                500,
                "COMMON_INTERNAL_SERVER_ERROR",
                "Internal server error");
    }

    @Test
    void acceptsCustomClientErrorWithoutRegistration() throws Exception {
        assertStable("/test/custom", "zh-CN", 410, "CUSTOM_GONE", "Item expired");
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(
            value = HttpStatus.class,
            names = {"CONTINUE", "OK", "FOUND", "INTERNAL_SERVER_ERROR", "BAD_GATEWAY"})
    void invalidBusinessStatusLogsOneSafeStack(HttpStatus invalid) throws Exception {
        Logger handler = (Logger) LoggerFactory.getLogger(WebExceptionHandler.class);
        Logger fallback = (Logger) LoggerFactory.getLogger(WebExceptionFallbackConfiguration.class);
        ListAppender<ILoggingEvent> events =
                new ListAppender<>() {
                    @Override
                    protected void append(ILoggingEvent event) {
                        event.prepareForDeferredProcessing();
                        super.append(event);
                    }
                };
        events.start();
        handler.addAppender(events);
        fallback.addAppender(events);
        try {
            var result =
                    mockMvc.perform(get("/test/misconfigured").param("status", invalid.name()))
                            .andExpect(status().isInternalServerError())
                            .andExpect(
                                    content()
                                            .json(
"""
{"code":"COMMON_INTERNAL_SERVER_ERROR","message":"Internal server error"}
""",
                                                    org.springframework.test.json.JsonCompareMode
                                                            .STRICT))
                            .andReturn();
            assertEquals(1, events.list.size());
            var event = events.list.getFirst();
            assertEquals(Level.ERROR, event.getLevel());
            assertEquals(
                    result.getResponse().getHeader("X-Request-ID"),
                    event.getMDCPropertyMap().get("requestId"));
            assertFalse(event.getFormattedMessage().contains("private_data"));
            var stack = event.getThrowableProxy();
            assertNotNull(stack);
            assertFalse(stack.getMessage().contains("private_data"));
            assertTrue(
                    java.util.Arrays.stream(stack.getStackTraceElementProxyArray())
                            .anyMatch(
                                    frame ->
                                            frame.getStackTraceElement()
                                                    .getMethodName()
                                                    .equals("misconfigured")));
        } finally {
            handler.detachAppender(events);
            fallback.detachAppender(events);
            events.stop();
        }
    }
}
