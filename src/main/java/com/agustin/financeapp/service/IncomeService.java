package com.agustin.financeapp.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.agustin.financeapp.model.Income;
import com.agustin.financeapp.repository.IncomeRepository;

@Service
public class IncomeService {
    
    private final IncomeRepository incomeRepository;
    
    private final UserService users;
    private final Clock clock;

    public IncomeService(UserService users, IncomeRepository incomeRepository, Clock clock) {
        this.users = users;
        this.clock = clock;
        this.incomeRepository = incomeRepository;
    }
    
    public List<Income> getAllIncomes() {
        return incomeRepository.findAllByUserId(users.current().getId());
    }
    
    public Income addIncome(Income income) {
        TransactionAmount.requirePositive(income.getAmount());
        income.setId(null);
        income.setUser(users.current());
        return incomeRepository.save(income);
    }
    public List<Income> getCurrentIncomes() {
        LocalDate today = LocalDate.now(clock);
        return incomeRepository.findAllByUserId(users.current().getId()).stream()
            .filter(i -> i.getDate() == null || !i.getDate().isAfter(today))
            .collect(Collectors.toList());
    }
}