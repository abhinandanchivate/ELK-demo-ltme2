package com.example.orderservice.service;

import com.example.orderservice.client.InventoryClient;
import com.example.orderservice.controller.OrderRequest;
import com.example.orderservice.controller.OrderResponse;
import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final InventoryClient inventoryClient;

    /**
     * @Observed creates a child span automatically via Micrometer Tracing
     * (Brave bridge). The span name and extra key/value tags appear in the
     * MDC as well, so they are included in every JSON log line pushed to ELK.
     */
    @Observed(name = "order.place", contextualName = "placing-order",
              lowCardinalityKeyValues = {"component", "order-service"})
    public OrderResponse placeOrder(OrderRequest request) {
        String orderId = UUID.randomUUID().toString();
        log.info("Processing order orderId={} productId={} qty={}",
                orderId, request.getProductId(), request.getQuantity());

        InventoryClient.StockResponse stock =
                inventoryClient.checkStock(request.getProductId(), request.getQuantity());

        if (stock != null && stock.inStock()) {
            log.info("Stock confirmed — order accepted orderId={}", orderId);
            return new OrderResponse(orderId, request.getProductId(),
                    request.getQuantity(), "ACCEPTED",
                    "Order placed successfully. Available stock: " + stock.available());
        } else {
            log.warn("Insufficient stock for orderId={} productId={}", orderId, request.getProductId());
            return new OrderResponse(orderId, request.getProductId(),
                    request.getQuantity(), "REJECTED",
                    "Insufficient stock. Available: " + (stock != null ? stock.available() : 0));
        }
    }
}
