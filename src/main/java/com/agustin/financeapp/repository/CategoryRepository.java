package com.agustin.financeapp.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.agustin.financeapp.model.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    java.util.List<Category> findAllByUserId(Long userId);
    java.util.Optional<Category> findByIdAndUserId(Long id, Long userId);
}
