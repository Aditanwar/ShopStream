package com.shopstream.orderservice.controller;

import com.shopstream.orderservice.dto.OrderRequest;
import com.shopstream.orderservice.dto.OrderResponse;
import com.shopstream.orderservice.entity.OrderStatus;
import com.shopstream.orderservice.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Order API", description = "Endpoints for placing and tracking customer orders")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @Operation(summary = "Place a new order", description = "Creates an order in the database and streams a PLACED event to Kafka")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Order placed successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request payload"),
        @ApiResponse(responseCode = "500", description = "Internal broker or database error")
    })
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody OrderRequest request) {
        log.info("Received request to place order for customer ID: {}", request.getCustomerId());
        OrderResponse response = orderService.createOrder(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order details by ID", description = "Fetches details of a specific order from the database")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Order details retrieved"),
        @ApiResponse(responseCode = "404", description = "Order not found")
    })
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long id) {
        log.info("Received request to fetch order ID: {}", id);
        OrderResponse response = orderService.getOrderById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "Get orders by Customer ID", description = "Fetches a paginated list of orders placed by a specific customer")
    public ResponseEntity<Page<OrderResponse>> getOrdersByCustomer(
            @PathVariable Long customerId,
            @PageableDefault(size = 10) Pageable pageable) {
        log.info("Received request to fetch orders for customer ID: {}", customerId);
        Page<OrderResponse> response = orderService.getOrdersByCustomer(customerId, pageable);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @Operation(summary = "Get all orders", description = "Fetches all orders, optionally filtered by customer ID and/or status with pagination")
    public ResponseEntity<Page<OrderResponse>> getAllOrders(
            @Parameter(description = "Filter by customer ID") @RequestParam(required = false) Long customerId,
            @Parameter(description = "Filter by order status") @RequestParam(required = false) OrderStatus status,
            @PageableDefault(size = 10) Pageable pageable) {
        log.info("Received request to search orders. customerId: {}, status: {}", customerId, status);
        Page<OrderResponse> response = orderService.getAllOrders(customerId, status, pageable);
        return ResponseEntity.ok(response);
    }
}
