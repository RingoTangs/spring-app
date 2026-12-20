package org.example.modules.order.interfaces.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

@org.springframework.boot.test.context.SpringBootTest
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
@org.springframework.test.context.ActiveProfiles("dev")
@org.junit.jupiter.api.extension.ExtendWith(
        org.springframework.boot.test.system.OutputCaptureExtension.class)
class OrderControllerTest {
    @org.springframework.beans.factory.annotation.Autowired MockMvc mvc;

    private ResultActions create(String body, String language) throws Exception {
        return mvc.perform(
                        post("/examples/orders")
                                .contentType("application/json")
                                .content(body)
                                .header("Accept-Language", language))
                .andExpect(header().exists("X-Request-ID"));
    }

    @Test
    void createsAndReadsOrder() throws Exception {
        String location =
                create("{\"productId\":\"book\",\"quantity\":2}", "en")
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.quantity").value(2))
                        .andExpect(header().exists("Location"))
                        .andReturn()
                        .getResponse()
                        .getHeader("Location");
        String id = UUID.fromString(location.substring(location.lastIndexOf('/') + 1)).toString();
        mvc.perform(get("/examples/orders/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.productId").value("book"))
                .andExpect(jsonPath("$.quantity").value(2));
    }

    @Test
    void reportsRequestErrors() throws Exception {
        for (String body :
                new String[] {
                    "{}",
                    "{\"productId\":\" \",\"quantity\":1}",
                    "{\"productId\":\"book\",\"quantity\":0}"
                })
            create(body, "en")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("REQUEST_VALIDATION_FAILED"));
        create("{", "en")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REQUEST_INVALID_REQUEST_BODY"));
        mvc.perform(get("/examples/orders/bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REQUEST_INVALID_PARAMETER_TYPE"));
        mvc.perform(get("/examples/orders/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COMMON_NOT_FOUND"));
    }

    @Test
    void limitIsIndependentOfLanguage(org.springframework.boot.test.system.CapturedOutput output)
            throws Exception {
        String body = "{\"productId\":\"book\",\"quantity\":101}";
        for (String language : new String[] {"zh-CN", "en", "fr-FR", "ja-JP", "zh-CN,fr;q=0.8"}) {
            create(body, language)
                    .andExpect(status().is(422))
                    .andExpect(
                            content()
                                    .json(
"""
{"code":"ORDER_QUANTITY_EXCEEDED","message":"An order may contain at most 100 items"}
""",
                                            org.springframework.test.json.JsonCompareMode.STRICT));
        }
        assertFalse(output.getAll().contains(" ERROR "));
    }

    @Test
    void documentsOrders() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(
                        jsonPath(
                                        "$.paths['/examples/orders'].post.responses['201'].content['application/json'].schema['$ref']")
                                .value("#/components/schemas/OrderResponse"))
                .andExpect(
                        jsonPath(
                                        "$.paths['/examples/orders'].post.responses['422'].content['application/json'].schema['$ref']")
                                .value("#/components/schemas/ErrorResponse"))
                .andExpect(
                        jsonPath("$.paths['/examples/orders/{id}'].get.responses['200']").exists());
    }
}
