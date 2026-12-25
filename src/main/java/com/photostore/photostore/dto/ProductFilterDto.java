
package com.photostore.photostore.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductFilterDto {

    private String keyword;

    private String brand;

    private Long categoryId;

    @DecimalMin("0.00")
    private BigDecimal minPrice;

    @DecimalMin("0.00")
    private BigDecimal maxPrice;

    private Boolean inStock;

    private Boolean discounted;

    private String sortBy = "newest";

    @Min(0)
    private Integer page = 0;

    @Min(1)
    @Max(100)
    private Integer size = 12;
}
