package com.agustin.financeapp.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.agustin.financeapp.model.Debt;
import com.agustin.financeapp.model.InterestInstallmentPlan;
import com.agustin.financeapp.model.Payment;
import com.agustin.financeapp.repository.DebtRepository;
import com.agustin.financeapp.repository.PaymentRepository;

@Service
@Transactional
public class DebtService {
    
    private final DebtRepository debtRepository;
    private final PaymentRepository paymentRepository;
    
    private final UserService users;
    private final Clock clock;

    public DebtService(UserService users, DebtRepository debtRepository, PaymentRepository paymentRepository, Clock clock) {
        this.users = users;
        this.clock = clock;
        this.debtRepository = debtRepository;
        this.paymentRepository = paymentRepository;
    }
    
    public List<Debt> getAllDebts() {
        return debtRepository.findAllByUserId(users.current().getId());
    }
    
    public List<Debt> getActiveDebts() {
        return debtRepository.findAllByUserId(users.current().getId()).stream()
            .filter(Debt::isActive)
            .collect(Collectors.toList());
    }
    
    public List<Debt> getInactiveDebts() {
        return debtRepository.findAllByUserId(users.current().getId()).stream()
            .filter(d -> !d.isActive())
            .collect(Collectors.toList());
    }
    
    public InterestInstallmentPlan previewInterestInstallments(double amount, int months, double annualRate) {
        try {
            return InterestInstallmentPlan.calculate(amount, months, annualRate);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }

    public Debt addDebt(Debt debt) {
        try {
            debt.initializeInstallments();
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
        debt.setActive(true);
        debt.setNextPaymentDate(debt.getStartDate().plusMonths(1));
        debt.setId(null);
        debt.setUser(users.current());
        return debtRepository.save(debt);
    }
    
    public Debt makePayment(Long debtId) {
        Optional<Debt> optionalDebt = debtRepository.findForPayment(debtId, users.current().getId());
        if (optionalDebt.isEmpty()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        }
        
        Debt debt = optionalDebt.get();
        
        if (!debt.isActive()) {
            throw new RuntimeException("Esta deuda ya está pagada");
        }
        
        int monthNumber = debt.getTotalMonths() - debt.getRemainingMonths() + 1;
        
        LocalDate paymentDate = LocalDate.now(clock);
        Double nextAmount = debt.getNextInstallmentAmount();
        Payment payment = new Payment(
            nextAmount != null ? nextAmount : debt.getMonthlyPayment(),
            paymentDate,
            monthNumber,
            debt
        );
        
        paymentRepository.save(payment);
        debt.processPayment();
        
        if (!debt.isActive()) {
            debt.setEndDate(paymentDate);
        }
        
        return debtRepository.save(debt);
    }
    
    public List<Payment> getPaymentsByDebt(Long debtId) {
        return paymentRepository.findByDebtIdAndDebtUserId(debtId, users.current().getId());
    }
    
    public List<Debt> getDebtsWithReminder() {
        LocalDate today = LocalDate.now(clock);
        LocalDate reminderDate = today.plusDays(7);
        
        return debtRepository.findAllByUserId(users.current().getId()).stream()
            .filter(Debt::isActive)
            .filter(debt -> {
                LocalDate nextPayment = debt.getNextPaymentDate();
                return nextPayment != null && 
                       !nextPayment.isBefore(today) && 
                       !nextPayment.isAfter(reminderDate);
            })
            .collect(Collectors.toList());
    }
    
    public Debt deleteDebt(Long id) {
        Optional<Debt> debt = debtRepository.findByIdAndUserId(id, users.current().getId());
        if (debt.isPresent()) {
            debtRepository.deleteById(id);
            return debt.get();
        }
        return null;
    }
}