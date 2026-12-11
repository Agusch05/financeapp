package com.agustin.financeapp.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.web.bind.annotation.*;

import com.agustin.financeapp.model.Expense;
import com.agustin.financeapp.model.User;
import com.agustin.financeapp.service.ExpenseService;
import com.agustin.financeapp.service.UserService;

@RestController
@RequestMapping("/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;


    public ExpenseController(ExpenseService expenseService ) {
        this.expenseService = expenseService;

    }

    @GetMapping
    public List<Expense> getAll() {
        return expenseService.getAll();
    }
    
    @GetMapping("/{id}")
    public Optional<Expense> getById(@PathVariable Long id) {
        return expenseService.getById(id);
    }

    @PostMapping
    public Expense create(@RequestBody Expense expense) {
        return expenseService.save(expense);
    }
    
    @PutMapping("/{id}")
    public Expense update(@PathVariable Long id, @RequestBody Expense expense) {
        return expenseService.update(id, expense);
    }
    
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        expenseService.deleteById(id);
    }
}