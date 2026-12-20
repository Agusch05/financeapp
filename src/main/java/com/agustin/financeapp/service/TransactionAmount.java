package com.agustin.financeapp.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** The dashboard records expenses and incomes as positive amounts in separate ledgers. */
final class TransactionAmount {
    private TransactionAmount() {}

    static void requirePositive(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a positive amount");
        }
    }
}
