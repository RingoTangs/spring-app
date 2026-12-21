package org.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.example.domain.inventory.InventoryError;
import org.example.domain.order.OrderError;
import org.example.framework.RequestError;
import org.example.shared.CommonError;
import org.example.shared.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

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
                        OrderError.values(),
                        InventoryError.values())
                .flatMap(java.util.Arrays::stream)
                .forEach(
                        error -> {
                            assertTrue(codes.add(error.getCode()), error.getCode());
                            if (error != CommonError.INTERNAL_SERVER_ERROR)
                                assertTrue(
                                        error.getHttpStatus().is4xxClientError(), error.getCode());
                        });
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
        "COMMON_BAD_REQUEST,BAD_REQUEST,Invalid request parameters",
        "COMMON_UNAUTHORIZED,UNAUTHORIZED,Authentication required",
        "COMMON_FORBIDDEN,FORBIDDEN,Access denied",
        "COMMON_NOT_FOUND,NOT_FOUND,Resource not found",
        "COMMON_CONFLICT,CONFLICT,Resource conflict",
        "COMMON_INTERNAL_SERVER_ERROR,INTERNAL_SERVER_ERROR,Internal server error",
        "REQUEST_VALIDATION_FAILED,BAD_REQUEST,Request validation failed",
        "REQUEST_MISSING_PARAMETER,BAD_REQUEST,Required request parameter is missing",
        "REQUEST_MISSING_HEADER,BAD_REQUEST,Required request header is missing",
        "REQUEST_INVALID_PARAMETER_TYPE,BAD_REQUEST,Invalid request parameter type",
        "REQUEST_INVALID_REQUEST_BODY,BAD_REQUEST,Request body is missing or malformed",
        "ORDER_QUANTITY_EXCEEDED,UNPROCESSABLE_CONTENT,An order may contain at most 100 items",
        "ORDER_INVALID_STATE,CONFLICT,Order is not pending",
        "INVENTORY_ALREADY_EXISTS,CONFLICT,Inventory already exists",
        "INVENTORY_NOT_FOUND,NOT_FOUND,Inventory not found",
        "INVENTORY_INSUFFICIENT,CONFLICT,Insufficient inventory",
        "INVENTORY_INVALID_QUANTITY,UNPROCESSABLE_CONTENT,Invalid inventory quantity",
        "INVENTORY_QUANTITY_OVERFLOW,UNPROCESSABLE_CONTENT,Inventory quantity exceeds the supported limit"
    })
    void retainsPublicContract(String code, HttpStatus status, String message) {
        ErrorCode error =
                Stream.of(
                                CommonError.values(),
                                RequestError.values(),
                                OrderError.values(),
                                InventoryError.values())
                        .flatMap(java.util.Arrays::stream)
                        .filter(e -> e.getCode().equals(code))
                        .findFirst()
                        .orElseThrow();
        assertEquals(status, error.getHttpStatus());
        assertEquals(message, error.getMessage());
    }
}
