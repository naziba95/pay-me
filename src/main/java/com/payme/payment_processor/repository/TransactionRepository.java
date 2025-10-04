package com.payme.payment_processor.repository;

import com.payme.payment_processor.entity.Transaction;
import com.payme.payment_processor.enums.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // Native queries for finding transactions
    @Query(value = "SELECT * FROM transactions WHERE reference = :reference", nativeQuery = true)
    Optional<Transaction> findByReferenceNative(@Param("reference") String reference);

    @Query(value = "SELECT * FROM transactions WHERE idempotency_key = :idempotencyKey", nativeQuery = true)
    Optional<Transaction> findByIdempotencyKeyNative(@Param("idempotencyKey") String idempotencyKey);

    // Standard JPA methods (used when not in stored procedure mode)
    Optional<Transaction> findByReference(String reference);
    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);

    // Native query for reconciliation
    @Query(value = """
        SELECT * FROM transactions 
        WHERE created_at >= :startDate 
        AND created_at < :endDate 
        ORDER BY created_at DESC
        """, nativeQuery = true)
    List<Transaction> findTransactionsForReconciliationNative(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    // Standard JPA method for reconciliation
    List<Transaction> findByCreatedAtBetweenOrderByCreatedAtDesc(
            LocalDateTime startDate,
            LocalDateTime endDate
    );

    // Count queries for reconciliation
    @Query(value = """
        SELECT COUNT(*) FROM transactions 
        WHERE created_at >= :startDate 
        AND created_at < :endDate 
        AND status = :status
        """, nativeQuery = true)
    Long countByDateRangeAndStatusNative(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("status") String status
    );

    Long countByCreatedAtBetweenAndStatus(
            LocalDateTime startDate,
            LocalDateTime endDate,
            TransactionStatus status
    );
}
