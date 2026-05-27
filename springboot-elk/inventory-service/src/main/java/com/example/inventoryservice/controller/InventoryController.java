package com.example.inventoryservice.controller;

import com.example.inventoryservice.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    /**
     * GET /api/inventory/{productId}?quantity=N
     *
     * Brave automatically extracts the B3 trace context from inbound
     * HTTP headers (X-B3-TraceId / traceparent) and continues the
     * same trace started by Order Service. All log.* calls here
     * therefore share the same traceId — visible in Kibana.
     */
    @GetMapping("/{productId}")
    public ResponseEntity<StockResponse> checkStock(
            @PathVariable String productId,
            @RequestParam(defaultValue = "1") int quantity) {

        log.info("Stock check request: productId={} quantity={}", productId, quantity);

        InventoryService.StockResult result = inventoryService.checkStock(productId, quantity);

        StockResponse response = new StockResponse(
                result.productId(),
                result.available(),
                result.inStock()
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/health-check")
    public ResponseEntity<String> healthCheck() {
        log.debug("Health-check ping received");
        return ResponseEntity.ok("inventory-service is up");
    }
}
