package com.inventory_service.inventory_servic.service;

import com.inventory_service.inventory_servic.dto.InventoryResultEvent;
import com.inventory_service.inventory_servic.dto.OrderCreatedEvent;
import com.inventory_service.inventory_servic.dto.PaymentResultEvent;
import com.inventory_service.inventory_servic.dto.StockRequest;
import com.inventory_service.inventory_servic.dto.StockResponse;
import com.inventory_service.inventory_servic.entity.InventoryReservation;
import com.inventory_service.inventory_servic.entity.InventoryStock;
import com.inventory_service.inventory_servic.repository.InventoryReservationRepository;
import com.inventory_service.inventory_servic.repository.InventoryStockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final InventoryStockRepository stockRepository;
    private final InventoryReservationRepository reservationRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topic.inventory-events}")
    private String inventoryEventsTopic;

    @Transactional(readOnly = true)
    public StockResponse getStock(Long productId) {
        InventoryStock stock = stockRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Inventory not found for product id: " + productId));
        return toResponse(stock);
    }

    @Transactional
    public StockResponse setStock(Long productId, StockRequest request) {
        InventoryStock stock = stockRepository.findByProductIdForUpdate(productId)
                .orElseGet(() -> InventoryStock.builder().productId(productId).quantity(0).build());
        stock.setQuantity(request.quantity());
        return toResponse(stockRepository.save(stock));
    }

    @Transactional
    public void reserveForOrder(OrderCreatedEvent order) {
        InventoryReservation prior = reservationRepository.findByOrderId(order.orderId()).orElse(null);
        if (prior != null) {
            publishResult(order, prior.isReserved(), prior.getMessage());
            return;
        }
        Map<Long, Integer> requested = new LinkedHashMap<>();
        order.items().stream()
                .sorted(Comparator.comparing(OrderCreatedEvent.Item::productId))
                .forEach(item -> requested.merge(item.productId(), item.quantity(), Integer::sum));

        List<InventoryStock> lockedStocks = new ArrayList<>();
        String failure = null;
        for (Map.Entry<Long, Integer> entry : requested.entrySet()) {
            InventoryStock stock = stockRepository.findByProductIdForUpdate(entry.getKey()).orElse(null);
            if (stock == null) {
                failure = "No stock configured for product " + entry.getKey();
                break;
            }
            lockedStocks.add(stock);
            if (stock.getQuantity() < entry.getValue()) {
                failure = "Insufficient stock for product " + entry.getKey();
                break;
            }
        }

        boolean reserved = failure == null;
        String message = reserved ? "Inventory reserved" : failure;
        if (reserved) {
            for (InventoryStock stock : lockedStocks) {
                stock.setQuantity(stock.getQuantity() - requested.get(stock.getProductId()));
            }
            stockRepository.saveAll(lockedStocks);
        }

        reservationRepository.save(InventoryReservation.builder()
                .orderId(order.orderId())
                .orderNumber(order.orderNumber())
                .userId(order.userId())
                .reserved(reserved)
                .message(message)
                .build());
        publishResult(order, reserved, message);
    }

    @Transactional
    public void releaseForPaymentFailure(PaymentResultEvent event) {
        InventoryReservation reservation = reservationRepository.findByOrderIdForUpdate(event.orderId())
                .orElseThrow(() -> new IllegalStateException(
                        "Inventory reservation not found for order id: " + event.orderId()));
        if (!reservation.isReserved() || reservation.isReleased()) {
            log.info("No inventory release needed for order {}", event.orderId());
            return;
        }

        Map<Long, Integer> quantities = new LinkedHashMap<>();
        event.items().forEach(item -> quantities.merge(item.productId(), item.quantity(), Integer::sum));
        List<InventoryStock> stocks = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : quantities.entrySet().stream()
                .sorted(Map.Entry.comparingByKey()).toList()) {
            InventoryStock stock = stockRepository.findByProductIdForUpdate(entry.getKey())
                    .orElseThrow(() -> new IllegalStateException(
                            "Inventory stock not found while releasing product " + entry.getKey()));
            stock.setQuantity(stock.getQuantity() + entry.getValue());
            stocks.add(stock);
        }
        stockRepository.saveAll(stocks);
        reservation.setReleased(true);
        reservation.setMessage("Reservation released after sandbox payment failure");
        reservationRepository.save(reservation);
        log.info("Released inventory for failed payment on order {}", event.orderId());
    }

    private void publishResult(OrderCreatedEvent order, boolean reserved, String message) {
        List<InventoryResultEvent.Item> items = order.items().stream()
                .map(item -> new InventoryResultEvent.Item(item.productId(), item.quantity()))
                .toList();
        InventoryResultEvent event = new InventoryResultEvent(
                reserved ? "INVENTORY_RESERVED" : "INVENTORY_REJECTED",
                order.orderId(),
                order.orderNumber(),
                order.userId(),
                items,
                order.totalAmount(),
                reserved,
                message);
        kafkaTemplate.send(inventoryEventsTopic, order.orderNumber(), event)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        log.error("Failed to publish inventory result for order {}", order.orderNumber(), exception);
                    }
                });
    }

    private StockResponse toResponse(InventoryStock stock) {
        return new StockResponse(stock.getProductId(), stock.getQuantity(), stock.getUpdatedAt());
    }
}
