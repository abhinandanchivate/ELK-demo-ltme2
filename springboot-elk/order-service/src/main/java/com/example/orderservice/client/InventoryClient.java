package com.example.orderservice.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import lombok.RequiredArgsConstructor;

/**
 * HTTP client for the Inventory Service.
 *
 * The injected RestClient is already instrumented by Brave (via
 * Spring Boot 4 auto-configuration), so every outbound request
 * automatically carries the B3 / W3C traceparent headers, continuing
 * the same trace that started in OrderController.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryClient {

    private final RestClient inventoryRestClient;

    public record StockResponse(String productId, int available, boolean inStock) {}

    public StockResponse checkStock(String productId, int quantity) {
        log.info("Calling inventory-service to check stock for productId={} qty={}", productId, quantity);
        try {
            StockResponse response = inventoryRestClient.get()
                    .uri("/api/inventory/{productId}?quantity={qty}", productId, quantity)
                    .retrieve()
                    .body(StockResponse.class);

            log.info("Inventory response for productId={}: available={} inStock={}",
                    productId,
                    response != null ? response.available() : "null",
                    response != null ? response.inStock() : "null");
            return response;
        } catch (RestClientException ex) {
            log.error("Failed to reach inventory-service for productId={}: {}", productId, ex.getMessage());
            throw ex;
        }
    }
}
