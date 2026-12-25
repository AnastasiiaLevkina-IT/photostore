
package com.photostore.photostore.service;

import com.photostore.photostore.dto.PaymentDto;
import com.photostore.photostore.entity.*;

import com.photostore.photostore.enums.OrderStatus;
import com.photostore.photostore.enums.PaymentMethod;
import com.photostore.photostore.enums.PaymentStatus;

import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.exception.ResourceNotFoundException;

import com.photostore.photostore.repository.*;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;

    @Transactional
    public Payment createPayment(String email, PaymentDto dto) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Пользователь не найден")
                );

        Order order = orderRepository.findByIdForUpdate(dto.getOrderId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Заказ не найден")
                );

        if (!order.getUser().getId().equals(user.getId())) {
            throw new BusinessException("Нет доступа к этому заказу");
        }

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BusinessException("Заказ уже оплачен");
        }

        if (order.isInventoryCommitted()) {
            throw new BusinessException(
                    "Товары этого заказа уже зарезервированы"
            );
        }

        if (paymentRepository.existsByOrderIdAndPaymentStatus(
                order.getId(), PaymentStatus.PENDING)) {
            throw new BusinessException(
                    "Для этого заказа уже существует ожидающий платёж"
            );
        }

        PaymentMethod method = dto.getPaymentMethod();

        if (method == null) {
            throw new BusinessException("Выберите способ оплаты");
        }

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setPaymentMethod(method);
        payment.setPaymentStatus(PaymentStatus.PENDING);
        payment.setAmount(order.getTotalAmount());

        Payment savedPayment = paymentRepository.save(payment);

        if (method == PaymentMethod.CASH_ON_DELIVERY) {
            commitInventory(order);
        }

        return savedPayment;
    }

    @Transactional(readOnly = true)
    public Payment getPaymentForUser(String email, Long paymentId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Пользователь не найден")
                );

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Платёж не найден")
                );

        if (!payment.getOrder().getUser().getId().equals(user.getId())) {
            throw new BusinessException("Нет доступа к этому платежу");
        }

        return payment;
    }

    @Transactional
    public Payment simulateSuccessfulPayment(
            String email,
            Long paymentId
    ) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Пользователь не найден")
                );

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Платёж не найден")
                );

        Order order = orderRepository.findByIdForUpdate(
                payment.getOrder().getId()
        ).orElseThrow(() ->
                new ResourceNotFoundException("Заказ не найден")
        );

        checkOwnership(order, user);

        if (payment.getPaymentMethod() == PaymentMethod.CASH_ON_DELIVERY) {
            throw new BusinessException(
                    "Оплата при получении не требует онлайн-подтверждения"
            );
        }

        if (payment.getPaymentStatus() == PaymentStatus.PAID
                || order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BusinessException("Платёж уже выполнен");
        }

        if (payment.getPaymentStatus() != PaymentStatus.PENDING) {
            throw new BusinessException(
                    "Этот платёж больше нельзя подтвердить. Создайте новый."
            );
        }

        commitInventory(order);

        payment.setPaymentStatus(PaymentStatus.PAID);
        payment.setTransactionId(
                "DEMO-" + UUID.randomUUID()
                        .toString()
                        .substring(0, 12)
        );
        payment.setPaidAt(LocalDateTime.now());

        order.setPaymentStatus(PaymentStatus.PAID);
        order.setStatus(OrderStatus.PAID);

        orderRepository.save(order);

        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment simulateFailedPayment(
            String email,
            Long paymentId
    ) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Пользователь не найден")
                );

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Платёж не найден")
                );

        Order order = orderRepository.findByIdForUpdate(
                payment.getOrder().getId()
        ).orElseThrow(() ->
                new ResourceNotFoundException("Заказ не найден")
        );

        checkOwnership(order, user);

        if (payment.getPaymentMethod() == PaymentMethod.CASH_ON_DELIVERY) {
            throw new BusinessException(
                    "Для оплаты при получении это действие недоступно"
            );
        }

        if (payment.getPaymentStatus() != PaymentStatus.PENDING) {
            throw new BusinessException(
                    "Статус этого платежа уже нельзя изменить"
            );
        }

        payment.setPaymentStatus(PaymentStatus.FAILED);

        return paymentRepository.save(payment);
    }

    private void commitInventory(Order order) {

        if (order.isInventoryCommitted()) {
            return;
        }

        for (OrderItem item : order.getItems()) {

            if (item.getProduct() == null) {
                throw new BusinessException(
                        "Один из товаров заказа больше не существует"
                );
            }

            Product product = productRepository.findByIdForUpdate(
                    item.getProduct().getId()
            ).orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Товар больше не существует: " + item.getProductName()
                    )
            );

            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new BusinessException(
                        "Товар больше недоступен: " + product.getName()
                );
            }

            if (product.getStockQuantity() < item.getQuantity()) {
                throw new BusinessException(
                        "Недостаточно товара на складе: " + product.getName()
                );
            }

            product.setStockQuantity(
                    product.getStockQuantity() - item.getQuantity()
            );

            productRepository.save(product);
        }

        order.setInventoryCommitted(true);
        orderRepository.save(order);

        cartRepository.findByUserId(order.getUser().getId())
                .ifPresent(cart ->
                        cartItemRepository.deleteByCartId(cart.getId())
                );
    }

    private void checkOwnership(Order order, User user) {
        if (!order.getUser().getId().equals(user.getId())) {
            throw new BusinessException("Нет доступа к этому заказу");
        }
    }

    @Transactional(readOnly = true)
    public List<Payment> getUserPayments(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Пользователь не найден")
                );

        return paymentRepository.findAllByUserId(user.getId());
    }
    @Transactional(readOnly = true)
    public List<Payment> getPaymentsForAdmin(Long orderId) {

        if (!orderRepository.existsById(orderId)) {
            throw new ResourceNotFoundException("Заказ не найден");
        }

        return paymentRepository.findByOrderId(orderId);
    }
}
