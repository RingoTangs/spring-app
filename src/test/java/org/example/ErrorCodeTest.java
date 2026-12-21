package org.example;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.example.framework.RequestError;
import org.example.shared.CommonError;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

class ErrorCodeTest {
    @Test
    void commonCodesHaveCategoryPrefix() {
        for (CommonError error : CommonError.values()) {
            assertTrue(error.getCode().startsWith("COMMON_"), error.getCode());
        }
    }

    @Test
    void requestCodesHaveCategoryPrefix() {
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
                        org.example.domain.order.OrderError.values(),
                        org.example.domain.inventory.InventoryError.values())
                .flatMap(java.util.Arrays::stream)
                .forEach(error -> assertTrue(codes.add(error.getCode()), error.getCode()));
    }
}
