
package com.photostore.photostore.repository;

import com.photostore.photostore.entity.Product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends
        JpaRepository<Product, Long>,
        JpaSpecificationExecutor<Product> {

    Optional<Product> findBySlugAndActiveTrue(String slug);

    Optional<Product> findBySku(String sku);

    Page<Product> findByBrandIgnoreCaseAndActiveTrue(
            String brand,
            Pageable pageable
    );

    Page<Product> findByCategoryIdAndActiveTrue(
            Long categoryId,
            Pageable pageable
    );

    Page<Product> findByNameContainingIgnoreCaseAndActiveTrue(
            String name,
            Pageable pageable
    );

    Page<Product> findByStockQuantityGreaterThanAndActiveTrue(
            Integer quantity,
            Pageable pageable
    );

    Page<Product> findByDiscountPercentGreaterThanAndActiveTrue(
            Integer discount,
            Pageable pageable
    );

    List<Product> findTop8ByActiveTrueOrderByPopularityDesc();

    List<Product> findByFeaturedTrueAndActiveTrue();

    Page<Product> findByPriceBetweenAndActiveTrue(
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable
    );

    Page<Product> findByActiveTrue(Pageable pageable);

    boolean existsBySku(String sku);

    boolean existsBySlug(String slug);


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);


}
