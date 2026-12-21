package org.example.shared;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class BusinessExceptionTest {
    @Test
    void rejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> BusinessException.of(null));
        assertThrows(
                NullPointerException.class,
                () -> BusinessException.of(new Definition("CODE", "message", null)));
        assertThrows(
                NullPointerException.class,
                () ->
                        BusinessException.of(
                                new Definition(null, "message", HttpStatus.BAD_REQUEST)));
        assertThrows(
                NullPointerException.class,
                () -> BusinessException.of(new Definition("CODE", null, HttpStatus.BAD_REQUEST)));
    }

    private record Definition(String getCode, String getMessage, HttpStatus getHttpStatus)
            implements ErrorCode {}

    @Test
    void retainsDefinitionAndDefaultMessage() {
        var exception = BusinessException.of(CommonError.NOT_FOUND);
        assertSame(CommonError.NOT_FOUND, exception.getError());
        assertEquals(HttpStatus.NOT_FOUND, exception.getError().getHttpStatus());
        assertEquals("COMMON_NOT_FOUND", exception.getCode());
        assertEquals("Resource not found", exception.getMessage());
    }
}
