
package com.photostore.photostore.controller.admin;

import com.photostore.photostore.dto.ProductDto;
import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.service.CategoryService;
import com.photostore.photostore.service.ImageService;
import com.photostore.photostore.service.ProductService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequestMapping("/admin/products")
@RequiredArgsConstructor
public class AdminProductController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final ImageService imageService;

    @GetMapping
    public String products(Model model) {
        model.addAttribute("products", productService.getAllProducts());
        return "admin/products";
    }

    @GetMapping("/new")
    public String newProduct(Model model) {
        model.addAttribute("product", new ProductDto());
        addCategories(model);
        return "admin/product-from";
    }

    @GetMapping("/edit/{id}")
    public String editProduct(@PathVariable Long id, Model model) {
        model.addAttribute("product", productService.getProductById(id));
        addCategories(model);
        return "admin/product-from";
    }

    @PostMapping("/save")
    public String saveProduct(
            @Valid @ModelAttribute("product") ProductDto product,
            BindingResult bindingResult,
            @RequestParam(name = "imageFile", required = false)
            MultipartFile imageFile,
            Model model
    ) {

        if (bindingResult.hasErrors()) {
            addCategories(model);
            return "admin/product-from";
        }

        String oldImageUrl = null;
        String newImageUrl = null;

        try {
            if (product.getId() != null) {
                oldImageUrl = productService
                        .getProductById(product.getId())
                        .getImageUrl();
            }


            if (imageFile != null && !imageFile.isEmpty()) {
                newImageUrl = imageService.uploadProductImage(imageFile);
            }

            productService.saveProduct(product, newImageUrl);


            if (newImageUrl != null
                    && oldImageUrl != null
                    && !oldImageUrl.equals(newImageUrl)) {
                imageService.deleteProductImage(oldImageUrl);
            }

            return "redirect:/admin/products";

        } catch (BusinessException | IllegalArgumentException ex) {


            if (newImageUrl != null) {
                imageService.deleteProductImage(newImageUrl);
            }

            model.addAttribute("error", ex.getMessage());
            addCategories(model);
            return "admin/product-from";
        }
    }

    @PostMapping("/delete/{id}")
    public String deleteProduct(@PathVariable Long id) {

        productService.deleteProduct(id);
        return "redirect:/admin/products";
    }

    private void addCategories(Model model) {
        model.addAttribute(
                "categories",
                categoryService.getAllActiveCategories()
        );
    }
}
