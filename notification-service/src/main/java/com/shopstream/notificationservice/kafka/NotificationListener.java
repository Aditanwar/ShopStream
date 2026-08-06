package com.shopstream.notificationservice.kafka;

import com.shopstream.notificationservice.event.OrderPlacedEvent;
import com.shopstream.notificationservice.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationListener {

    private final EmailService emailService;
    private static final String MDC_CORRELATION_ID_KEY = "correlationId";

    @KafkaListener(topics = "order.placed", groupId = "notification-service-group")
    public void handleOrderPlaced(OrderPlacedEvent event) {
        MDC.put(MDC_CORRELATION_ID_KEY, event.correlationId());
        log.info("Received OrderPlacedEvent in notification listener. Order ID: {}, CorrelationID: {}",
                event.orderId(), event.correlationId());
        try {
            emailService.sendOrderConfirmationEmail(event);
        } finally {
            MDC.remove(MDC_CORRELATION_ID_KEY);
        }
    }
}
