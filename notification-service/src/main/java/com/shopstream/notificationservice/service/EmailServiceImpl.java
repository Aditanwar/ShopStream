package com.shopstream.notificationservice.service;

import com.shopstream.notificationservice.entity.NotificationLog;
import com.shopstream.notificationservice.event.OrderPlacedEvent;
import com.shopstream.notificationservice.exception.EmailSendException;
import com.shopstream.notificationservice.repository.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final NotificationLogRepository logRepository;

    @Value("${notification.from-email:noreply@shopstream.com}")
    private String fromEmail;

    @Override
    public void sendOrderConfirmationEmail(OrderPlacedEvent event) {
        String recipientEmail = "customer-" + event.customerId() + "@shopstream.com";
        log.info("Preparing order confirmation email for order ID: {}, recipient: {}", event.orderId(), recipientEmail);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(recipientEmail);
        message.setSubject("ShopStream Order Confirmation: #" + event.orderId());

        String body = String.format("""
                Dear Customer,
                
                Thank you for shopping at ShopStream! Your order has been placed.
                
                Order Summary:
                -----------------------------------
                Order ID: #%d
                Product ID: %d
                Quantity: %d
                Total Price: $%s
                Timestamp: %s
                -----------------------------------
                
                We will notify you once your order is confirmed and shipped.
                
                Best regards,
                ShopStream Team
                """,
                event.orderId(),
                event.productId(),
                event.quantity(),
                event.totalPrice().toString(),
                event.timestamp().toString());
        message.setText(body);

        try {
            mailSender.send(message);

            // Log success to Database
            NotificationLog successLog = NotificationLog.builder()
                    .orderId(event.orderId())
                    .recipientEmail(recipientEmail)
                    .status("SENT")
                    .build();
            logRepository.save(successLog);

            log.info("Email sent successfully for order ID: {}", event.orderId());
        } catch (Exception e) {
            log.error("Failed to send email for order ID: {}. Error: {}", event.orderId(), e.getMessage());

            // Log failure to Database
            NotificationLog failureLog = NotificationLog.builder()
                    .orderId(event.orderId())
                    .recipientEmail(recipientEmail)
                    .status("FAILED")
                    .errorMessage(e.getMessage())
                    .build();
            logRepository.save(failureLog);

            throw new EmailSendException("SMTP transmission failed", e);
        }
    }
}
