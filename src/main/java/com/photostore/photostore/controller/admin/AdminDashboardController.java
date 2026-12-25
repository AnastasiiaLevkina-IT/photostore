
package com.photostore.photostore.controller.admin;

import com.photostore.photostore.service.CategoryService;
import com.photostore.photostore.service.ProductService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final ProductService productService;
    private final CategoryService categoryService;

    @GetMapping
    public String dashboard(Model model) {
        var products = productService.getAllProducts();
        var categories = categoryService.getAllCategories();

        model.addAttribute("products", products);
        model.addAttribute("categories", categories);
        model.addAttribute("featuredProducts",
                productService.getFeaturedProducts());

        model.addAttribute("productCount", products.size());
        model.addAttribute("categoryCount", categories.size());

        return "admin/dashboard";
    }
}
