package com.payme.payment_processor.repository;

import com.payme.payment_processor.entity.Transaction;
import com.payme.payment_processor.enums.TransactionStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.ParameterMode;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.StoredProcedureQuery;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementation of custom repository for stored procedure operations
 * Spring automatically detects this as the implementation for TransactionRepositoryCustom
 */
@Repository
@Slf4j
public class TransactionRepositoryCustomImpl implements TransactionRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Optional<Transaction> findByReferenceSP(String reference) {
        try {
            StoredProcedureQuery query = entityManager
                    .createStoredProcedureQuery("sp_GetTransactionByReference", Transaction.class);

            query.registerStoredProcedureParameter("reference", String.class, ParameterMode.IN);
            query.setParameter("reference", reference);

            List<Transaction> results = query.getResultList();
            return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));

        } catch (Exception e) {
            log.error("Error calling sp_GetTransactionByReference: {}", e.getMessage(), e);
            return Optional.empty();
        }
    }

    @Override
    public Optional<Transaction> findByIdempotencyKeySP(String idempotencyKey) {
        try {
            StoredProcedureQuery query = entityManager
                    .createStoredProcedureQuery("sp_GetTransactionByIdempotencyKey", Transaction.class);

            query.registerStoredProcedureParameter("idempotencyKey", String.class, ParameterMode.IN);
            query.setParameter("idempotencyKey", idempotencyKey);

            List<Transaction> results = query.getResultList();
            return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));

        } catch (Exception e) {
            log.error("Error calling sp_GetTransactionByIdempotencyKey: {}", e.getMessage(), e);
            return Optional.empty();
        }
    }

    @Override
    public Transaction saveTransactionSP(Transaction transaction) {
        try {
            StoredProcedureQuery query = entityManager.createStoredProcedureQuery("sp_InsertTransaction");

            // Register all parameters
            query.registerStoredProcedureParameter("reference", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("idempotencyKey", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("accountNumber", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("accountName", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("beneficiaryAccount", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("beneficiaryName", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("beneficiaryBank", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("amount", BigDecimal.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("currencyCode", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("nairaEquivalent", BigDecimal.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("exchangeRate", BigDecimal.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("transactionType", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("status", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("description", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("narration", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("transactionId", Long.class, ParameterMode.OUT);

            // Set parameter values
            query.setParameter("reference", transaction.getReference());
            query.setParameter("idempotencyKey", transaction.getIdempotencyKey());
            query.setParameter("accountNumber", transaction.getAccountNumber());
            query.setParameter("accountName", transaction.getAccountName());
            query.setParameter("beneficiaryAccount", transaction.getBeneficiaryAccount());
            query.setParameter("beneficiaryName", transaction.getBeneficiaryName());
            query.setParameter("beneficiaryBank", transaction.getBeneficiaryBank());
            query.setParameter("amount", transaction.getAmount());
            query.setParameter("currencyCode", transaction.getCurrencyCode());
            query.setParameter("nairaEquivalent", transaction.getNairaEquivalent());
            query.setParameter("exchangeRate", transaction.getExchangeRate());
            query.setParameter("transactionType", transaction.getTransactionType().name());
            query.setParameter("status", transaction.getStatus().name());
            query.setParameter("description", transaction.getDescription());
            query.setParameter("narration", transaction.getNarration());

            // Execute
            query.execute();

            // Get generated ID
            Long id = (Long) query.getOutputParameterValue("transactionId");
            transaction.setId(id);
            transaction.setCreatedAt(LocalDateTime.now());

            return transaction;

        } catch (Exception e) {
            log.error("Error calling sp_InsertTransaction: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to insert transaction via stored procedure", e);
        }
    }

    @Override
    public Transaction updateTransactionStatusSP(String reference, TransactionStatus status,
                                                 String failureReason, String coreBankingRef) {
        try {
            StoredProcedureQuery query = entityManager.createStoredProcedureQuery("sp_UpdateTransactionStatus");

            query.registerStoredProcedureParameter("reference", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("status", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("failureReason", String.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("coreBankingReference", String.class, ParameterMode.IN);

            query.setParameter("reference", reference);
            query.setParameter("status", status.name());
            query.setParameter("failureReason", failureReason);
            query.setParameter("coreBankingReference", coreBankingRef);

            query.execute();

            // Fetch and return updated transaction
            return findByReferenceSP(reference).orElse(null);

        } catch (Exception e) {
            log.error("Error calling sp_UpdateTransactionStatus: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to update transaction status via stored procedure", e);
        }
    }

    @Override
    public List<Transaction> findTransactionsForReconciliationSP(LocalDateTime startDate, LocalDateTime endDate) {
        try {
            StoredProcedureQuery query = entityManager
                    .createStoredProcedureQuery("sp_GetTransactionsForReconciliation", Transaction.class);

            query.registerStoredProcedureParameter("startDate", Timestamp.class, ParameterMode.IN);
            query.registerStoredProcedureParameter("endDate", Timestamp.class, ParameterMode.IN);

            query.setParameter("startDate", Timestamp.valueOf(startDate));
            query.setParameter("endDate", Timestamp.valueOf(endDate));

            return query.getResultList();

        } catch (Exception e) {
            log.error("Error calling sp_GetTransactionsForReconciliation: {}", e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public Long countByDateRangeAndStatusSP(LocalDateTime startDate, LocalDateTime endDate, String status) {
        return 0L;
    }
}