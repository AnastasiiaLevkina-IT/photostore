
package com.photostore.photostore.controller;

import com.photostore.photostore.dto.OrderDto;
import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.service.EmailService;
import com.photostore.photostore.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final EmailService emailService;

    @GetMapping
    public String orders(
            @RequestParam(defaultValue = "0") int page,
            Authentication authentication,
            Model model
    ) {
        Page<OrderDto> orders = orderService.getUserOrders(
                authentication.getName(),
                Math.max(page, 0),
                10
        );

        model.addAttribute("orders", orders);

        return "account/orders";
    }

    @GetMapping("/{orderId}")
    public String orderDetails(
            @PathVariable Long orderId,
            Authentication authentication,
            Model model
    ) {
        OrderDto order = orderService.getUserOrder(
                orderId,
                authentication.getName()
        );

        model.addAttribute("order", order);

        return "account/order-details";
    }

    @PostMapping("/{orderId}/cancel")
    public String cancelOrder(
            @PathVariable Long orderId,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {
        try {
            OrderDto order = orderService.cancelUserOrder(
                    orderId,
                    authentication.getName()
            );

            emailService.notifyOrderStatusChanged(order);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Заказ успешно отменён"
            );

        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );
        }

        return "redirect:/orders/" + orderId;
    }
}
