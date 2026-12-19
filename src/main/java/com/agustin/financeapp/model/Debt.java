package com.agustin.financeapp.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@Entity
@Table(name = "debts")
public class Debt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    private User user;

    public void setUser(User user) { this.user = user; }


    private String name;
    private double totalAmount;
    private double monthlyPayment;
    private int remainingMonths;
    private int totalMonths; // Total de meses originales
    private double interestRate;
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate nextPaymentDate; // Próxima fecha de pago
    private boolean active; // Activa o pagada
    private double remainingAmount; // Monto restante por pagar
    
    // Null preserves the original payment logic for debts created by older versions.
    @JsonIgnore
    @Column(name = "remaining_installment_cents")
    private Long remainingInstallmentCents;

    @OneToMany(mappedBy = "debt", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Payment> payments = new ArrayList<>();

    public Debt() {}

    public Debt(String name, double totalAmount, double monthlyPayment, int remainingMonths, 
                double interestRate, LocalDate startDate, LocalDate endDate) {
        this.name = name;
        this.totalAmount = totalAmount;
        this.monthlyPayment = monthlyPayment;
        this.remainingMonths = remainingMonths;
        this.totalMonths = remainingMonths;
        this.interestRate = interestRate;
        this.startDate = startDate;
        this.endDate = endDate;
        this.nextPaymentDate = startDate.plusMonths(1);
        this.active = true;
        this.remainingAmount = totalAmount;
    }

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
    
    public double getMonthlyPayment() { return monthlyPayment; }
    public void setMonthlyPayment(double monthlyPayment) { this.monthlyPayment = monthlyPayment; }
    
    public int getRemainingMonths() { return remainingMonths; }
    public void setRemainingMonths(int remainingMonths) { this.remainingMonths = remainingMonths; }
    
    public int getTotalMonths() { return totalMonths; }
    public void setTotalMonths(int totalMonths) { this.totalMonths = totalMonths; }
    
    public double getInterestRate() { return interestRate; }
    public void setInterestRate(double interestRate) { this.interestRate = interestRate; }
    
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    
    public LocalDate getNextPaymentDate() { return nextPaymentDate; }
    public void setNextPaymentDate(LocalDate nextPaymentDate) { this.nextPaymentDate = nextPaymentDate; }
    
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    
    public double getRemainingAmount() { return remainingAmount; }
    public void setRemainingAmount(double remainingAmount) { this.remainingAmount = remainingAmount; }
    
    public List<Payment> getPayments() { return payments; }
    public void setPayments(List<Payment> payments) { this.payments = payments; }
    
    public void initializeInterestFreeInstallments() {
        if (interestRate != 0) {
            return;
        }
        if (!Double.isFinite(totalAmount) || totalAmount <= 0 || totalMonths < 1) {
            throw new IllegalArgumentException("A positive amount and installment count are required");
        }
        long cents;
        try {
            cents = BigDecimal.valueOf(totalAmount).movePointRight(2).longValueExact();
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("The amount must have at most two decimal places");
        }
        // Retain exact decimal cents through the legacy double fields and JSON contract.
        if (cents > 999_999_999_999_999L || cents < totalMonths) {
            throw new IllegalArgumentException("Use at least one cent per installment and a supported total");
        }
        long regular = (cents + totalMonths / 2L) / totalMonths;
        if (totalMonths > 1) {
            regular = Math.min(regular, (cents - 1) / (totalMonths - 1));
        }
        monthlyPayment = toAmount(regular);
        remainingMonths = totalMonths;
        remainingAmount = toAmount(cents);
        remainingInstallmentCents = cents;
    }

    public void initializeInstallments() {
        if (interestRate == 0) {
            initializeInterestFreeInstallments();
            return;
        }
        InterestInstallmentPlan plan = InterestInstallmentPlan.calculate(totalAmount, totalMonths, interestRate);
        monthlyPayment = toAmount(plan.regularCents());
        remainingMonths = totalMonths;
        remainingAmount = toAmount(plan.totalCents());
        remainingInstallmentCents = plan.totalCents();
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Double getNextInstallmentAmount() {
        return remainingInstallmentCents != null && active ? toAmount(nextInstallmentCents()) : null;
    }

    private long nextInstallmentCents() {
        return remainingMonths == 1 ? remainingInstallmentCents
                : BigDecimal.valueOf(monthlyPayment).movePointRight(2).longValueExact();
    }

    private static double toAmount(long cents) {
        return BigDecimal.valueOf(cents, 2).doubleValue();
    }

    // Método para procesar un pago
    public void processPayment() {
        if (!active) {
            throw new IllegalStateException("Esta deuda ya está pagada");
        }
        
        if (remainingMonths <= 0) {
            this.active = false;
            return;
        }
        
        if (remainingInstallmentCents != null) {
            remainingInstallmentCents -= nextInstallmentCents();
            remainingAmount = toAmount(remainingInstallmentCents);
        } else {
            remainingAmount -= monthlyPayment;
        }
        remainingMonths--;
        
        if (remainingMonths <= 0 || remainingAmount <= 0) {
            this.active = false;
            this.remainingAmount = 0;
        } else {
            YearMonth nextMonth = YearMonth.from(nextPaymentDate).plusMonths(1);
            // A shorter month clips this installment, not the original due day.
            int dueDay = startDate == null ? nextPaymentDate.getDayOfMonth() : startDate.getDayOfMonth();
            this.nextPaymentDate = nextMonth.atDay(Math.min(dueDay, nextMonth.lengthOfMonth()));
        }
    }
}