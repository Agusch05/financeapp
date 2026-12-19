package com.agustin.financeapp.model;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class InterestInstallmentPlanTest {
    @Test
    void reconcilesBothDirectionsOfRounding() {
        assertEquals(new InterestInstallmentPlan(10_201, 3_400, 3_401),
                InterestInstallmentPlan.calculate(100, 3, 12));
        assertEquals(new InterestInstallmentPlan(107_115, 17_853, 17_850),
                InterestInstallmentPlan.calculate(1000, 6, 24));
    }

    @Test
    void handlesAnExactHalfCentAndKeepsEverySmallInstallmentPositive() {
        assertEquals(new InterestInstallmentPlan(10_001, 10_001, 10_001),
                InterestInstallmentPlan.calculate(100, 1, .06));
        assertEquals(new InterestInstallmentPlan(3, 1, 1),
                InterestInstallmentPlan.calculate(.03, 3, 12));
    }

    @Test
    void rejectsInputsThatCannotProduceASupportedPlan() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> InterestInstallmentPlan.calculate(0, 3, 12)),
                () -> assertThrows(IllegalArgumentException.class, () -> InterestInstallmentPlan.calculate(-1, 3, 12)),
                () -> assertThrows(IllegalArgumentException.class, () -> InterestInstallmentPlan.calculate(.02, 3, 12)),
                () -> assertThrows(IllegalArgumentException.class, () -> InterestInstallmentPlan.calculate(1.001, 3, 12)),
                () -> assertThrows(IllegalArgumentException.class, () -> InterestInstallmentPlan.calculate(100, 3, -12)),
                () -> assertThrows(IllegalArgumentException.class, () -> InterestInstallmentPlan.calculate(100, 3, .001)),
                () -> assertThrows(IllegalArgumentException.class, () -> InterestInstallmentPlan.calculate(100, 1201, 12)),
                () -> assertThrows(IllegalArgumentException.class, () -> InterestInstallmentPlan.calculate(9e12, 3, 200)));
    }

    @Test
    void startsAtTheFullRepaymentTotalAndUsesItThroughTheFinalInstallment() {
        Debt debt = new Debt("New", 100, 1, 3, 12, LocalDate.of(2028, 1, 31), null);
        debt.setRemainingMonths(1);
        debt.setRemainingAmount(1);
        debt.initializeInstallments();
        assertEquals(100, debt.getTotalAmount());
        assertEquals(102.01, debt.getRemainingAmount());
        assertEquals(34.00, debt.getNextInstallmentAmount());
        assertEquals(LocalDate.of(2028, 2, 29), debt.getNextPaymentDate());
        debt.processPayment();
        assertEquals(68.01, debt.getRemainingAmount());
        assertEquals(LocalDate.of(2028, 3, 31), debt.getNextPaymentDate());
        debt.processPayment();
        assertEquals(34.01, debt.getNextInstallmentAmount());
        debt.processPayment();
        assertEquals(0, debt.getRemainingAmount());
        assertFalse(debt.isActive());
    }
}
