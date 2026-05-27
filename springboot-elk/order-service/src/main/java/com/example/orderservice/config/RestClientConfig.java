package com.example.orderservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.beans.factory.annotation.Value;

/**
 * HTTP client configuration.
 *
 * Spring Boot 4 auto-configures Micrometer Tracing with Brave and automatically
 * instruments RestClient / RestTemplate beans to propagate B3 trace headers
 * (traceparent / X-B3-TraceId) to downstream services — no manual filter needed.
 */
@Configuration
public class RestClientConfig {

    @Value("${inventory.service.url:http://inventory-service:8081}")
    private String inventoryBaseUrl;

    /**
     * A RestClient.Builder bean is already auto-configured by Spring Boot 4
     * with observation/tracing support. We customise it with the base URL.
     */
    @Bean
    public RestClient inventoryRestClient(RestClient.Builder builder) {
        return builder
                .baseUrl(inventoryBaseUrl)
                .build();
    }
}
