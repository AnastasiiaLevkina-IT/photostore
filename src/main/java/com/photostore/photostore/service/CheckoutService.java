
package com.photostore.photostore.service;

import com.photostore.photostore.dto.OrderDto;
import com.photostore.photostore.dto.PaymentDto;
import com.photostore.photostore.entity.Payment;
import com.photostore.photostore.enums.PaymentMethod;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final OrderService orderService;
    private final PaymentService paymentService;

    @Transactional
    public CheckoutResult createOrderAndPayment(
            String email,
            String deliveryAddress,
            String customerPhone,
            String customerComment,
            PaymentMethod paymentMethod
    ) {
        OrderDto order = orderService.createOrder(
                email,
                deliveryAddress,
                customerPhone,
                customerComment
        );

        PaymentDto paymentDto = new PaymentDto();
        paymentDto.setOrderId(order.getId());
        paymentDto.setPaymentMethod(paymentMethod);

        Payment payment = paymentService.createPayment(email, paymentDto);

        return new CheckoutResult(
                order.getId(),
                payment.getId(),
                paymentMethod == PaymentMethod.CASH_ON_DELIVERY
        );
    }

    public record CheckoutResult(
            Long orderId,
            Long paymentId,
            boolean cashOnDelivery
    ) {
    }
}
