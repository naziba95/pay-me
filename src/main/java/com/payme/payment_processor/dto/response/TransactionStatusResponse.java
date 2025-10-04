package com.payme.payment_processor.dto.response;
import com.payme.payment_processor.enums.TransactionStatus;
import com.payme.payment_processor.enums.TransactionType;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionStatusResponse {
    private String reference;
    private String accountNumber;
    private String accountName;
    private String beneficiaryAccount;
    private String beneficiaryName;
    private String beneficiaryBank;
    private BigDecimal amount;
    private String currencyCode;
    private BigDecimal nairaEquivalent;
    private BigDecimal exchangeRate;
    private TransactionType transactionType;
    private TransactionStatus status;
    private String description;
    private String failureReason;
    private String coreBankingReference;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime processedAt;
}
