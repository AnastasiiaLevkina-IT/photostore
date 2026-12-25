
package com.photostore.photostore.dto;

import com.photostore.photostore.enums.PaymentMethod;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PaymentDto {

    @NotNull(message = "Выберите способ оплаты")
    private PaymentMethod paymentMethod;

    @NotNull(message = "Не указан заказ")
    private Long orderId;
}
