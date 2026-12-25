
package com.photostore.photostore.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductDto {

    private Long id;

    @NotBlank(message = "Введите название товара")
    @Size(max = 255)
    private String name;

    private String slug;

    @NotBlank(message = "Введите артикул")
    @Size(max = 100)
    private String sku;

    private String description;

    @NotBlank(message = "Укажите бренд")
    @Size(max = 100)
    private String brand;

    @NotNull(message = "Укажите цену")
    @DecimalMin(value = "0.01", message = "Цена должна быть больше нуля")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal price;

    @DecimalMin(value = "0.00")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal oldPrice;

    @Min(0)
    @Max(100)
    private Integer discountPercent = 0;

    @NotNull(message = "Укажите количество")
    @Min(0)
    private Integer stockQuantity;

    private String imageUrl;

    private String specifications;

    @NotNull(message = "Выберите категорию")
    private Long categoryId;

    private String categoryName;

    private Boolean featured = false;

    private Boolean active = true;

    private Integer popularity;


    public BigDecimal getCurrentPrice() {
        return price;
    }


    public boolean isDiscounted() {
        return discountPercent != null && discountPercent > 0;
    }


    public boolean isInStock() {
        return stockQuantity != null && stockQuantity > 0;
    }
}
