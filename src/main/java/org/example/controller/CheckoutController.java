package org.example.controller;

import org.example.application.CheckoutApplicationService;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Profile("dev")
@RestController
public class CheckoutController {
    private final CheckoutApplicationService service;

    public CheckoutController(CheckoutApplicationService service) {
        this.service = service;
    }

    @PostMapping(value = "/examples/checkout/{orderId}", produces = "application/json")
    public OrderResponse checkout(@PathVariable UUID orderId) {
        return OrderResponse.from(service.checkout(orderId));
    }
}
