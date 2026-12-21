package com.agustin.financeapp.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.agustin.financeapp.model.Debt;
import com.agustin.financeapp.model.Payment;
import com.agustin.financeapp.model.User;
import com.agustin.financeapp.repository.DebtRepository;
import com.agustin.financeapp.repository.PaymentRepository;

class DebtServiceDateTest {
    private final UserService users = mock(UserService.class);
    private final DebtRepository debts = mock(DebtRepository.class);
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private static final ZoneId MONTEVIDEO = ZoneId.of("America/Montevideo");
    private static final Instant BEFORE_MIDNIGHT = Instant.parse("2027-01-01T01:30:00Z");

    @BeforeEach
    void configureUser() {
        User user = new User();
        user.setId(1L);
        when(users.current()).thenReturn(user);
    }

    @Test
    void recordsThePaymentAndClosureOnTheSameLocalDateBeforeMidnight() {
        var service = serviceAt(BEFORE_MIDNIGHT);
        Debt debt = due(LocalDate.of(2026, 12, 31));
        when(debts.findForPayment(2L, 1L)).thenReturn(Optional.of(debt));
        when(debts.save(any(Debt.class))).thenAnswer(call -> call.getArgument(0));

        Debt closed = service.makePayment(2L);

        var payment = ArgumentCaptor.forClass(Payment.class);
        verify(payments).save(payment.capture());
        assertEquals(LocalDate.of(2026, 12, 31), payment.getValue().getPaymentDate());
        assertEquals(payment.getValue().getPaymentDate(), closed.getEndDate());
    }

    @Test
    void advancesTheInclusiveReminderWindowAtLocalMidnightInsteadOfUtcMidnight() {
        Debt today = due(LocalDate.of(2026, 12, 31));
        Debt lastIncluded = due(LocalDate.of(2027, 1, 7));
        Debt followingDay = due(LocalDate.of(2027, 1, 8));
        when(debts.findAllByUserId(1L)).thenReturn(List.of(today, lastIncluded, followingDay));

        assertEquals(List.of(today, lastIncluded), serviceAt(BEFORE_MIDNIGHT).getDebtsWithReminder());
        assertEquals(List.of(lastIncluded, followingDay),
                serviceAt(Instant.parse("2027-01-01T03:00:00Z")).getDebtsWithReminder());
    }

    private DebtService serviceAt(Instant instant) {
        return new DebtService(users, debts, payments, Clock.fixed(instant, MONTEVIDEO));
    }

    private static Debt due(LocalDate date) {
        Debt debt = new Debt("Synthetic", 10, 10, 1, 0, date.minusMonths(1), date);
        debt.setNextPaymentDate(date);
        return debt;
    }
}
