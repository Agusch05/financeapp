package com.agustin.financeapp.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class TransactionAmountTest {
    @Test
    void rejectsNonpositiveAndNonfiniteAmounts() {
        for (double amount : new double[] {0, -1, Double.NaN, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY}) {
            assertEquals(HttpStatus.BAD_REQUEST,
                    assertThrows(ResponseStatusException.class, () -> TransactionAmount.requirePositive(amount))
                            .getStatusCode());
        }
    }

    @Test
    void acceptsPositiveDecimalsWithoutApplyingRoundingRules() {
        assertDoesNotThrow(() -> TransactionAmount.requirePositive(.01));
        assertDoesNotThrow(() -> TransactionAmount.requirePositive(12.75));
    }
}
