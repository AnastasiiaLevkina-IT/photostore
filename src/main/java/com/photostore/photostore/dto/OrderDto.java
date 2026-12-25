
package com.photostore.photostore.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class OrderDto {

    private Long id;

    private String orderNumber;

    private Long userId;

    private String customerName;

    private String customerEmail;

    private List<CartItemDto> items = new ArrayList<>();

    private BigDecimal totalAmount;

    private String status;

    private String statusDisplay;

    private String paymentStatus;

    private String deliveryAddress;

    private String customerPhone;

    private String customerComment;

    private LocalDateTime createdAt;
}
