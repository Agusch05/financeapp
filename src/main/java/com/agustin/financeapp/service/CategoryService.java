package com.agustin.financeapp.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.agustin.financeapp.model.Category;
import com.agustin.financeapp.repository.CategoryRepository;

@Service
public class CategoryService {
    
    private final CategoryRepository categoryRepository;
    
    private final UserService users;

    public CategoryService(UserService users, CategoryRepository categoryRepository) {
        this.users = users;
        this.categoryRepository = categoryRepository;
    }
    
    public List<Category> getAllCategories() {
        return categoryRepository.findAllByUserId(users.current().getId());
    }
    
    public Category addCategory(Category category) {
        // NO llamar a setId aquí, JPA lo hace automáticamente
        category.setId(null);
        category.setUser(users.current());
        return categoryRepository.save(category);
    }
}