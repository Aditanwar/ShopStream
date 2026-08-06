package com.shopstream.orderservice.kafka;

import com.shopstream.orderservice.entity.OrderStatus;
import com.shopstream.orderservice.event.InventoryFailedEvent;
import com.shopstream.orderservice.event.InventoryUpdatedEvent;
import com.shopstream.orderservice.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class InventoryOutcomeListener {

    private final OrderService orderService;
    private static final String MDC_CORRELATION_ID_KEY = "correlationId";

    @KafkaListener(topics = "inventory.updated", groupId = "order-service-group")
    public void handleInventoryUpdated(InventoryUpdatedEvent event) {
        MDC.put(MDC_CORRELATION_ID_KEY, event.correlationId());
        log.info("Received InventoryUpdatedEvent for order ID: {}, CorrelationID: {}", event.orderId(), event.correlationId());
        try {
            orderService.updateOrderStatus(event.orderId(), OrderStatus.CONFIRMED);
        } finally {
            MDC.remove(MDC_CORRELATION_ID_KEY);
        }
    }

    @KafkaListener(topics = "inventory.failed", groupId = "order-service-group")
    public void handleInventoryFailed(InventoryFailedEvent event) {
        MDC.put(MDC_CORRELATION_ID_KEY, event.correlationId());
        log.info("Received InventoryFailedEvent for order ID: {}, reason: {}, CorrelationID: {}",
                event.orderId(), event.reason(), event.correlationId());
        try {
            orderService.updateOrderStatus(event.orderId(), OrderStatus.CANCELLED);
        } finally {
            MDC.remove(MDC_CORRELATION_ID_KEY);
        }
    }
}
