package com.shopstream.orderservice.service;

import com.shopstream.orderservice.dto.OrderRequest;
import com.shopstream.orderservice.dto.OrderResponse;
import com.shopstream.orderservice.entity.Order;
import com.shopstream.orderservice.entity.OrderStatus;
import com.shopstream.orderservice.event.OrderPlacedEvent;
import com.shopstream.orderservice.kafka.OrderEventPublisher;
import com.shopstream.orderservice.mapper.OrderMapper;
import com.shopstream.orderservice.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private OrderEventPublisher orderEventPublisher;

    @InjectMocks
    private OrderServiceImpl orderService;

    private OrderRequest orderRequest;
    private Order order;
    private OrderResponse orderResponse;

    @BeforeEach
    void setUp() {
        orderRequest = OrderRequest.builder()
                .customerId(101L)
                .productId(1L)
                .quantity(2)
                .totalPrice(new BigDecimal("3999"))
                .build();

        order = Order.builder()
                .id(1L)
                .customerId(101L)
                .productId(1L)
                .quantity(2)
                .totalPrice(new BigDecimal("3999"))
                .status(OrderStatus.PLACED)
                .createdAt(LocalDateTime.now())
                .build();

        orderResponse = OrderResponse.builder()
                .id(1L)
                .customerId(101L)
                .productId(1L)
                .quantity(2)
                .totalPrice(new BigDecimal("3999"))
                .status(OrderStatus.PLACED)
                .createdAt(order.getCreatedAt())
                .build();
    }

    @Test
    void testCreateOrder_Success() {
        // Arrange
        when(orderMapper.toEntity(any(OrderRequest.class))).thenReturn(order);
        when(orderRepository.save(any(Order.class))).thenReturn(order);
        when(orderMapper.toResponse(any(Order.class))).thenReturn(orderResponse);
        doNothing().when(orderEventPublisher).publishOrderPlaced(any(OrderPlacedEvent.class));

        // Act
        OrderResponse result = orderService.createOrder(orderRequest);

        // Assert
        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals(OrderStatus.PLACED, result.getStatus());
        assertEquals(new BigDecimal("3999"), result.getTotalPrice());

        verify(orderMapper, times(1)).toEntity(orderRequest);
        verify(orderRepository, times(1)).save(order);
        verify(orderEventPublisher, times(1)).publishOrderPlaced(any(OrderPlacedEvent.class));
        verify(orderMapper, times(1)).toResponse(order);
    }
}
