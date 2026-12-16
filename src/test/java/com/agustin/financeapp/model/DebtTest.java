package com.agustin.financeapp.model;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class DebtTest {

    @Test
    void appliesAnInstallmentAndAdvancesTheDueDate() {
        Debt debt = new Debt("Cuotas", 25.50, 12.75, 2, 0,
                LocalDate.of(2026, 12, 15), null);

        debt.processPayment();

        assertAll(
                () -> assertEquals(12.75, debt.getRemainingAmount(), 0.000001),
                () -> assertEquals(1, debt.getRemainingMonths()),
                () -> assertTrue(debt.isActive()),
                () -> assertEquals(LocalDate.of(2027, 2, 15), debt.getNextPaymentDate()));
    }

    @Test
    void closesTheDebtOnTheLastInstallmentAndRejectsAnotherPayment() {
        Debt debt = new Debt("Cuota final", 12.75, 12.75, 1, 0,
                LocalDate.of(2026, 12, 15), null);

        debt.processPayment();

        assertAll(
                () -> assertEquals(0.0, debt.getRemainingAmount()),
                () -> assertEquals(0, debt.getRemainingMonths()),
                () -> assertFalse(debt.isActive()),
                () -> assertThrows(IllegalStateException.class, debt::processPayment));
    }

    @Test
    void returnsToTheOriginalDueDayAfterFebruary() {
        Debt debt = new Debt("Cuotas", 38.25, 12.75, 3, 0,
                LocalDate.of(2028, 1, 31), null);

        assertEquals(LocalDate.of(2028, 2, 29), debt.getNextPaymentDate());
        debt.processPayment();
        assertAll(
                () -> assertEquals(LocalDate.of(2028, 3, 31), debt.getNextPaymentDate()),
                () -> assertEquals(25.50, debt.getRemainingAmount(), 0.000001));
        debt.processPayment();
        assertEquals(LocalDate.of(2028, 4, 30), debt.getNextPaymentDate());
    }

    @Test
    void restoresTheOriginalDueDayForALegacyClippedDate() {
        Debt debt = new Debt("Cuotas", 38.25, 12.75, 3, 0,
                LocalDate.of(2027, 12, 30), null);
        debt.setNextPaymentDate(LocalDate.of(2028, 2, 29));
        debt.setRemainingMonths(2);
        debt.setRemainingAmount(25.50);

        debt.processPayment();

        assertEquals(LocalDate.of(2028, 3, 30), debt.getNextPaymentDate());
    }

    @Test
    void setsTheFirstDueDateToTheLastDayOfTheShorterMonth() {
        Debt debt = new Debt("Fin de mes", 25.50, 12.75, 2, 0,
                LocalDate.of(2027, 1, 31), null);

        assertEquals(LocalDate.of(2027, 2, 28), debt.getNextPaymentDate());
    }

    @Test
    void settlesTheLastInterestFreeInstallmentToTheCent() {
        Debt debt = new Debt("Cuotas", 100, 100.0 / 3, 3, 0, LocalDate.of(2028, 1, 31), null);
        debt.initializeInterestFreeInstallments();
        assertEquals(33.33, debt.getNextInstallmentAmount());
        debt.processPayment();
        assertEquals(66.67, debt.getRemainingAmount());
        assertEquals(LocalDate.of(2028, 3, 31), debt.getNextPaymentDate());
        assertEquals(33.33, debt.getNextInstallmentAmount());
        debt.processPayment();
        assertEquals(33.34, debt.getRemainingAmount());
        assertEquals(33.34, debt.getNextInstallmentAmount());
        debt.processPayment();
        assertEquals(0.0, debt.getRemainingAmount());
        assertFalse(debt.isActive());
        assertEquals(null, debt.getNextInstallmentAmount());
    }

    @Test
    void handlesExactAndSmallInstallmentsWithoutClosingEarly() {
        Debt exact = new Debt("Exacta", .30, .10, 3, 0, LocalDate.of(2028, 1, 1), null);
        exact.initializeInterestFreeInstallments();
        exact.processPayment();
        exact.processPayment();
        assertEquals(.10, exact.getNextInstallmentAmount());

        Debt small = new Debt("Pequeña", .06, .02, 4, 0, LocalDate.of(2028, 1, 1), null);
        small.initializeInterestFreeInstallments();
        for (int i = 0; i < 3; i++) {
            assertEquals(.01, small.getNextInstallmentAmount());
            small.processPayment();
        }
        assertEquals(.03, small.getNextInstallmentAmount());
        assertTrue(small.isActive());
    }

    @Test
    void rejectsAmountsThatCannotMakePositiveCentInstallments() {
        for (double amount : new double[] { 0, -1, .02, 10.001, Double.NaN, 1e13 }) {
            Debt debt = new Debt("Inválida", amount, 0, 3, 0, LocalDate.of(2028, 1, 1), null);
            assertThrows(IllegalArgumentException.class, debt::initializeInterestFreeInstallments);
        }
    }

    @Test
    void leavesExistingAndInterestBearingSchedulesUnchanged() {
        Debt existing = new Debt("Existente", 100, 100.0 / 3, 3, 0, LocalDate.of(2028, 1, 1), null);
        Debt interest = new Debt("Con interés", 100, 34.0022, 3, 12, LocalDate.of(2028, 1, 1), null);
        interest.initializeInterestFreeInstallments();
        for (Debt debt : new Debt[] { existing, interest }) {
            double regular = debt.getMonthlyPayment();
            debt.processPayment();
            assertEquals(null, debt.getNextInstallmentAmount());
            assertEquals(regular, debt.getMonthlyPayment());
            assertEquals(100 - regular, debt.getRemainingAmount());
        }
    }
}
