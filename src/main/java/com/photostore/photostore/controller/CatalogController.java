
package com.photostore.photostore.controller;

import com.photostore.photostore.dto.ProductFilterDto;
import com.photostore.photostore.service.CategoryService;
import com.photostore.photostore.service.ProductService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

@Controller
@RequestMapping("/catalog")
@RequiredArgsConstructor
public class CatalogController {

    private final ProductService productService;
    private final CategoryService categoryService;

    @GetMapping
    public String catalog(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "false") boolean inStock,
            @RequestParam(defaultValue = "false") boolean discounted,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            Model model
    ) {
        ProductFilterDto filter = new ProductFilterDto();

        filter.setKeyword(clean(keyword));
        filter.setCategoryId(categoryId);
        filter.setBrand(clean(brand));
        filter.setMinPrice(minPrice);
        filter.setMaxPrice(maxPrice);
        filter.setInStock(inStock);
        filter.setDiscounted(discounted);

        String safeSort = switch (sort) {
            case "popular", "priceAsc", "priceDesc", "newest" -> sort;
            default -> "newest";
        };

        int safePage = Math.max(page, 0);
        int safeSize = (size == 24 || size == 48) ? size : 12;

        filter.setSortBy(safeSort);
        filter.setPage(safePage);
        filter.setSize(safeSize);

        ProductFilterDto queryFilter = new ProductFilterDto();
        queryFilter.setKeyword(filter.getKeyword());
        queryFilter.setCategoryId(categoryId);
        queryFilter.setBrand(filter.getBrand());
        queryFilter.setInStock(inStock);
        queryFilter.setDiscounted(discounted);
        queryFilter.setSortBy(safeSort);
        queryFilter.setPage(safePage);
        queryFilter.setSize(safeSize);

        String filterError = null;

        if ((minPrice != null && minPrice.compareTo(BigDecimal.ZERO) < 0)
                || (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) < 0)) {
            filterError = "Цена не может быть отрицательной.";
        } else if (minPrice != null && maxPrice != null
                && minPrice.compareTo(maxPrice) > 0) {
            filterError = "Минимальная цена не может быть больше максимальной.";
        } else {
            queryFilter.setMinPrice(minPrice);
            queryFilter.setMaxPrice(maxPrice);
        }

        Page<?> products = productService.getProducts(queryFilter);


        if (products.getTotalPages() > 0
                && safePage >= products.getTotalPages()) {
            filter.setPage(products.getTotalPages() - 1);
            queryFilter.setPage(products.getTotalPages() - 1);
            products = productService.getProducts(queryFilter);
        }

        int totalPages = products.getTotalPages();
        int pageStart = Math.max(0, products.getNumber() - 2);
        int pageEnd = Math.min(totalPages - 1, products.getNumber() + 2);

        model.addAttribute("products", products);
        model.addAttribute(
                "categories",
                categoryService.getAllActiveCategories()
        );
        model.addAttribute("filter", filter);
        model.addAttribute("currentSort", safeSort);
        model.addAttribute("pageStart", pageStart);
        model.addAttribute("pageEnd", pageEnd);
        model.addAttribute("filterError", filterError);

        return "catalog";
    }

    private String clean(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }
}
