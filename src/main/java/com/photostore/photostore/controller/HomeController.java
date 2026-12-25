
package com.photostore.photostore.controller;

import com.photostore.photostore.service.CategoryService;
import com.photostore.photostore.service.ProductService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final ProductService productService;
    private final CategoryService categoryService;

    @GetMapping("/")
    public String home(Model model) {

        model.addAttribute(
                "featuredProducts",
                productService.getFeaturedProducts()
        );

        model.addAttribute(
                "popularProducts",
                productService.getPopularProducts()
        );

        model.addAttribute(
                "categories",
                categoryService.getMainCategories()
        );

        return "home";
    }
}
