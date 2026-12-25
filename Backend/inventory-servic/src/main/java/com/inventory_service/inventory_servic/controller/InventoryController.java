package com.inventory_service.inventory_servic.controller;

import com.inventory_service.inventory_servic.dto.StockRequest;
import com.inventory_service.inventory_servic.dto.StockResponse;
import com.inventory_service.inventory_servic.service.InventoryService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/{productId}")
    public ResponseEntity<StockResponse> getStock(@PathVariable Long productId) {
        return ResponseEntity.ok(inventoryService.getStock(productId));
    }

    @PutMapping("/{productId}")
    public ResponseEntity<StockResponse> setStock(
            @Parameter(hidden = true) @RequestHeader("X-User-Role") String userRole,
            @PathVariable Long productId,
            @Valid @RequestBody StockRequest request) {
        if (!"ROLE_ADMIN".equals(userRole)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only administrators can update stock");
        }
        return ResponseEntity.ok(inventoryService.setStock(productId, request));
    }
}
