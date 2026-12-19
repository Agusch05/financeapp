package com.agustin.financeapp.model;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

/** Fixed repayment total for a new interest-bearing debt, rounded once to cents. */
public record InterestInstallmentPlan(long totalCents, long regularCents, long finalCents) {
    private static final long MAX_CENTS = 999_999_999_999_999L;
    private static final BigInteger MONTHLY_RATE_DENOMINATOR = BigInteger.valueOf(120_000);

    public static InterestInstallmentPlan calculate(double amount, int months, double annualRate) {
        if (!Double.isFinite(amount) || amount <= 0 || months < 1 || months > 1200
                || !Double.isFinite(annualRate) || annualRate <= 0) {
            throw new IllegalArgumentException("Use a positive amount and interest rate and 1–1200 installments");
        }

        try {
            long principal = BigDecimal.valueOf(amount).movePointRight(2).longValueExact();
            long rateInBasisPoints = BigDecimal.valueOf(annualRate).movePointRight(2).longValueExact();
            if (principal < months || principal > MAX_CENTS) {
                throw new IllegalArgumentException("Use at least one cent per installment and a supported total");
            }

            // Evaluate the annuity formula as a fraction so half-cent ties round exactly.
            BigInteger rate = BigInteger.valueOf(rateInBasisPoints);
            BigInteger growth = MONTHLY_RATE_DENOMINATOR.add(rate).pow(months);
            BigInteger numerator = BigInteger.valueOf(principal).multiply(rate).multiply(growth);
            BigDecimal denominator = new BigDecimal(MONTHLY_RATE_DENOMINATOR.multiply(
                    growth.subtract(MONTHLY_RATE_DENOMINATOR.pow(months))));
            BigDecimal paymentNumerator = new BigDecimal(numerator);
            long total = paymentNumerator.multiply(BigDecimal.valueOf(months))
                    .divide(denominator, 0, RoundingMode.HALF_UP).longValueExact();
            if (total > MAX_CENTS) {
                throw new IllegalArgumentException("The total to repay is too large");
            }
            long regular = months == 1 ? total : Math.min(
                    paymentNumerator.divide(denominator, 0, RoundingMode.HALF_UP).longValueExact(),
                    (total - 1) / (months - 1L));
            return new InterestInstallmentPlan(total, regular, total - regular * (months - 1L));
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Use supported amounts and interest rates with at most two decimal places", ex);
        }
    }
}
