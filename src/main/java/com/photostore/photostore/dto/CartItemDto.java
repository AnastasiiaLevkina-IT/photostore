
package com.photostore.photostore.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CartItemDto {

    private Long id;
    private Long productId;
    private String productName;
    private String productImage;
    private String brand;

    private BigDecimal price;
    private Integer quantity;
    private BigDecimal totalPrice;
    private Integer stockQuantity;

    private boolean available = true;
    private String availabilityMessage = "";
}
