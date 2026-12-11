package com.agustin.financeapp.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.agustin.financeapp.model.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByDebtIdAndDebtUserId(Long debtId, Long userId);
}