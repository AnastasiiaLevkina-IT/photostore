
package com.photostore.photostore.service;

import com.photostore.photostore.entity.Category;
import com.photostore.photostore.exception.BusinessException;
import com.photostore.photostore.exception.ResourceNotFoundException;
import com.photostore.photostore.repository.CategoryRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<Category> getMainCategories() {
        return categoryRepository.findByParentIsNullAndActiveTrue();
    }

    @Transactional(readOnly = true)
    public List<Category> getSubcategories(Long parentId) {
        return categoryRepository.findByParentIdAndActiveTrue(parentId);
    }

    @Transactional(readOnly = true)
    public Category getCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Категория не найдена"));
    }

    @Transactional(readOnly = true)
    public List<Category> getAllActiveCategories() {
        return categoryRepository.findByActiveTrue();
    }

    @Transactional(readOnly = true)
    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    @Transactional
    public Category saveCategory(
            Long id,
            String name,
            String description,
            String image,
            Long parentId
    ) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("Введите название категории");
        }

        String normalizedName = name.trim();

        Category category = id == null
                ? new Category()
                : getCategory(id);

        categoryRepository.findByNameIgnoreCase(normalizedName)
                .ifPresent(existing -> {
                    if (!existing.getId().equals(category.getId())) {
                        throw new BusinessException(
                                "Категория с таким названием уже существует"
                        );
                    }
                });

        if (parentId != null) {
            if (category.getId() != null
                    && category.getId().equals(parentId)) {
                throw new BusinessException(
                        "Категория не может быть родителем самой себе"
                );
            }

            category.setParent(
                    categoryRepository.findByIdAndActiveTrue(parentId)
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Родительская категория не найдена"
                                    )
                            )
            );
        } else {
            category.setParent(null);
        }

        category.setName(normalizedName);
        category.setDescription(description);
        category.setImage(image);
        category.setActive(true);

        return categoryRepository.save(category);
    }

    @Transactional
    public void deactivateCategory(Long id) {
        Category category = getCategory(id);

        if (!category.getProducts().isEmpty()) {
            throw new BusinessException(
                    "Нельзя отключить категорию, пока в ней есть товары"
            );
        }

        category.setActive(false);
        categoryRepository.save(category);
    }
}
