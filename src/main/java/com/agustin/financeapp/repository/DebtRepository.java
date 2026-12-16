package com.agustin.financeapp.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.agustin.financeapp.model.Debt;

public interface DebtRepository extends JpaRepository<Debt, Long> {

    java.util.List<Debt> findAllByUserId(Long userId);
    java.util.Optional<Debt> findByIdAndUserId(Long id, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Debt d where d.id = :id and d.user.id = :userId")
    java.util.Optional<Debt> findForPayment(@Param("id") Long id, @Param("userId") Long userId);
}
