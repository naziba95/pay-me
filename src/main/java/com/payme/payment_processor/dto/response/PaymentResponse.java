package com.payme.payment_processor.dto.response;

import com.payme.payment_processor.enums.TransactionStatus;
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
public class PaymentResponse {
    private String reference;
    private String accountNumber;
    private String beneficiaryAccount;
    private BigDecimal amount;
    private String currencyCode;
    private BigDecimal nairaEquivalent;
    private BigDecimal exchangeRate;
    private TransactionStatus status;
    private String message;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime timestamp;
}
