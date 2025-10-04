package com.payme.payment_processor.service;
import com.payme.payment_processor.config.AppConfig;
import com.payme.payment_processor.dto.request.ForeignPaymentRequest;
import com.payme.payment_processor.dto.request.LocalPaymentRequest;
import com.payme.payment_processor.dto.response.PaymentResponse;
import com.payme.payment_processor.entity.Transaction;
import com.payme.payment_processor.enums.QueryType;
import com.payme.payment_processor.enums.TransactionStatus;
import com.payme.payment_processor.enums.TransactionType;
import com.payme.payment_processor.exception.DuplicateTransactionException;
import com.payme.payment_processor.exception.InsufficientBalanceException;
import com.payme.payment_processor.exception.PaymentProcessingException;
import com.payme.payment_processor.repository.TransactionRepository;
import com.payme.payment_processor.repository.TransactionRepositoryCustom;
import com.payme.payment_processor.service.CurrencyConversionService.ConversionResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final TransactionRepository transactionRepository;
    private final TransactionRepositoryCustom transactionRepositoryCustom;
    private final CoreBankingService coreBankingService;
    private final CurrencyConversionService currencyConversionService;
    private final AppConfig appConfig;

    /**
     * Process local payment (NGN to NGN)
     * @param request Local payment request
     * @return PaymentResponse
     */
    @Transactional
    public PaymentResponse processLocalPayment(LocalPaymentRequest request) {
        log.info("Processing local payment for account: {}", request.getAccountNumber());

        // Check for duplicate using idempotency key
        checkIdempotency(request.getIdempotencyKey());

        // Generate unique transaction reference
        String reference = generateReference("LOC");

        // Create transaction record with PENDING status
        Transaction transaction = buildLocalTransaction(request, reference);
        transaction = saveTransaction(transaction);

        try {
            // Validate account
            if (!coreBankingService.validateAccount(request.getAccountNumber(), request.getAccountName())) {
                updateTransactionStatus(reference, TransactionStatus.FAILED, "Invalid account details", null);
                throw new PaymentProcessingException("Invalid account details");
            }

            // Process debit through core banking
            String coreBankingRef = coreBankingService.debitAccount(
                    request.getAccountNumber(),
                    request.getAmount()
            );

            // Update transaction to SUCCESS
            transaction = updateTransactionStatus(
                    reference,
                    TransactionStatus.SUCCESS,
                    null,
                    coreBankingRef
            );

            log.info("Local payment processed successfully: {}", reference);
            return buildPaymentResponse(transaction, "Payment processed successfully");

        } catch (InsufficientBalanceException e) {
            updateTransactionStatus(reference, TransactionStatus.FAILED, e.getMessage(), null);
            throw e;
        } catch (Exception e) {
            updateTransactionStatus(reference, TransactionStatus.FAILED, e.getMessage(), null);
            throw new PaymentProcessingException("Payment processing failed: " + e.getMessage(), e);
        }
    }

    /**
     * Process foreign payment with currency conversion
     * @param request Foreign payment request
     * @return PaymentResponse
     */
    @Transactional
    public PaymentResponse processForeignPayment(ForeignPaymentRequest request) {
        log.info("Processing foreign payment for account: {} in currency: {}",
                request.getAccountNumber(), request.getCurrencyCode());

        // Check for duplicate using idempotency key
        checkIdempotency(request.getIdempotencyKey());

        // Generate unique transaction reference
        String reference = generateReference("FOR");

        // Convert to Naira
        ConversionResult conversion = currencyConversionService.convertToNaira(
                request.getAmount(),
                request.getCurrencyCode()
        );

        // Create transaction record with PENDING status
        Transaction transaction = buildForeignTransaction(request, reference, conversion);
        transaction = saveTransaction(transaction);

        try {
            // Validate account
            if (!coreBankingService.validateAccount(request.getAccountNumber(), request.getAccountName())) {
                updateTransactionStatus(reference, TransactionStatus.FAILED, "Invalid account details", null);
                throw new PaymentProcessingException("Invalid account details");
            }

            // Process debit in Naira equivalent
            String coreBankingRef = coreBankingService.debitAccount(
                    request.getAccountNumber(),
                    conversion.getNairaEquivalent()
            );

            // Update transaction to SUCCESS
            transaction = updateTransactionStatus(
                    reference,
                    TransactionStatus.SUCCESS,
                    null,
                    coreBankingRef
            );

            log.info("Foreign payment processed successfully: {}", reference);
            return buildPaymentResponse(transaction, "Foreign payment processed successfully");

        } catch (InsufficientBalanceException e) {
            updateTransactionStatus(reference, TransactionStatus.FAILED, e.getMessage(), null);
            throw e;
        } catch (Exception e) {
            updateTransactionStatus(reference, TransactionStatus.FAILED, e.getMessage(), null);
            throw new PaymentProcessingException("Payment processing failed: " + e.getMessage(), e);
        }
    }

    /**
     * Check if transaction with idempotency key already exists
     */
    private void checkIdempotency(String idempotencyKey) {
        Optional<Transaction> existing = isStoredProcedureMode()
                ? transactionRepositoryCustom.findByIdempotencyKeySP(idempotencyKey)
                : transactionRepository.findByIdempotencyKey(idempotencyKey);

        if (existing.isPresent()) {
            log.warn("Duplicate transaction detected with idempotency key: {}", idempotencyKey);
            throw new DuplicateTransactionException(
                    "Transaction with this idempotency key already exists: " + existing.get().getReference()
            );
        }
    }

    /**
     * Build local transaction entity
     */
    private Transaction buildLocalTransaction(LocalPaymentRequest request, String reference) {
        return Transaction.builder()
                .reference(reference)
                .idempotencyKey(request.getIdempotencyKey())
                .accountNumber(request.getAccountNumber())
                .accountName(request.getAccountName())
                .beneficiaryAccount(request.getBeneficiaryAccount())
                .beneficiaryName(request.getBeneficiaryName())
                .beneficiaryBank(request.getBeneficiaryBank())
                .amount(request.getAmount())
                .currencyCode("NGN")
                .nairaEquivalent(request.getAmount())
                .exchangeRate(BigDecimal.ONE)
                .transactionType(TransactionType.LOCAL_PAYMENT)
                .status(TransactionStatus.PENDING)
                .description("Local Payment")
                .narration(request.getNarration())
                .build();
    }

    /**
     * Build foreign transaction entity
     */
    private Transaction buildForeignTransaction(ForeignPaymentRequest request, String reference,
                                                ConversionResult conversion) {
        return Transaction.builder()
                .reference(reference)
                .idempotencyKey(request.getIdempotencyKey())
                .accountNumber(request.getAccountNumber())
                .accountName(request.getAccountName())
                .beneficiaryAccount(request.getBeneficiaryAccount())
                .beneficiaryName(request.getBeneficiaryName())
                .beneficiaryBank(request.getBeneficiaryBank())
                .amount(request.getAmount())
                .currencyCode(request.getCurrencyCode())
                .nairaEquivalent(conversion.getNairaEquivalent())
                .exchangeRate(conversion.getExchangeRate())
                .transactionType(TransactionType.FOREIGN_PAYMENT)
                .status(TransactionStatus.PENDING)
                .description("Foreign Payment - " + request.getCurrencyCode() + " to NGN")
                .narration(request.getNarration())
                .build();
    }

    /**
     * Save transaction using query type configuration
     */
    private Transaction saveTransaction(Transaction transaction) {
        if (isStoredProcedureMode()) {
            return transactionRepositoryCustom.saveTransactionSP(transaction);
        } else {
            return transactionRepository.save(transaction);
        }
    }

    /**
     * Update transaction status
     */
    private Transaction updateTransactionStatus(String reference, TransactionStatus status,
                                                String failureReason, String coreBankingRef) {
        if (isStoredProcedureMode()) {
            return transactionRepositoryCustom.updateTransactionStatusSP(
                    reference, status, failureReason, coreBankingRef
            );
        } else {
            Transaction transaction = transactionRepository.findByReference(reference)
                    .orElseThrow(() -> new PaymentProcessingException("Transaction not found: " + reference));

            transaction.setStatus(status);
            transaction.setFailureReason(failureReason);
            transaction.setCoreBankingReference(coreBankingRef);

            if (status == TransactionStatus.SUCCESS || status == TransactionStatus.FAILED) {
                transaction.setProcessedAt(LocalDateTime.now());
            }

            return transactionRepository.save(transaction);
        }
    }

    /**
     * Build payment response DTO
     */
    private PaymentResponse buildPaymentResponse(Transaction transaction, String message) {
        return PaymentResponse.builder()
                .reference(transaction.getReference())
                .accountNumber(transaction.getAccountNumber())
                .beneficiaryAccount(transaction.getBeneficiaryAccount())
                .amount(transaction.getAmount())
                .currencyCode(transaction.getCurrencyCode())
                .nairaEquivalent(transaction.getNairaEquivalent())
                .exchangeRate(transaction.getExchangeRate())
                .status(transaction.getStatus())
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Generate unique transaction reference
     */
    private String generateReference(String prefix) {
        return prefix + "-" + System.currentTimeMillis() + "-" +
                UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * Check if stored procedure mode is enabled
     */
    private boolean isStoredProcedureMode() {
        return appConfig.getDatabase().getQueryType() == QueryType.STORED_PROCEDURE;
    }
}