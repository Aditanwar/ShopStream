package com.shopstream.orderservice.kafka;

import com.shopstream.orderservice.event.OrderPlacedEvent;
import com.shopstream.orderservice.exception.KafkaPublishException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventPublisher {
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishOrderPlaced(OrderPlacedEvent event) {
        log.info("Publishing OrderPlacedEvent for order ID: {}, CorrelationID: {}", event.orderId(), event.correlationId());
        try {
            kafkaTemplate.send("order.placed", event.orderId().toString(), event)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish OrderPlacedEvent for order ID: {}", event.orderId(), ex);
                        } else {
                            log.debug("Successfully published OrderPlacedEvent for order ID: {} to topic order.placed", event.orderId());
                        }
                    });
        } catch (Exception e) {
            log.error("Exception occurred while publishing OrderPlacedEvent for order ID: {}", event.orderId(), e);
            throw new KafkaPublishException("Failed to send order placed event to Kafka", e);
        }
    }
}
