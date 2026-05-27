package com.example.orderservice.controller;

import com.example.orderservice.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /**
     * POST /api/orders
     *
     * Every inbound HTTP request is automatically wrapped in an Observation
     * (and therefore a Brave span) by Spring Boot 4's ServerHttpObservationFilter.
     * The traceId and spanId are injected into MDC by micrometer-tracing-bridge-brave
     * so every log.* call below automatically includes them in the JSON envelope
     * sent to Logstash.
     */
    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(@RequestBody OrderRequest request) {
        log.info("Received order request for productId={} qty={}",
                request.getProductId(), request.getQuantity());
        OrderResponse response = orderService.placeOrder(request);
        log.info("Order result: orderId={} status={}", response.getOrderId(), response.getStatus());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/health-check")
    public ResponseEntity<String> healthCheck() {
        log.debug("Health-check ping received");
        return ResponseEntity.ok("order-service is up");
    }
}
