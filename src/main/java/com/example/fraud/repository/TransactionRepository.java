package com.example.fraud.repository;

import com.example.fraud.model.Transaction;
import com.example.fraud.model.TransactionStatus;
import com.example.fraud.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    long countByStatus(TransactionStatus status);

    long countByUserAndStatus(User user, TransactionStatus status);

    long countByUser(User user);

    List<Transaction> findByUserOrderByTimestampDesc(User user);

    List<Transaction> findTop100ByOrderByTimestampDesc();

    List<Transaction> findTop100ByStatusOrderByTimestampDesc(TransactionStatus status);

    Optional<Transaction> findTopByUserOrderByTimestampDesc(User user);

    long countByUserAndTimestampAfter(User user, LocalDateTime cutoff);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.status = :status")
    BigDecimal sumAmountByStatus(@Param("status") TransactionStatus status);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.user = :user AND t.status = :status")
    BigDecimal sumAmountByUserAndStatus(@Param("user") User user, @Param("status") TransactionStatus status);

    @Query("SELECT COALESCE(AVG(t.amount), 0) FROM Transaction t WHERE t.user = :user AND t.status = com.example.fraud.model.TransactionStatus.APPROVED")
    BigDecimal averageApprovedAmountByUser(@Param("user") User user);

    @Query("SELECT COALESCE(AVG(t.evaluationTimeMs), 0) FROM Transaction t")
    double averageEvaluationTimeMs();
}
