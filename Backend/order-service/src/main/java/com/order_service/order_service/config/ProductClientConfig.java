package com.order_service.order_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class ProductClientConfig {

    @Bean
    public RestClient productRestClient(
            @Value("${app.services.product-url:http://localhost:8083}") String productServiceUrl) {
        return RestClient.builder().baseUrl(productServiceUrl).build();
    }
}
