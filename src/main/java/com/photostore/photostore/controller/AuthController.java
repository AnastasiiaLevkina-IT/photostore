
package com.photostore.photostore.controller;

import com.photostore.photostore.dto.UserRegistrationDto;
import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.exception.ResourceNotFoundException;
import com.photostore.photostore.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute(
                "registrationDto",
                new UserRegistrationDto()
        );
        return "register";
    }

    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute("registrationDto")
            UserRegistrationDto dto,
            BindingResult result
    ) {

        if (result.hasErrors()) {
            return "register";
        }

        try {
            userService.register(dto);
            return "redirect:/login?registered";

        } catch (BusinessException | ResourceNotFoundException ex) {
            result.reject("registration.error", ex.getMessage());
            return "register";
        }
    }

    @GetMapping("/403")
    public String accessDenied() {
        return "403";
    }
}
