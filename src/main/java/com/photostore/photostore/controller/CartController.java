
package com.photostore.photostore.controller;

import com.photostore.photostore.config.SecurityConfig;
import com.photostore.photostore.dto.CartDto;
import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.exception.ResourceNotFoundException;
import com.photostore.photostore.service.CartService;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public String cart(
            Authentication authentication,
            HttpSession session,
            Model model
    ) {
        CartDto cart;

        if (isAuthenticated(authentication)) {
            cart = cartService.getCart(authentication.getName());
        } else {
            cart = cartService.refreshGuestCart(getGuestCart(session));

            session.setAttribute(
                    SecurityConfig.GUEST_CART_SESSION_KEY,
                    cart
            );
        }

        model.addAttribute("cart", cart);
        return "cart";
    }

    @PostMapping("/add/{productId}")
    public String add(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") Integer quantity,
            Authentication authentication,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        try {
            if (isAuthenticated(authentication)) {
                cartService.addProduct(
                        authentication.getName(),
                        productId,
                        quantity
                );
            } else {
                CartDto cart = cartService.addGuestProduct(
                        getGuestCart(session),
                        productId,
                        quantity
                );

                session.setAttribute(
                        SecurityConfig.GUEST_CART_SESSION_KEY,
                        cart
                );
            }

            redirectAttributes.addFlashAttribute(
                    "cartSuccess",
                    "Товар добавлен в корзину."
            );

        } catch (BusinessException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute(
                    "cartError",
                    ex.getMessage()
            );
        }

        return "redirect:/cart";
    }

    @PostMapping("/update/{itemId}")
    public String update(
            @PathVariable Long itemId,
            @RequestParam Integer quantity,
            Authentication authentication,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        try {
            if (isAuthenticated(authentication)) {
                cartService.updateQuantity(
                        authentication.getName(),
                        itemId,
                        quantity
                );
            } else {
                CartDto cart = cartService.updateGuestQuantity(
                        getGuestCart(session),
                        itemId,
                        quantity
                );

                session.setAttribute(
                        SecurityConfig.GUEST_CART_SESSION_KEY,
                        cart
                );
            }

            redirectAttributes.addFlashAttribute(
                    "cartSuccess",
                    "Количество товара обновлено."
            );

        } catch (BusinessException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute(
                    "cartError",
                    ex.getMessage()
            );
        }

        return "redirect:/cart";
    }

    @PostMapping("/remove/{itemId}")
    public String remove(
            @PathVariable Long itemId,
            Authentication authentication,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        try {
            if (isAuthenticated(authentication)) {
                cartService.removeProduct(
                        authentication.getName(),
                        itemId
                );
            } else {
                CartDto cart = cartService.removeGuestProduct(
                        getGuestCart(session),
                        itemId
                );

                session.setAttribute(
                        SecurityConfig.GUEST_CART_SESSION_KEY,
                        cart
                );
            }

            redirectAttributes.addFlashAttribute(
                    "cartSuccess",
                    "Товар удалён из корзины."
            );

        } catch (BusinessException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute(
                    "cartError",
                    ex.getMessage()
            );
        }

        return "redirect:/cart";
    }

    @PostMapping("/clear")
    public String clear(
            Authentication authentication,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        if (isAuthenticated(authentication)) {
            cartService.clearCart(authentication.getName());
        } else {
            session.setAttribute(
                    SecurityConfig.GUEST_CART_SESSION_KEY,
                    cartService.clearGuestCart()
            );
        }

        redirectAttributes.addFlashAttribute(
                "cartSuccess",
                "Корзина очищена."
        );

        return "redirect:/cart";
    }

    private CartDto getGuestCart(HttpSession session) {
        Object value = session.getAttribute(
                SecurityConfig.GUEST_CART_SESSION_KEY
        );

        if (value instanceof CartDto cart) {
            return cart;
        }

        CartDto cart = cartService.createEmptyGuestCart();

        session.setAttribute(
                SecurityConfig.GUEST_CART_SESSION_KEY,
                cart
        );

        return cart;
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getName());
    }
}
