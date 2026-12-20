package org.example;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.example.modules.order.interfaces.OrderExceptionHandler;
import org.example.shared.infrastructure.logging.StartupLogger;
import org.example.shared.infrastructure.web.error.WebExceptionFallbackConfiguration;
import org.example.shared.infrastructure.web.error.WebExceptionHandler;
import org.springframework.context.ApplicationContext;
import org.springframework.web.bind.annotation.RestControllerAdvice;

final class WebContextAssertions {
    private WebContextAssertions() {}

    static void assertComponents(ApplicationContext context, boolean dev) {
        assertEquals(1, context.getBeansOfType(StartupLogger.class).size());
        assertEquals(1, context.getBeansOfType(WebExceptionFallbackConfiguration.class).size());
        var advice = context.getBeansWithAnnotation(RestControllerAdvice.class).values();
        assertEquals(1, advice.stream().filter(WebExceptionHandler.class::isInstance).count());
        assertEquals(
                dev ? 1 : 0,
                advice.stream().filter(OrderExceptionHandler.class::isInstance).count());
    }
}
