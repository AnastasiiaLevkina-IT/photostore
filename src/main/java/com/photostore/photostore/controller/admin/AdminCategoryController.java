
package com.photostore.photostore.controller.admin;

import com.photostore.photostore.entity.Category;
import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.exception.ResourceNotFoundException;
import com.photostore.photostore.service.CategoryService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/categories")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public String categories(Model model) {
        model.addAttribute("categories", categoryService.getAllCategories());
        return "admin/categories";
    }

    @GetMapping("/new")
    public String newCategory(Model model) {
        model.addAttribute("category", new Category());
        model.addAttribute("allCategories", categoryService.getAllActiveCategories());
        return "admin/category-form";
    }

    @GetMapping("/edit/{id}")
    public String editCategory(@PathVariable Long id, Model model) {
        model.addAttribute("category", categoryService.getCategory(id));
        model.addAttribute("allCategories", categoryService.getAllActiveCategories());
        return "admin/category-form";
    }

    @PostMapping("/save")
    public String saveCategory(
            @RequestParam(required = false) Long id,
            @RequestParam String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String image,
            @RequestParam(required = false) Long parentId,
            Model model
    ) {
        try {
            categoryService.saveCategory(
                    id, name, description, image, parentId
            );
            return "redirect:/admin/categories";

        } catch (BusinessException | ResourceNotFoundException ex) {
            Category category = id == null
                    ? new Category()
                    : categoryService.getCategory(id);

            category.setName(name);
            category.setDescription(description);
            category.setImage(image);

            if (parentId != null) {
                Category parent = new Category();
                parent.setId(parentId);
                category.setParent(parent);
            }

            model.addAttribute("category", category);
            model.addAttribute("allCategories", categoryService.getAllActiveCategories());
            model.addAttribute("error", ex.getMessage());

            return "admin/category-form";
        }
    }

    @PostMapping("/delete/{id}")
    public String deleteCategory(
            @PathVariable Long id,
            Model model
    ) {
        try {
            categoryService.deactivateCategory(id);
            return "redirect:/admin/categories";

        } catch (BusinessException ex) {
            model.addAttribute("categories", categoryService.getAllCategories());
            model.addAttribute("error", ex.getMessage());
            return "admin/categories";
        }
    }
}
