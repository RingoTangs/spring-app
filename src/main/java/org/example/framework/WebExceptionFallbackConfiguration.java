package org.example.framework;

import jakarta.servlet.http.HttpServletResponse;

import org.example.shared.CommonError;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration(proxyBeanMethods = false)
public class WebExceptionFallbackConfiguration implements WebMvcConfigurer {

    private static final Logger log =
            LoggerFactory.getLogger(WebExceptionFallbackConfiguration.class);

    private final ObjectMapper objectMapper;

    public WebExceptionFallbackConfiguration(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void extendHandlerExceptionResolvers(List<HandlerExceptionResolver> resolvers) {
        resolvers.add(
                (request, response, ignoredHandler, exception) ->
                        resolveUnexpectedException(response, exception));
    }

    private @Nullable ModelAndView resolveUnexpectedException(
            HttpServletResponse response, Exception exception) {
        log.error("Unhandled exception during HTTP request", exception);
        if (response.isCommitted()) {
            return null;
        }
        try {
            var error = CommonError.INTERNAL_SERVER_ERROR;
            byte[] body =
                    objectMapper.writeValueAsBytes(
                            new ErrorResponse(error.getCode(), error.getMessage()));
            response.resetBuffer();
            response.setStatus(error.getHttpStatus().value());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setContentLength(body.length);
            response.getOutputStream().write(body);
            return new ModelAndView();
        } catch (JacksonException | IOException | IllegalStateException writeException) {
            log.error("Failed to write fallback error response", writeException);
            return null;
        }
    }
}
