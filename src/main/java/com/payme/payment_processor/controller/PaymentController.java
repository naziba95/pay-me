package com.payme.payment_processor.controller;


import com.payme.payment_processor.dto.request.ForeignPaymentRequest;
import com.payme.payment_processor.dto.request.LocalPaymentRequest;
import com.payme.payment_processor.dto.response.ApiResponse;
import com.payme.payment_processor.dto.response.PaymentResponse;
import com.payme.payment_processor.dto.response.TransactionStatusResponse;
import com.payme.payment_processor.exception.TransactionNotFoundException;
import com.payme.payment_processor.service.PaymentService;
import com.payme.payment_processor.service.TransactionQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/payments")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Payment", description = "Payment processing endpoints")
public class PaymentController {

    private final PaymentService paymentService;
    private final TransactionQueryService transactionQueryService;

    /**
     * Process local payment (NGN to NGN)
     */
    @PostMapping("/local")
   @Operation(summary = "Process Local Payment",
            description = "Process local payment in Naira (NGN)")
    public ResponseEntity<ApiResponse<PaymentResponse>> processLocalPayment(
            @Valid @RequestBody LocalPaymentRequest request) {

        log.info("Received local payment request for account: {}", request.getAccountNumber());

        PaymentResponse response = paymentService.processLocalPayment(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Local payment processed successfully", response));
    }

    /**
     * Process foreign payment with currency conversion
     */
    @PostMapping("/foreign")
    @Operation(summary = "Process Foreign Payment",
            description = "Process foreign payment with automatic currency conversion to Naira")
    public ResponseEntity<ApiResponse<PaymentResponse>> processForeignPayment(
            @Valid @RequestBody ForeignPaymentRequest request) {

        log.info("Received foreign payment request for account: {} in currency: {}",
                request.getAccountNumber(), request.getCurrencyCode());

        PaymentResponse response = paymentService.processForeignPayment(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Foreign payment processed successfully", response));
    }


    /**
     * Query transaction status by reference
     */
    @GetMapping("/status/{reference}")
    @Operation(summary = "Query Transaction Status",
    description = "Retrieve the status of a transaction by its reference")
    public ResponseEntity<ApiResponse<TransactionStatusResponse>> getTransactionStatus(
            @PathVariable String reference) {

        log.info("Received transaction status query for reference: {}", reference);

        try {
            TransactionStatusResponse response = transactionQueryService.getTransactionStatus(reference);
            return ResponseEntity
                    .status(HttpStatus.OK)
                    .body(ApiResponse.success("Transaction status retrieved successfully", response));
        } catch (TransactionNotFoundException e) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

        @GetMapping("/test")
        public String TestMethod(){
            return "Hello world";
        }

}

