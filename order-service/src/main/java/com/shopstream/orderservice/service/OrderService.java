package com.shopstream.orderservice.service;

import com.shopstream.orderservice.dto.OrderRequest;
import com.shopstream.orderservice.dto.OrderResponse;
import com.shopstream.orderservice.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderService {
    OrderResponse createOrder(OrderRequest request);
    OrderResponse getOrderById(Long id);
    Page<OrderResponse> getOrdersByCustomer(Long customerId, Pageable pageable);
    Page<OrderResponse> getAllOrders(Long customerId, OrderStatus status, Pageable pageable);
    void updateOrderStatus(Long orderId, OrderStatus status);
}
