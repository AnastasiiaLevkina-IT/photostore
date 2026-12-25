
package com.photostore.photostore.controller;

import com.photostore.photostore.dto.UserProfileDto;
import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import com.photostore.photostore.service.PaymentService;

@Controller
@RequestMapping("/account")
@RequiredArgsConstructor
public class AccountController {

    private final PaymentService paymentService;

    private final UserService userService;

    @GetMapping
    public String profile(
            Authentication authentication,
            Model model
    ) {
        model.addAttribute(
                "profile",
                userService.getProfile(authentication.getName())
        );

        return "account/profile";
    }

    @GetMapping("/payments")
    public String payments(
            Authentication authentication,
            Model model
    ) {
        model.addAttribute(
                "payments",
                paymentService.getUserPayments(authentication.getName())
        );

        return "account/payments";
    }

    @PostMapping("/update")
    public String updateProfile(
            @Valid @ModelAttribute("profile") UserProfileDto dto,
            BindingResult result,
            Authentication authentication,
            Model model
    ) {
        if (result.hasErrors()) {
            return "account/profile";
        }

        try {
            userService.updateProfile(
                    authentication.getName(),
                    dto
            );

            return "redirect:/account?updated";

        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());

            return "account/profile";
        }
    }
}
