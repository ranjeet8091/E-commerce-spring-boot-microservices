package com.product_service.product__service.controller;

import com.product_service.product__service.dto.ProductRequest;
import com.product_service.product__service.dto.ProductResponse;
import com.product_service.product__service.service.ProductService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public ResponseEntity<List<ProductResponse>> getProducts(
            @RequestParam(required = false) String category,
            @RequestParam(required = false, name = "q") String search) {
        return ResponseEntity.ok(productService.getProducts(category, search));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable Long productId) {
        return ResponseEntity.ok(productService.getProduct(productId));
    }

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @Parameter(hidden = true) @RequestHeader("X-User-Role") String userRole,
            @Valid @RequestBody ProductRequest request) {
        requireAdmin(userRole);
        ProductResponse product = productService.createProduct(request);
        return ResponseEntity.created(URI.create("/api/products/" + product.id())).body(product);
    }

    @PutMapping("/{productId}")
    public ResponseEntity<ProductResponse> updateProduct(
            @Parameter(hidden = true) @RequestHeader("X-User-Role") String userRole,
            @PathVariable Long productId,
            @Valid @RequestBody ProductRequest request) {
        requireAdmin(userRole);
        return ResponseEntity.ok(productService.updateProduct(productId, request));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Map<String, String>> deactivateProduct(
            @Parameter(hidden = true) @RequestHeader("X-User-Role") String userRole,
            @PathVariable Long productId) {
        requireAdmin(userRole);
        productService.deactivateProduct(productId);
        return ResponseEntity.ok(Map.of("message", "Product deactivated successfully"));
    }

    private void requireAdmin(String userRole) {
        if (!"ROLE_ADMIN".equals(userRole)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only administrators can manage products");
        }
    }
}
