
package com.photostore.photostore.controller.admin;

import com.photostore.photostore.enums.OrderStatus;
import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.service.OrderService;
import com.photostore.photostore.service.PaymentService;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.photostore.photostore.service.EmailService;

@Controller
@RequestMapping("/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;
    private final PaymentService paymentService;
    private final EmailService emailService;

    @GetMapping
    public String orders(
            @RequestParam(defaultValue = "0") int page,
            Model model
    ) {
        model.addAttribute(
                "orders",
                orderService.getAllOrders(
                        PageRequest.of(Math.max(page, 0), 20)
                )
        );

        model.addAttribute("statuses", OrderStatus.values());

        return "admin/orders";
    }

    @GetMapping("/{id}")
    public String orderDetails(
            @PathVariable Long id,
            Model model
    ) {
        model.addAttribute("order", orderService.getAdminOrder(id));
        model.addAttribute(
                "payments",
                paymentService.getPaymentsForAdmin(id)
        );

        return "admin/order-details";
    }


    @PostMapping("/{id}/status")
    public String updateStatus(
            @PathVariable Long id,
            @RequestParam OrderStatus status,
            RedirectAttributes redirectAttributes
    ) {
        try {
            var order = orderService.updateOrderStatus(id, status);

            emailService.notifyOrderStatusChanged(order);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Статус заказа обновлён"
            );

        } catch (BusinessException ex) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    ex.getMessage()
            );
        }

        return "redirect:/admin/orders";
    }

}
