package com.shopstream.orderservice.service;

import com.shopstream.orderservice.dto.OrderRequest;
import com.shopstream.orderservice.dto.OrderResponse;
import com.shopstream.orderservice.entity.Order;
import com.shopstream.orderservice.entity.OrderStatus;
import com.shopstream.orderservice.event.OrderPlacedEvent;
import com.shopstream.orderservice.exception.ResourceNotFoundException;
import com.shopstream.orderservice.kafka.OrderEventPublisher;
import com.shopstream.orderservice.mapper.OrderMapper;
import com.shopstream.orderservice.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final OrderEventPublisher orderEventPublisher;

    @Override
    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        log.info("Creating order for customer: {}, product: {}, quantity: {}",
                request.getCustomerId(), request.getProductId(), request.getQuantity());

        Order order = orderMapper.toEntity(request);
        order.setStatus(OrderStatus.PLACED);

        Order savedOrder = orderRepository.save(order);
        log.info("Order saved in database with ID: {}", savedOrder.getId());

        String correlationId = MDC.get("correlationId");
        if (correlationId == null || correlationId.isEmpty()) {
            correlationId = UUID.randomUUID().toString();
        }

        OrderPlacedEvent event = new OrderPlacedEvent(
                UUID.randomUUID().toString(),
                correlationId,
                savedOrder.getId(),
                savedOrder.getCustomerId(),
                savedOrder.getProductId(),
                savedOrder.getQuantity(),
                savedOrder.getTotalPrice(),
                LocalDateTime.now()
        );

        orderEventPublisher.publishOrderPlaced(event);

        return orderMapper.toResponse(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with ID: " + id));
        return orderMapper.toResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponse> getOrdersByCustomer(Long customerId, Pageable pageable) {
        return orderRepository.findByCustomerId(customerId, pageable)
                .map(orderMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponse> getAllOrders(Long customerId, OrderStatus status, Pageable pageable) {
        if (customerId != null && status != null) {
            return orderRepository.findByCustomerIdAndStatus(customerId, status, pageable).map(orderMapper::toResponse);
        } else if (customerId != null) {
            return orderRepository.findByCustomerId(customerId, pageable).map(orderMapper::toResponse);
        } else if (status != null) {
            return orderRepository.findByStatus(status, pageable).map(orderMapper::toResponse);
        }
        return orderRepository.findAll(pageable).map(orderMapper::toResponse);
    }

    @Override
    @Transactional
    public void updateOrderStatus(Long orderId, OrderStatus status) {
        log.info("Updating status of order ID: {} to {}", orderId, status);
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with ID: " + orderId));
        order.setStatus(status);
        orderRepository.save(order);
        log.info("Successfully updated status of order ID: {} to {}", orderId, status);
    }
}
