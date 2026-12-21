package org.example.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class CheckoutControllerTest {
    @Autowired MockMvc mvc;
    private final String product = UUID.randomUUID().toString();

    private ResultActions send(String path, int quantity) throws Exception {
        return mvc.perform(
                        post("/examples/" + path)
                                .contentType("application/json")
                                .content(
"""
{"productId":"%s","quantity":%d}
"""
                                                .formatted(product, quantity)))
                .andExpect(header().exists("X-Request-ID"));
    }

    private String create() throws Exception {
        String location =
                send("orders", 2)
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getHeader("Location");
        return location.substring(location.lastIndexOf('/') + 1);
    }

    private ResultActions checkout(String id) throws Exception {
        return mvc.perform(post("/examples/checkout/" + id).header("Accept-Language", "zh-CN"))
                .andExpect(header().exists("X-Request-ID"));
    }

    private void stock(int quantity) throws Exception {
        mvc.perform(get("/examples/inventory").param("productId", product))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(quantity));
    }

    @Test
    void retriesAfterReplenishmentAndRejectsDuplicate() throws Exception {
        String id = create();
        checkout(id)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INVENTORY_NOT_FOUND"));
        send("inventory", 1).andExpect(status().isCreated());
        checkout(id)
                .andExpect(status().isConflict())
                .andExpect(
                        content()
                                .json(
"""
{"code":"INVENTORY_INSUFFICIENT","message":"Insufficient inventory"}
""",
                                        org.springframework.test.json.JsonCompareMode.STRICT));
        stock(1);
        mvc.perform(get("/examples/orders/" + id)).andExpect(jsonPath("$.status").value("PENDING"));
        send("inventory/replenish", 2).andExpect(status().isOk());
        checkout(id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
        mvc.perform(get("/examples/orders/" + id))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        checkout(id)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_INVALID_STATE"));
        stock(1);
    }

    @Test
    void cancellationPreventsCheckout() throws Exception {
        String id = create();
        send("inventory", 3).andExpect(status().isCreated());
        mvc.perform(post("/examples/orders/" + id + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        checkout(id).andExpect(status().isConflict());
        stock(3);
    }

    @Test
    void validatesStockInputsAndOverflow() throws Exception {
        checkout("bad").andExpect(status().isBadRequest());
        send("inventory", -1)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REQUEST_VALIDATION_FAILED"));
        send("inventory/replenish", 0).andExpect(status().isBadRequest());
        send("inventory", Integer.MAX_VALUE).andExpect(status().isCreated());
        send("inventory", 0)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVENTORY_ALREADY_EXISTS"));
        send("inventory/replenish", 1)
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("INVENTORY_QUANTITY_OVERFLOW"));
        stock(Integer.MAX_VALUE);
    }

    @Test
    void documentsNewOperations() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/examples/checkout/{orderId}'].post").exists())
                .andExpect(jsonPath("$.paths['/examples/orders/{id}/cancel'].post").exists())
                .andExpect(jsonPath("$.paths['/examples/inventory'].get").exists())
                .andExpect(jsonPath("$.paths['/examples/inventory/replenish'].post").exists());
    }
}
