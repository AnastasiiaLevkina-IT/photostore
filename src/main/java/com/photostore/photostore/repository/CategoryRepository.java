
package com.photostore.photostore.repository;

import com.photostore.photostore.entity.Category;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByParentIsNullAndActiveTrue();

    List<Category> findByParentIdAndActiveTrue(Long parentId);

    List<Category> findByParentId(Long parentId);

    Optional<Category> findByNameIgnoreCase(String name);

    List<Category> findByActiveTrue();

    Optional<Category> findByIdAndActiveTrue(Long id);
}
