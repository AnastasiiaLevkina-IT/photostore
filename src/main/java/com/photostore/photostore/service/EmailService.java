
package com.photostore.photostore.service;

import com.photostore.photostore.dto.OrderDto;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.mail.enabled:false}")
    private boolean enabled;

    @Value("${app.mail.from:no-reply@photostore.local}")
    private String from;

    public void notifyOrderCreated(OrderDto order) {
        eventPublisher.publishEvent(
                new OrderEmailEvent(order, true)
        );
    }

    public void notifyOrderStatusChanged(OrderDto order) {
        eventPublisher.publishEvent(
                new OrderEmailEvent(order, false)
        );
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT,
            fallbackExecution = true
    )
    public void handleOrderEmail(OrderEmailEvent event) {

        if (!enabled) {
            return;
        }

        OrderDto order = event.order();

        if (order.getCustomerEmail() == null
                || order.getCustomerEmail().isBlank()) {
            return;
        }

        String subject;
        String body;

        if (event.created()) {
            subject = "PhotoStore — заказ " + order.getOrderNumber();

            body = """
                    Здравствуйте, %s!

                    Ваш заказ успешно оформлен.

                    Номер заказа: %s
                    Сумма: %s EUR
                    Статус: %s

                    Адрес доставки: %s
                    Телефон: %s

                    Спасибо за покупку!
                    Команда PhotoStore
                    """.formatted(
                    safe(order.getCustomerName()),
                    safe(order.getOrderNumber()),
                    order.getTotalAmount(),
                    safe(order.getStatusDisplay()),
                    safe(order.getDeliveryAddress()),
                    safe(order.getCustomerPhone())
            );

        } else {
            subject = "PhotoStore — изменён статус заказа "
                    + order.getOrderNumber();

            body = """
                    Здравствуйте, %s!

                    Статус вашего заказа изменён.

                    Номер заказа: %s
                    Новый статус: %s
                    Статус оплаты: %s

                    Спасибо, что выбираете PhotoStore!
                    """.formatted(
                    safe(order.getCustomerName()),
                    safe(order.getOrderNumber()),
                    safe(order.getStatusDisplay()),
                    safe(order.getPaymentStatus())
            );
        }

        send(order.getCustomerEmail(), subject, body);
    }

    private void send(String recipient, String subject, String body) {

        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    false,
                    StandardCharsets.UTF_8.name()
            );

            helper.setFrom(from);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(body, false);

            mailSender.send(message);

        } catch (Exception ex) {
            System.err.println(
                    "PhotoStore: ошибка отправки письма: "
                            + ex.getMessage()
            );
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    public record OrderEmailEvent(OrderDto order, boolean created) {
    }
}
