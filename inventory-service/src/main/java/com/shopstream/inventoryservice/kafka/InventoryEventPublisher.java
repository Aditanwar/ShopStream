package com.shopstream.inventoryservice.kafka;

import com.shopstream.inventoryservice.event.InventoryFailedEvent;
import com.shopstream.inventoryservice.event.InventoryUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class InventoryEventPublisher {
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishInventoryUpdated(InventoryUpdatedEvent event) {
        log.info("Publishing InventoryUpdatedEvent for order ID: {}, CorrelationID: {}", event.orderId(), event.correlationId());
        try {
            kafkaTemplate.send("inventory.updated", event.orderId().toString(), event)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish InventoryUpdatedEvent for order ID: {}", event.orderId(), ex);
                        } else {
                            log.debug("Successfully published InventoryUpdatedEvent for order ID: {}", event.orderId());
                        }
                    });
        } catch (Exception e) {
            log.error("Exception occurred while publishing InventoryUpdatedEvent for order ID: {}", event.orderId(), e);
        }
    }

    public void publishInventoryFailed(InventoryFailedEvent event) {
        log.info("Publishing InventoryFailedEvent for order ID: {}, CorrelationID: {}", event.orderId(), event.correlationId());
        try {
            kafkaTemplate.send("inventory.failed", event.orderId().toString(), event)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish InventoryFailedEvent for order ID: {}", event.orderId(), ex);
                        } else {
                            log.debug("Successfully published InventoryFailedEvent for order ID: {}", event.orderId());
                        }
                    });
        } catch (Exception e) {
            log.error("Exception occurred while publishing InventoryFailedEvent for order ID: {}", event.orderId(), e);
        }
    }
}
