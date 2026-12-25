
package com.photostore.photostore.service;

import com.photostore.photostore.dto.ProductDto;
import com.photostore.photostore.dto.ProductFilterDto;
import com.photostore.photostore.entity.Category;
import com.photostore.photostore.entity.Product;
import com.photostore.photostore.exception.ResourceNotFoundException;
import com.photostore.photostore.repository.CategoryRepository;
import com.photostore.photostore.repository.ProductRepository;
import com.photostore.photostore.specification.ProductSpecification;
import java.util.LinkedHashSet;
import java.util.Set;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;


    @Transactional(readOnly = true)
    public ProductDto getProductBySlug(String slug) {

        Product product = productRepository
                .findBySlugAndActiveTrue(slug)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Товар не найден"
                        )
                );

        return mapToDto(product);
    }


    @Transactional(readOnly = true)
    public Product getProductEntity(Long id) {

        return productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Товар с ID " + id + " не найден"
                        )
                );
    }


    @Transactional(readOnly = true)
    public Page<ProductDto> getProducts(
            ProductFilterDto filter
    ) {

        Sort sort = getSort(filter.getSortBy());

        Pageable pageable = PageRequest.of(
                filter.getPage(),
                filter.getSize(),
                sort
        );

        Specification<Product> specification =
                ProductSpecification.active()
                        .and(ProductSpecification.keyword(
                                filter.getKeyword()
                        ))
                        .and(ProductSpecification.brand(
                                filter.getBrand()
                        ))
                        .and(ProductSpecification.categoryIn(
                                filter.getCategoryId() == null
                                        ? null
                                        : getCategoryIdsWithChildren(filter.getCategoryId())
                        ))
                        .and(ProductSpecification.minPrice(
                                filter.getMinPrice()
                        ))
                        .and(ProductSpecification.maxPrice(
                                filter.getMaxPrice()
                        ))
                        .and(ProductSpecification.inStock(
                                filter.getInStock()
                        ))
                        .and(ProductSpecification.discounted(
                                filter.getDiscounted()
                        ));

        return productRepository
                .findAll(specification, pageable)
                .map(this::mapToDto);
    }

    private Set<Long> getCategoryIdsWithChildren(Long categoryId) {
        Set<Long> categoryIds = new LinkedHashSet<>();
        collectCategoryIds(categoryId, categoryIds);
        return categoryIds;
    }

    private void collectCategoryIds(Long categoryId, Set<Long> categoryIds) {
        if (!categoryIds.add(categoryId)) {
            return;
        }

        categoryRepository.findByParentIdAndActiveTrue(categoryId)
                .forEach(child -> collectCategoryIds(child.getId(), categoryIds));
    }


    private Sort getSort(String sortBy) {

        if (sortBy == null) {
            return Sort.by(
                    Sort.Direction.DESC,
                    "createdAt"
            );
        }

        return switch (sortBy) {

            case "priceAsc" ->
                    Sort.by(
                            Sort.Direction.ASC,
                            "price"
                    );

            case "priceDesc" ->
                    Sort.by(
                            Sort.Direction.DESC,
                            "price"
                    );

            case "popular" ->
                    Sort.by(
                            Sort.Direction.DESC,
                            "popularity"
                    );

            case "newest" ->
                    Sort.by(
                            Sort.Direction.DESC,
                            "createdAt"
                    );

            default ->
                    Sort.by(
                            Sort.Direction.DESC,
                            "createdAt"
                    );
        };
    }


    @Transactional(readOnly = true)
    public List<ProductDto> getPopularProducts() {

        return productRepository
                .findTop8ByActiveTrueOrderByPopularityDesc()
                .stream()
                .map(this::mapToDto)
                .toList();
    }


    @Transactional(readOnly = true)
    public List<ProductDto> getFeaturedProducts() {

        return productRepository
                .findByFeaturedTrueAndActiveTrue()
                .stream()
                .map(this::mapToDto)
                .toList();
    }


    public ProductDto mapToDto(Product product) {

        ProductDto dto = new ProductDto();

        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setSlug(product.getSlug());
        dto.setSku(product.getSku());
        dto.setDescription(product.getDescription());
        dto.setBrand(product.getBrand());

        dto.setPrice(product.getPrice());
        dto.setOldPrice(product.getOldPrice());

        dto.setDiscountPercent(
                product.getDiscountPercent()
        );

        dto.setStockQuantity(
                product.getStockQuantity()
        );

        dto.setImageUrl(product.getImageUrl());

        dto.setSpecifications(
                product.getSpecifications()
        );

        dto.setCategoryId(
                product.getCategory().getId()
        );

        dto.setCategoryName(
                product.getCategory().getName()
        );

        dto.setFeatured(product.getFeatured());
        dto.setActive(product.getActive());
        dto.setPopularity(product.getPopularity());

        return dto;
    }

    @Transactional(readOnly = true)
    public List<ProductDto> getAllProducts() {
        return productRepository.findAll(
                        Sort.by(Sort.Direction.DESC, "createdAt")
                )
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductDto getProductById(Long id) {
        return mapToDto(getProductEntity(id));
    }

    @Transactional
    public ProductDto saveProduct(
            ProductDto dto,
            String uploadedImageUrl
    ) {
        Product product;

        if (dto.getId() == null) {
            product = new Product();
        } else {
            product = getProductEntity(dto.getId());
        }

        Product existingSku = productRepository
                .findBySku(dto.getSku())
                .orElse(null);

        if (existingSku != null
                && !existingSku.getId().equals(dto.getId())) {
            throw new IllegalArgumentException(
                    "Товар с таким артикулом уже существует"
            );
        }

        Category category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Категория не найдена"
                        )
                );

        product.setName(dto.getName());
        product.setSku(dto.getSku());
        product.setDescription(dto.getDescription());
        product.setBrand(dto.getBrand());
        product.setPrice(dto.getPrice());
        product.setOldPrice(dto.getOldPrice());
        product.setDiscountPercent(
                dto.getDiscountPercent() != null
                        ? dto.getDiscountPercent() : 0
        );
        product.setStockQuantity(dto.getStockQuantity());
        product.setSpecifications(dto.getSpecifications());
        product.setCategory(category);

        product.setFeatured(
                dto.getFeatured() != null && dto.getFeatured()
        );

        product.setActive(
                dto.getActive() == null || dto.getActive()
        );

        if (dto.getPopularity() != null) {
            product.setPopularity(dto.getPopularity());
        } else if (product.getPopularity() == null) {
            product.setPopularity(0);
        }

        if (uploadedImageUrl != null && !uploadedImageUrl.isBlank()) {
            product.setImageUrl(uploadedImageUrl);
        } else if (dto.getImageUrl() != null
                && !dto.getImageUrl().isBlank()) {
            product.setImageUrl(dto.getImageUrl());
        }

        if (product.getSlug() == null || product.getSlug().isBlank()) {
            String slug = (dto.getName() + "-" + dto.getSku())
                    .toLowerCase()
                    .replaceAll("[^a-zа-яё0-9]+", "-")
                    .replaceAll("(^-|-$)", "");

            if (slug.isBlank()) {
                slug = "product-" + System.currentTimeMillis();
            }

            product.setSlug(slug);
        }

        return mapToDto(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = getProductEntity(id);
        product.setActive(false);
        productRepository.save(product);
    }

}
