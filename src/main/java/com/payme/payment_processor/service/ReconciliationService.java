package com.payme.payment_processor.service;

import com.payme.payment_processor.config.AppConfig;
import com.payme.payment_processor.dto.request.ReconciliationRequest;
import com.payme.payment_processor.dto.response.ReconciliationItem;
import com.payme.payment_processor.dto.response.ReconciliationResponse;
import com.payme.payment_processor.entity.Transaction;
import com.payme.payment_processor.enums.QueryType;
import com.payme.payment_processor.enums.TransactionStatus;
import com.payme.payment_processor.repository.TransactionRepository;
import com.payme.payment_processor.repository.TransactionRepositoryCustom;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReconciliationService {

    private final TransactionRepository transactionRepository;
    private final TransactionRepositoryCustom transactionRepositoryCustom;
    private final AppConfig appConfig;

    /**
     * Perform reconciliation for a date range
     *
     * @param request Reconciliation request with date range
     * @return ReconciliationResponse with summary and details
     */
    @Transactional(readOnly = true)
    public ReconciliationResponse reconcileTransactions(ReconciliationRequest request) {
        log.info("Starting reconciliation for date range: {} to {}",
                request.getStartDate(), request.getEndDate());

        LocalDateTime startDateTime = request.getStartDate().atStartOfDay();
        LocalDateTime endDateTime = request.getEndDate().atTime(LocalTime.MAX);

        // Fetch transactions
        List<Transaction> transactions = fetchTransactionsForReconciliation(startDateTime, endDateTime);

        // Calculate statistics
        long totalTransactions = transactions.size();
        long successfulCount = countByStatus(transactions, TransactionStatus.SUCCESS, startDateTime, endDateTime);
        long failedCount = countByStatus(transactions, TransactionStatus.FAILED, startDateTime, endDateTime);
        long pendingCount = countByStatus(transactions, TransactionStatus.PENDING, startDateTime, endDateTime);

        BigDecimal totalAmount = calculateTotalAmount(transactions);
        BigDecimal successfulAmount = calculateSuccessfulAmount(transactions);

        // Build reconciliation items
        List<ReconciliationItem> items = transactions.stream()
                .map(this::mapToReconciliationItem)
                .collect(Collectors.toList());

        log.info("Reconciliation completed: Total={}, Success={}, Failed={}, Pending={}",
                totalTransactions, successfulCount, failedCount, pendingCount);

        return ReconciliationResponse.builder()
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .totalTransactions(totalTransactions)
                .successfulTransactions(successfulCount)
                .failedTransactions(failedCount)
                .pendingTransactions(pendingCount)
                .totalAmount(totalAmount)
                .successfulAmount(successfulAmount)
                .items(items)
                .build();
    }

    /**
     * Fetch transactions using configured query type
     */
    private List<Transaction> fetchTransactionsForReconciliation(LocalDateTime startDate, LocalDateTime endDate) {
        if (appConfig.getDatabase().getQueryType() == QueryType.STORED_PROCEDURE) {
            log.debug("Using stored procedure for reconciliation");
            return transactionRepositoryCustom.findTransactionsForReconciliationSP(startDate, endDate);
        } else {
            log.debug("Using native query for reconciliation");
            return transactionRepository.findTransactionsForReconciliationNative(startDate, endDate);
        }
    }

    /**
     * Count transactions by status
     */
    private long countByStatus(List<Transaction> transactions, TransactionStatus status,
                               LocalDateTime startDate, LocalDateTime endDate) {
        if (appConfig.getDatabase().getQueryType() == QueryType.STORED_PROCEDURE) {
            return transactionRepositoryCustom.countByDateRangeAndStatusSP(startDate, endDate, status.name());
        } else {
            return transactionRepository.countByDateRangeAndStatusNative(startDate, endDate, status.name());
        }
    }

    /**
     * Calculate total amount of all transactions
     */
    private BigDecimal calculateTotalAmount(List<Transaction> transactions) {
        return transactions.stream()
                .map(Transaction::getNairaEquivalent)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Calculate total amount of successful transactions
     */
    private BigDecimal calculateSuccessfulAmount(List<Transaction> transactions) {
        return transactions.stream()
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS)
                .map(Transaction::getNairaEquivalent)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Map Transaction to ReconciliationItem
     */
    private ReconciliationItem mapToReconciliationItem(Transaction transaction) {
        return ReconciliationItem.builder()
                .reference(transaction.getReference())
                .accountNumber(transaction.getAccountNumber())
                .amount(transaction.getAmount())
                .currencyCode(transaction.getCurrencyCode())
                .status(transaction.getStatus())
                .createdAt(transaction.getCreatedAt())
                .processedAt(transaction.getProcessedAt())
                .build();
    }
}
