package com.agustin.financeapp.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.agustin.financeapp.model.Expense;
import com.agustin.financeapp.repository.ExpenseRepository;

@Service
@Transactional
public class ExpenseService {

    private final ExpenseRepository expenseRepository;

    private final UserService users;
    private final Clock clock;

    public ExpenseService(UserService users, ExpenseRepository expenseRepository, com.agustin.financeapp.repository.CategoryRepository categories, Clock clock) {
        this.categories = categories;
        this.users = users;
        this.clock = clock;
        this.expenseRepository = expenseRepository;
    }

    public List<Expense> getAll() {
        return expenseRepository.findAllByUserId(users.current().getId());
    }
    
    public Optional<Expense> getById(Long id) {
        return expenseRepository.findByIdAndUserId(id, users.current().getId());
    }

    private final com.agustin.financeapp.repository.CategoryRepository categories;

    private Expense requireOwned(Long id) {
        return getById(id).orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
    }

    private void applyCategory(Expense expense) {
        if (expense.getCategory() != null) {
            var category = categories.findByIdAndUserId(expense.getCategory().getId(), users.current().getId())
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
            expense.setCategory(category);
        }
    }

    public Expense update(Long id, Expense input) {
        Expense stored = requireOwned(id);
        TransactionAmount.requirePositive(input.getAmount());
        applyCategory(input);
        stored.setCategory(input.getCategory());
        stored.setDate(input.getDate());
        stored.setAmount(input.getAmount());
        stored.setDescription(input.getDescription());
        return expenseRepository.save(stored);
    }

    public Expense save(Expense expense) {
        TransactionAmount.requirePositive(expense.getAmount());
        applyCategory(expense);
        expense.setId(null);
        expense.setUser(users.current());
        return expenseRepository.save(expense);
    }
    
    public void deleteById(Long id) {
        expenseRepository.delete(requireOwned(id));
    }
    public List<Expense> getCurrentExpenses() {
        LocalDate today = LocalDate.now(clock);
        return expenseRepository.findAllByUserId(users.current().getId()).stream()
            .filter(e -> e.getDate() == null || !e.getDate().isAfter(today))
            .collect(Collectors.toList());
    }
}