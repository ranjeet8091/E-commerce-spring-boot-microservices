package com.order_service.order_service.service;

import com.order_service.order_service.client.ProductPricingClient;
import com.order_service.order_service.dto.CreateOrderRequest;
import com.order_service.order_service.dto.OrderCreatedEvent;
import com.order_service.order_service.dto.OrderResponse;
import com.order_service.order_service.dto.ProductPriceResponse;
import com.order_service.order_service.dto.ShippingAddressRequest;
import com.order_service.order_service.entity.Order;
import com.order_service.order_service.entity.OrderItem;
import com.order_service.order_service.entity.ShippingAddress;
import com.order_service.order_service.enums.OrderStatus;
import com.order_service.order_service.exception.OrderNotFoundException;
import com.order_service.order_service.exception.ProductServiceException;
import com.order_service.order_service.kafka.OrderEventProducer;
import com.order_service.order_service.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductPricingClient productPricingClient;
    private final OrderEventProducer orderEventProducer;

    @Transactional
    public OrderResponse createOrder(Long userId, CreateOrderRequest request) {
        Order order = Order.builder()
                .orderNumber("ORD-" + UUID.randomUUID())
                .userId(String.valueOf(userId))
                .totalAmount(BigDecimal.ZERO.setScale(2))
                .status(OrderStatus.PENDING)
                .shippingAddress(request.shippingAddress() == null ? null : new ShippingAddress(
                        request.shippingAddress().fullName(),
                        request.shippingAddress().phone(),
                        request.shippingAddress().label(),
                        request.shippingAddress().street(),
                        request.shippingAddress().city(),
                        request.shippingAddress().state(),
                        request.shippingAddress().pincode(),
                        request.shippingAddress().country()))
                .build();

        BigDecimal total = BigDecimal.ZERO.setScale(2);
        for (var requestedItem : request.items()) {
            ProductPriceResponse product = productPricingClient.getProductPrice(requestedItem.productId());
            if (product.price().signum() < 0) {
                throw new ProductServiceException(
                        "Product service returned a negative price for product id: " + requestedItem.productId());
            }

            BigDecimal unitPrice = product.price().setScale(2, RoundingMode.HALF_UP);
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(requestedItem.quantity()));
            order.addItem(OrderItem.builder()
                    .productId(requestedItem.productId())
                    .quantity(requestedItem.quantity())
                    .unitPrice(unitPrice)
                    .subtotal(subtotal)
                    .build());
            total = total.add(subtotal);
        }

        order.setTotalAmount(total);
        Order savedOrder = orderRepository.save(order);
        OrderResponse response = toResponse(savedOrder);
        orderEventProducer.publishOrderCreated(toEvent(response));
        return response;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrders(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(String.valueOf(userId))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long userId, Long orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, String.valueOf(userId))
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        return toResponse(order);
    }

    @Transactional
    public OrderResponse updateShippingAddress(Long userId, Long orderId, ShippingAddressRequest request) {
        Order order = orderRepository.findByIdAndUserId(orderId, String.valueOf(userId))
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Shipping address can only be changed while an order is pending");
        }
        order.setShippingAddress(new ShippingAddress(
                request.fullName(),
                request.phone(),
                request.label(),
                request.street(),
                request.city(),
                request.state(),
                request.pincode(),
                request.country()));
        return toResponse(orderRepository.save(order));
    }

    private OrderResponse toResponse(Order order) {
        List<OrderResponse.ItemResponse> items = order.getItems().stream()
                .map(item -> new OrderResponse.ItemResponse(
                        item.getProductId(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getSubtotal()))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getUserId(),
                items,
                order.getTotalAmount(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getShippingAddress());
    }

    private OrderCreatedEvent toEvent(OrderResponse order) {
        List<OrderCreatedEvent.Item> items = order.items().stream()
                .map(item -> new OrderCreatedEvent.Item(
                        item.productId(),
                        item.quantity(),
                        item.unitPrice(),
                        item.subtotal()))
                .toList();

        return new OrderCreatedEvent(
                "ORDER_CREATED",
                order.id(),
                order.orderNumber(),
                order.userId(),
                items,
                order.totalAmount(),
                order.createdAt());
    }
}
