
package com.photostore.photostore.controller;

import com.photostore.photostore.dto.PaymentDto;
import com.photostore.photostore.entity.Payment;
import com.photostore.photostore.enums.OrderStatus;
import com.photostore.photostore.enums.PaymentMethod;
import com.photostore.photostore.enums.PaymentStatus;
import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.service.PaymentService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping("/{paymentId}")
    public String paymentPage(
            @PathVariable Long paymentId,
            Authentication authentication,
            Model model
    ) {
        Payment payment = paymentService.getPaymentForUser(
                authentication.getName(),
                paymentId
        );

        model.addAttribute("payment", payment);
        model.addAttribute("paymentId", paymentId);

        return "payment";
    }

    @PostMapping("/{paymentId}/simulate")
    public String simulatePayment(
            @PathVariable Long paymentId,
            @RequestParam(defaultValue = "true") boolean success,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {
        try {
            if (success) {
                paymentService.simulateSuccessfulPayment(
                        authentication.getName(),
                        paymentId
                );

                redirectAttributes.addFlashAttribute(
                        "success",
                        "Оплата успешно выполнена!"
                );

                return "redirect:/orders?paid";
            }

            paymentService.simulateFailedPayment(
                    authentication.getName(),
                    paymentId
            );

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Оплата не прошла. Вы можете попробовать ещё раз."
            );

            return "redirect:/payment/" + paymentId;

        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            return "redirect:/payment/" + paymentId;
        }
    }

    @PostMapping("/{paymentId}/retry")
    public String retryPayment(
            @PathVariable Long paymentId,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {
        try {
            String email = authentication.getName();

            Payment oldPayment = paymentService.getPaymentForUser(
                    email,
                    paymentId
            );

            if (oldPayment.getPaymentStatus() != PaymentStatus.FAILED) {
                throw new BusinessException(
                        "Повторить можно только неудачный платёж"
                );
            }

            if (oldPayment.getPaymentMethod()
                    == PaymentMethod.CASH_ON_DELIVERY) {
                throw new BusinessException(
                        "Для этого способа оплаты повторная оплата не требуется"
                );
            }

            if (oldPayment.getOrder().getStatus() != OrderStatus.NEW) {
                throw new BusinessException(
                        "Повторная оплата для этого заказа недоступна"
                );
            }

            PaymentDto paymentDto = new PaymentDto();

            paymentDto.setOrderId(oldPayment.getOrder().getId());
            paymentDto.setPaymentMethod(
                    oldPayment.getPaymentMethod()
            );

            Payment newPayment = paymentService.createPayment(
                    email,
                    paymentDto
            );

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Создан новый платёж. Завершите оплату."
            );

            return "redirect:/payment/" + newPayment.getId();

        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );

            return "redirect:/payment/" + paymentId;
        }
    }
}
