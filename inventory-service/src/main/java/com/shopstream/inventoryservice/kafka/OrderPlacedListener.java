package com.shopstream.inventoryservice.kafka;

import com.shopstream.inventoryservice.event.InventoryFailedEvent;
import com.shopstream.inventoryservice.event.InventoryUpdatedEvent;
import com.shopstream.inventoryservice.event.OrderPlacedEvent;
import com.shopstream.inventoryservice.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderPlacedListener {

    private final InventoryService inventoryService;
    private final InventoryEventPublisher eventPublisher;
    private static final String MDC_CORRELATION_ID_KEY = "correlationId";

    @KafkaListener(topics = "order.placed", groupId = "inventory-service-group")
    public void handleOrderPlaced(OrderPlacedEvent event) {
        MDC.put(MDC_CORRELATION_ID_KEY, event.correlationId());
        log.info("Received OrderPlacedEvent for order ID: {}, CorrelationID: {}", event.orderId(), event.correlationId());

        try {
            inventoryService.deductInventory(event.productId(), event.quantity(), event.eventId());

            // Publish Success Event
            InventoryUpdatedEvent successEvent = new InventoryUpdatedEvent(
                    UUID.randomUUID().toString(),
                    event.correlationId(),
                    event.orderId(),
                    event.productId(),
                    event.quantity(),
                    LocalDateTime.now()
            );
            eventPublisher.publishInventoryUpdated(successEvent);

        } catch (Exception e) {
            log.error("Failed to deduct inventory for order ID: {}. Error: {}", event.orderId(), e.getMessage());

            // Publish Failure Event
            InventoryFailedEvent failureEvent = new InventoryFailedEvent(
                    UUID.randomUUID().toString(),
                    event.correlationId(),
                    event.orderId(),
                    event.productId(),
                    event.quantity(),
                    e.getMessage(),
                    LocalDateTime.now()
            );
            eventPublisher.publishInventoryFailed(failureEvent);
        } finally {
            MDC.remove(MDC_CORRELATION_ID_KEY);
        }
    }
}
