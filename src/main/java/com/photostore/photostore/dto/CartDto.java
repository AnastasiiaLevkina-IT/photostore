
package com.photostore.photostore.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class CartDto {

    private Long id;

    private List<CartItemDto> items = new ArrayList<>();

    private Integer totalQuantity;

    private BigDecimal totalAmount;

    private BigDecimal discountAmount;

    private BigDecimal finalAmount;

    private boolean canCheckout;

}
