package com.shopstream.notificationservice.service;

import com.shopstream.notificationservice.event.OrderPlacedEvent;

public interface EmailService {
    void sendOrderConfirmationEmail(OrderPlacedEvent event);
}
