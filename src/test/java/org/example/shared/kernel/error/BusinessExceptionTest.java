package org.example.shared.kernel.error;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BusinessExceptionTest {
    @Test
    void rejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> BusinessException.of(null));
        assertThrows(
                NullPointerException.class,
                () -> BusinessException.of(new Definition(null, "message")));
        assertThrows(
                NullPointerException.class,
                () -> BusinessException.of(new Definition("CODE", null)));
    }

    private record Definition(String getCode, String getMessage) implements ErrorCode {}

    @Test
    void retainsDefinitionAndDefaultMessage() {
        var exception = BusinessException.of(CommonError.NOT_FOUND);
        assertSame(CommonError.NOT_FOUND, exception.getError());
        assertEquals("COMMON_NOT_FOUND", exception.getCode());
        assertEquals("Resource not found", exception.getMessage());
    }
}
