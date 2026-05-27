package com.example.inventoryservice.service;

import io.micrometer.observation.annotation.Observed;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simulated in-memory inventory store.
 * In a real application this would query a database.
 */
@Slf4j
@Service
public class InventoryService {

    // productId → available stock
    private final Map<String, Integer> stock = new ConcurrentHashMap<>(Map.of(
            "PROD-001", 100,
            "PROD-002", 5,
            "PROD-003", 0,
            "PROD-004", 50
    ));

    /**
     * @Observed creates a child span within the trace propagated from
     * Order Service via B3 headers. The traceId is the same across both
     * services, giving end-to-end visibility in Kibana.
     */
    @Observed(name = "inventory.check",
              contextualName = "check-stock",
              lowCardinalityKeyValues = {"component", "inventory-service"})
    public record StockResult(String productId, int available, boolean inStock) {}

    public StockResult checkStock(String productId, int requestedQty) {
        log.info("Checking stock for productId={} requestedQty={}", productId, requestedQty);

        int available = stock.getOrDefault(productId, 0);
        boolean inStock = available >= requestedQty;

        if (inStock) {
            log.info("Stock available for productId={}: available={} requested={}", productId, available, requestedQty);
        } else {
            log.warn("Insufficient stock for productId={}: available={} requested={}", productId, available, requestedQty);
        }

        return new StockResult(productId, available, inStock);
    }
}
