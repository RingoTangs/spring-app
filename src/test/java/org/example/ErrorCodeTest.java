package org.example;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.example.shared.infrastructure.web.error.RequestError;
import org.example.shared.kernel.error.CommonError;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

class ErrorCodeTest {
    @Test
    void commonCodesHaveModulePrefix() {
        for (CommonError error : CommonError.values()) {
            assertTrue(error.getCode().startsWith("COMMON_"), error.getCode());
        }
    }

    @Test
    void requestCodesHaveModulePrefix() {
        for (RequestError error : RequestError.values()) {
            assertTrue(error.getCode().startsWith("REQUEST_"), error.getCode());
        }
    }

    @Test
    void codesAreUniqueAcrossErrorDefinitions() {
        Set<String> codes = new HashSet<>();
        Stream.of(
                        CommonError.values(),
                        RequestError.values(),
                        org.example.modules.order.domain.OrderError.values())
                .flatMap(java.util.Arrays::stream)
                .forEach(error -> assertTrue(codes.add(error.getCode()), error.getCode()));
    }
}
