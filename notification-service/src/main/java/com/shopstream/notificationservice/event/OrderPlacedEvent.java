package com.shopstream.notificationservice.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderPlacedEvent(
    String eventId,
    String correlationId,
    Long orderId,
    Long customerId,
    Long productId,
    Integer quantity,
    BigDecimal totalPrice,
    LocalDateTime timestamp
) {}
