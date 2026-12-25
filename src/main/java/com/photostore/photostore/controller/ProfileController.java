package com.photostore.photostore.controller;

import com.photostore.photostore.dto.UserProfileDto;
import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/account")
@RequiredArgsConstructor
public class ProfileController {

    private final UserService userService;

    @GetMapping("/profile")
    public String profile(
            Authentication authentication,
            Model model
    ) {
        UserProfileDto profile =
                userService.getProfile(authentication.getName());

        model.addAttribute("profile", profile);

        return "account/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(
            @ModelAttribute("profile") UserProfileDto dto,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {
        try {
            userService.updateProfile(authentication.getName(), dto);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Профиль успешно обновлён"
            );

            return "redirect:/account/profile";

        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );

            return "redirect:/account/profile";
        }
    }
}