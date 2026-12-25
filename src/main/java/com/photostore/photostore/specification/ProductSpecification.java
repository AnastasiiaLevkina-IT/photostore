
package com.photostore.photostore.specification;

import com.photostore.photostore.entity.Product;

import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;

import java.util.Collection;

public class ProductSpecification {

    private ProductSpecification() {
    }

    public static Specification<Product> active() {
        return (root, query, cb) ->
                cb.isTrue(root.get("active"));
    }

    public static Specification<Product> keyword(String keyword) {
        return (root, query, cb) -> {

            if (keyword == null || keyword.isBlank()) {
                return cb.conjunction();
            }

            String search = "%" + keyword.trim().toLowerCase() + "%";

            return cb.or(
                    cb.like(cb.lower(root.get("name")), search),
                    cb.like(cb.lower(root.get("brand")), search),
                    cb.like(cb.lower(root.get("sku")), search)
            );
        };
    }

    public static Specification<Product> brand(String brand) {
        return (root, query, cb) -> {

            if (brand == null || brand.isBlank()) {
                return cb.conjunction();
            }

            String search = "%" + brand.trim().toLowerCase() + "%";

            return cb.like(
                    cb.lower(root.get("brand")),
                    search
            );
        };
    }

    public static Specification<Product> categoryIn(Collection<Long> categoryIds) {
        return (root, query, cb) -> {
            if (categoryIds == null || categoryIds.isEmpty()) {
                return cb.conjunction();
            }

            return root.get("category").get("id").in(categoryIds);
        };
    }

    public static Specification<Product> minPrice(BigDecimal minPrice) {
        return (root, query, cb) -> {

            if (minPrice == null) {
                return cb.conjunction();
            }

            return cb.greaterThanOrEqualTo(
                    root.get("price"),
                    minPrice
            );
        };
    }

    public static Specification<Product> maxPrice(BigDecimal maxPrice) {
        return (root, query, cb) -> {

            if (maxPrice == null) {
                return cb.conjunction();
            }

            return cb.lessThanOrEqualTo(
                    root.get("price"),
                    maxPrice
            );
        };
    }

    public static Specification<Product> inStock(Boolean inStock) {
        return (root, query, cb) -> {

            if (!Boolean.TRUE.equals(inStock)) {
                return cb.conjunction();
            }

            return cb.greaterThan(
                    root.get("stockQuantity"),
                    0
            );
        };
    }

    public static Specification<Product> discounted(Boolean discounted) {
        return (root, query, cb) -> {

            if (!Boolean.TRUE.equals(discounted)) {
                return cb.conjunction();
            }

            return cb.greaterThan(
                    root.get("discountPercent"),
                    0
            );
        };
    }
}
