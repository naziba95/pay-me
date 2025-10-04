package com.payme.payment_processor.service;

import com.payme.payment_processor.config.AppConfig;
import com.payme.payment_processor.dto.response.TransactionStatusResponse;
import com.payme.payment_processor.entity.Transaction;
import com.payme.payment_processor.enums.QueryType;
import com.payme.payment_processor.exception.TransactionNotFoundException;
import com.payme.payment_processor.repository.TransactionRepository;
import com.payme.payment_processor.repository.TransactionRepositoryCustom;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionQueryService {

    private final TransactionRepository transactionRepository;
    private final TransactionRepositoryCustom transactionRepositoryCustom;
    private final AppConfig appConfig;
    private final ModelMapper modelMapper;

    /**
     * Get transaction status by reference
     * Uses configured query type (native query or stored procedure)
     *
     * @param reference Transaction reference
     * @return TransactionStatusResponse
     */
    @Transactional(readOnly = true)
    public TransactionStatusResponse getTransactionStatus(String reference) {
        log.info("Querying transaction status for reference: {} using {}",
                reference, appConfig.getDatabase().getQueryType());

        Transaction transaction = findTransactionByReference(reference);

        log.info("Transaction found: {} with status: {}", reference, transaction.getStatus());
        return mapToStatusResponse(transaction);
    }

    /**
     * Find transaction by reference using configured query type
     */
    private Transaction findTransactionByReference(String reference) {
        Optional<Transaction> transactionOpt;

        if (appConfig.getDatabase().getQueryType() == QueryType.STORED_PROCEDURE) {
            log.debug("Using stored procedure to fetch transaction");
            transactionOpt = transactionRepositoryCustom.findByReferenceSP(reference);
        } else {
            log.debug("Using native query to fetch transaction");
            transactionOpt = transactionRepository.findByReferenceNative(reference);
        }

        return transactionOpt.orElseThrow(() ->
                new TransactionNotFoundException("Transaction not found with reference: " + reference)
        );
    }

    /**
     * Map Transaction entity to TransactionStatusResponse DTO
     */
    private TransactionStatusResponse mapToStatusResponse(Transaction transaction) {
        return modelMapper.map(transaction, TransactionStatusResponse.class);
    }
}
