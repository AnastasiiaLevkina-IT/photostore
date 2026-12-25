
package com.photostore.photostore.service;

import com.photostore.photostore.dto.OrderDto;

import com.photostore.photostore.entity.*;

import com.photostore.photostore.enums.OrderStatus;
import com.photostore.photostore.enums.PaymentStatus;

import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.exception.ResourceNotFoundException;

import com.photostore.photostore.repository.*;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.photostore.photostore.enums.PaymentMethod;
import java.time.LocalDateTime;

import com.photostore.photostore.dto.CartItemDto;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;


    @Transactional
    public OrderDto createOrder(
            String email,
            String deliveryAddress,
            String customerPhone,
            String customerComment
    ) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Пользователь не найден"
                        )
                );

        if (deliveryAddress == null ||
                deliveryAddress.isBlank()) {

            throw new BusinessException(
                    "Укажите адрес доставки"
            );
        }

        if (customerPhone == null ||
                customerPhone.isBlank()) {

            throw new BusinessException(
                    "Укажите телефон"
            );
        }

        Cart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Корзина не найдена"
                        )
                );

        List<CartItem> cartItems =
                cartItemRepository.findByCartId(cart.getId());

        if (cartItems.isEmpty()) {
            throw new BusinessException(
                    "Корзина пуста"
            );
        }

        Order order = new Order();

        order.setOrderNumber(generateOrderNumber());
        order.setUser(user);

        order.setDeliveryAddress(deliveryAddress.trim());
        order.setCustomerPhone(customerPhone.trim());
        order.setCustomerComment(customerComment);

        order.setStatus(OrderStatus.NEW);
        order.setPaymentStatus(PaymentStatus.PENDING);

        BigDecimal totalAmount = BigDecimal.ZERO;

        List<OrderItem> orderItems = new ArrayList<>();


        for (CartItem cartItem : cartItems) {

            Product product = productRepository
                    .findByIdForUpdate(
                            cartItem.getProduct().getId()
                    )
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Товар больше не существует"
                            )
                    );

            int quantity = cartItem.getQuantity();

            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new BusinessException(
                        "Товар " + product.getName() +
                                " больше недоступен"
                );
            }

            if (product.getStockQuantity() < quantity) {
                throw new BusinessException(
                        "Недостаточно товара на складе: " +
                                product.getName()
                );
            }

            BigDecimal price = product.getPrice();

            BigDecimal itemTotal = price.multiply(
                    BigDecimal.valueOf(quantity)
            );

            totalAmount = totalAmount.add(itemTotal);

            OrderItem orderItem = new OrderItem();

            orderItem.setOrder(order);
            orderItem.setProduct(product);


            orderItem.setProductName(product.getName());
            orderItem.setProductSku(product.getSku());

            orderItem.setQuantity(quantity);
            orderItem.setPrice(price);
            orderItem.setTotalPrice(itemTotal);

            orderItems.add(orderItem);

        }

        order.setTotalAmount(totalAmount);

        order.setItems(orderItems);

        Order savedOrder = orderRepository.save(order);


        return mapToDto(savedOrder);
    }


    private String generateOrderNumber() {

        return "PS-" +
                UUID.randomUUID()
                        .toString()
                        .substring(0, 12)
                        .toUpperCase();
    }


    @Transactional(readOnly = true)
    public OrderDto getUserOrder(
            Long orderId,
            String email
    ) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Пользователь не найден"
                        )
                );

        Order order = orderRepository
                .findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Заказ не найден"
                        )
                );

        return mapToDto(order);
    }


    @Transactional(readOnly = true)
    public OrderDto mapToDto(Order order) {

        OrderDto dto = new OrderDto();

        dto.setId(order.getId());
        dto.setOrderNumber(order.getOrderNumber());

        dto.setUserId(order.getUser().getId());

        dto.setCustomerName(
                order.getUser().getFirstName() + " " +
                        order.getUser().getLastName()
        );

        dto.setCustomerEmail(
                order.getUser().getEmail()
        );

        dto.setTotalAmount(order.getTotalAmount());

        List<CartItemDto> itemDtos = new ArrayList<>();

        for (OrderItem item : order.getItems()) {

            CartItemDto itemDto = new CartItemDto();

            itemDto.setId(item.getId());
            itemDto.setProductId(
                    item.getProduct() != null
                            ? item.getProduct().getId()
                            : null
            );

            itemDto.setProductName(item.getProductName());
            itemDto.setPrice(item.getPrice());
            itemDto.setQuantity(item.getQuantity());
            itemDto.setTotalPrice(item.getTotalPrice());

            if (item.getProduct() != null) {
                itemDto.setProductImage(item.getProduct().getImageUrl());
                itemDto.setBrand(item.getProduct().getBrand());
            }

            itemDtos.add(itemDto);
        }

        dto.setItems(itemDtos);

        dto.setStatus(order.getStatus().name());

        dto.setStatusDisplay(
                getStatusDisplay(order.getStatus())
        );

        dto.setPaymentStatus(
                order.getPaymentStatus().name()
        );

        dto.setDeliveryAddress(
                order.getDeliveryAddress()
        );

        dto.setCustomerPhone(
                order.getCustomerPhone()
        );

        dto.setCustomerComment(
                order.getCustomerComment()
        );

        dto.setCreatedAt(order.getCreatedAt());

        return dto;
    }



    private String getStatusDisplay(OrderStatus status) {

        return switch (status) {
            case NEW -> "Новый";
            case PAID -> "Оплачен";
            case PROCESSING -> "В сборке";
            case SHIPPED -> "Отправлен";
            case DELIVERED -> "Доставлен";
            case CANCELLED -> "Отменён";
        };
    }



    @Transactional(readOnly = true)
    public Page<OrderDto> getUserOrders(
            String email,
            int page,
            int size
    ) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Пользователь не найден"
                        )
                );

        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.max(1, Math.min(size, 50)),
                Sort.by(
                        Sort.Direction.DESC,
                        "createdAt"
                )
        );

        return orderRepository
                .findByUserIdOrderByCreatedAtDesc(
                        user.getId(),
                        pageable
                )
                .map(this::mapToDto);
    }


    @Transactional
    public OrderDto cancelUserOrder(Long orderId, String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Пользователь не найден")
                );

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Заказ не найден")
                );

        if (!order.getUser().getId().equals(user.getId())) {
            throw new BusinessException("Нет доступа к этому заказу");
        }

        if (order.getStatus() != OrderStatus.NEW) {
            throw new BusinessException(
                    "Можно отменить только новый заказ"
            );
        }

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BusinessException(
                    "Оплаченный заказ нельзя отменить этим способом"
            );
        }

        if (order.getPaymentStatus() == PaymentStatus.REFUNDED) {
            throw new BusinessException(
                    "Платёж уже возвращён"
            );
        }

        if (order.isInventoryCommitted()) {

            for (OrderItem item : order.getItems()) {

                if (item.getProduct() == null) {
                    throw new BusinessException(
                            "Не удалось вернуть товар на склад: "
                                    + item.getProductName()
                    );
                }

                Product product = productRepository.findByIdForUpdate(
                        item.getProduct().getId()
                ).orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Товар не найден: " + item.getProductName()
                        )
                );

                product.setStockQuantity(
                        product.getStockQuantity() + item.getQuantity()
                );

                productRepository.save(product);
            }

            order.setInventoryCommitted(false);
        }

        order.getPayments().stream()
                .filter(payment ->
                        payment.getPaymentStatus() == PaymentStatus.PENDING
                )
                .forEach(payment ->
                        payment.setPaymentStatus(PaymentStatus.FAILED)
                );

        order.setStatus(OrderStatus.CANCELLED);

        orderRepository.save(order);

        return mapToDto(order);
    }


    @Transactional
    public OrderDto updateOrderStatus(
            Long orderId,
            OrderStatus newStatus
    ) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Заказ не найден")
                );

        if (newStatus == null) {
            throw new BusinessException("Не указан новый статус");
        }

        if (newStatus == OrderStatus.CANCELLED) {

            if (order.getStatus() != OrderStatus.NEW
                    && order.getStatus() != OrderStatus.PROCESSING) {
                throw new BusinessException(
                        "Этот заказ уже нельзя отменить"
                );
            }

            if (order.getPaymentStatus() == PaymentStatus.PAID
                    || order.getPaymentStatus() == PaymentStatus.REFUNDED) {
                throw new BusinessException(
                        "Оплаченный заказ нельзя отменить без возврата денег"
                );
            }

            if (order.isInventoryCommitted()) {
                for (OrderItem item : order.getItems()) {

                    if (item.getProduct() == null) {
                        throw new BusinessException(
                                "Не удалось вернуть товар на склад: "
                                        + item.getProductName()
                        );
                    }

                    Product product = productRepository.findByIdForUpdate(
                            item.getProduct().getId()
                    ).orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Товар не найден: " + item.getProductName()
                            )
                    );

                    product.setStockQuantity(
                            product.getStockQuantity() + item.getQuantity()
                    );

                    productRepository.save(product);
                }

                order.setInventoryCommitted(false);
            }

            order.getPayments().stream()
                    .filter(payment ->
                            payment.getPaymentStatus() == PaymentStatus.PENDING
                    )
                    .forEach(payment ->
                            payment.setPaymentStatus(PaymentStatus.FAILED)
                    );

            order.setStatus(OrderStatus.CANCELLED);

            orderRepository.save(order);

            return mapToDto(order);
        }

        boolean cashOnDelivery = order.getPayments()
                .stream()
                .anyMatch(payment ->
                        payment.getPaymentMethod() == PaymentMethod.CASH_ON_DELIVERY
                );

        OrderStatus current = order.getStatus();


        boolean validTransition = switch (current) {
            case NEW -> newStatus == OrderStatus.PAID
                    || (cashOnDelivery && newStatus == OrderStatus.PROCESSING);

            case PAID -> newStatus == OrderStatus.PROCESSING;

            case PROCESSING -> newStatus == OrderStatus.SHIPPED;

            case SHIPPED -> newStatus == OrderStatus.DELIVERED;

            case DELIVERED, CANCELLED -> false;
        };


        if (!validTransition) {
            throw new BusinessException(
                    "Недопустимый переход статуса заказа"
            );
        }

        if (newStatus == OrderStatus.PAID
                && order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new BusinessException(
                    "Нельзя отметить неоплаченный заказ как оплаченный"
            );
        }

        if (newStatus == OrderStatus.DELIVERED && cashOnDelivery) {
            order.setPaymentStatus(PaymentStatus.PAID);

            order.getPayments().stream()
                    .filter(payment ->
                            payment.getPaymentMethod() == PaymentMethod.CASH_ON_DELIVERY
                    )
                    .filter(payment ->
                            payment.getPaymentStatus() == PaymentStatus.PENDING
                    )
                    .forEach(payment -> {
                        payment.setPaymentStatus(PaymentStatus.PAID);
                        payment.setPaidAt(LocalDateTime.now());
                        payment.setTransactionId("COD-" + order.getOrderNumber());
                    });
        }

        order.setStatus(newStatus);

        return mapToDto(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderDto> getAllOrders(Pageable pageable) {

        return orderRepository
                .findAllByOrderByCreatedAtDesc(pageable)
                .map(this::mapToDto);
    }

    @Transactional(readOnly = true)
    public OrderDto getAdminOrder(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Заказ не найден")
                );

        return mapToDto(order);
    }
}
