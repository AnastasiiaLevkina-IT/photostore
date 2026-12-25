
package com.photostore.photostore.controller;

import com.photostore.photostore.enums.PaymentMethod;
import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.exception.ResourceNotFoundException;
import com.photostore.photostore.service.CartService;
import com.photostore.photostore.service.CheckoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/checkout")
@RequiredArgsConstructor
public class CheckoutController {

    private final CartService cartService;
    private final CheckoutService checkoutService;

    @GetMapping
    public String checkout(
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        try {
            var cart = cartService.getCart(authentication.getName());

            if (cart.getItems() == null || cart.getItems().isEmpty()) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Корзина пуста. Добавьте товары перед оформлением заказа."
                );
                return "redirect:/cart";
            }

            model.addAttribute("cart", cart);
            model.addAttribute("paymentMethods", PaymentMethod.values());

            return "checkout";

        } catch (BusinessException | ResourceNotFoundException e) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );
            return "redirect:/cart";
        }
    }

    @PostMapping
    public String createOrder(
            Authentication authentication,
            @RequestParam String deliveryAddress,
            @RequestParam String phone,
            @RequestParam PaymentMethod paymentMethod,
            @RequestParam(required = false, defaultValue = "") String customerComment,
            RedirectAttributes redirectAttributes
    ) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        if (deliveryAddress == null || deliveryAddress.isBlank()
                || deliveryAddress.length() > 500) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Укажите корректный адрес доставки."
            );
            return "redirect:/checkout";
        }

        if (phone == null || phone.isBlank() || phone.length() > 30) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Укажите корректный номер телефона."
            );
            return "redirect:/checkout";
        }

        if (customerComment != null && customerComment.length() > 2000) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Комментарий не должен превышать 2000 символов."
            );
            return "redirect:/checkout";
        }

        try {
            CheckoutService.CheckoutResult result =
                    checkoutService.createOrderAndPayment(
                            authentication.getName(),
                            deliveryAddress.trim(),
                            phone.trim(),
                            customerComment == null ? "" : customerComment.trim(),
                            paymentMethod
                    );

            if (result.cashOnDelivery()) {
                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Заказ успешно оформлен!"
                );
                return "redirect:/orders?created";
            }

            return "redirect:/payment/" + result.paymentId();

        } catch (BusinessException | ResourceNotFoundException e) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );
            return "redirect:/checkout";
        }
    }
}
