
package com.photostore.photostore.controller;

import com.photostore.photostore.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/product")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping("/{slug}")
    public String product(@PathVariable String slug, Model model) {
        model.addAttribute("product", productService.getProductBySlug(slug));
        return "product";
    }
}
