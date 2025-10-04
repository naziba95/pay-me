package com.payme.payment_processor.repository;

import com.payme.payment_processor.entity.Transaction;
import com.payme.payment_processor.enums.TransactionStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Custom repository interface for stored procedure operations
 */
public interface TransactionRepositoryCustom {

    /**
     * Find transaction by reference using stored procedure
     */
    Optional<Transaction> findByReferenceSP(String reference);

    /**
     * Find transaction by idempotency key using stored procedure
     */
    Optional<Transaction> findByIdempotencyKeySP(String idempotencyKey);

    /**
     * Save transaction using stored procedure
     */
    Transaction saveTransactionSP(Transaction transaction);

    /**
     * Update transaction status using stored procedure
     */
    Transaction updateTransactionStatusSP(String reference, TransactionStatus status,
                                          String failureReason, String coreBankingRef);

    /**
     * Find transactions for reconciliation using stored procedure
     */
    List<Transaction> findTransactionsForReconciliationSP(LocalDateTime startDate, LocalDateTime endDate);

    /**
     * Count transactions by date range and status using stored procedure
     */
    Long countByDateRangeAndStatusSP(LocalDateTime startDate, LocalDateTime endDate, String status);
}
