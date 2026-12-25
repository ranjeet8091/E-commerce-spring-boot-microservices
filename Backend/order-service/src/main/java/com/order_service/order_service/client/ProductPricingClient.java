package com.order_service.order_service.client;

import com.order_service.order_service.dto.ProductPriceResponse;
import com.order_service.order_service.exception.ProductNotFoundException;
import com.order_service.order_service.exception.ProductServiceException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
@RequiredArgsConstructor
public class ProductPricingClient {

    private final RestClient productRestClient;

    public ProductPriceResponse getProductPrice(Long productId) {
        try {
            ProductPriceResponse product = productRestClient.get()
                    .uri("/api/products/{productId}", productId)
                    .retrieve()
                    .body(ProductPriceResponse.class);
            if (product == null || product.price() == null) {
                throw new ProductServiceException("Product service returned no price for product id: " + productId);
            }
            return product;
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ProductNotFoundException(productId);
        } catch (RestClientException exception) {
            throw new ProductServiceException(
                    "Could not retrieve price for product id: " + productId, exception);
        }
    }
}
