package com.payme.payment_processor.service;


import com.payme.payment_processor.exception.InsufficientBalanceException;
import com.payme.payment_processor.exception.PaymentProcessingException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Random;
import java.util.UUID;

/**
 * Mock Core Banking Service
 * In production, this would integrate with actual banking systems
 */
@Service
@Slf4j
public class CoreBankingService {

    private final Random random = new Random();

    /**
     * Simulates account debit operation
     * @param accountNumber Account to debit
     * @param amount Amount to debit
     * @return Core banking reference number
     */
    public String debitAccount(String accountNumber, BigDecimal amount) {
        log.info("Attempting to debit account: {} with amount: {}", accountNumber, amount);

        // Simulate processing delay
        simulateProcessingDelay();

        // Simulate random scenarios (90% success rate)
        int scenario = random.nextInt(100);

        if (scenario < 5) {
            // 5% chance of insufficient balance
            log.error("Insufficient balance for account: {}", accountNumber);
            throw new InsufficientBalanceException("Insufficient balance in account: " + accountNumber);
        } else if (scenario < 10) {
            // 5% chance of system error
            log.error("System error during debit for account: {}", accountNumber);
            throw new PaymentProcessingException("Core banking system temporarily unavailable");
        }

        // Success - generate core banking reference
        String cbReference = "CBK" + UUID.randomUUID().toString().substring(0, 13).toUpperCase();
        log.info("Successfully debited account: {} with reference: {}", accountNumber, cbReference);

        return cbReference;
    }

    /**
     * Validates account details
     * @param accountNumber Account number
     * @param accountName Account name
     * @return true if valid
     */
    public boolean validateAccount(String accountNumber, String accountName) {
        log.info("Validating account: {} with name: {}", accountNumber, accountName);

        // Simple validation - account number must be 10 digits
        if (accountNumber == null || !accountNumber.matches("^[0-9]{10}$")) {
            log.error("Invalid account number format: {}", accountNumber);
            return false;
        }

        // In production, verify account name matches account number
        return true;
    }

    /**
     * Checks account balance
     * @param accountNumber Account number
     * @return Available balance
     */
    public BigDecimal checkBalance(String accountNumber) {
        log.info("Checking balance for account: {}", accountNumber);

        // Mock balance - return random amount between 100,000 and 10,000,000
        BigDecimal balance = BigDecimal.valueOf(100000 + random.nextInt(9900000));
        log.info("Balance for account {}: {}", accountNumber, balance);

        return balance;
    }

    /**
     * Simulates processing delay (100-500ms)
     */
    private void simulateProcessingDelay() {
        try {
            Thread.sleep(100 + random.nextInt(400));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Processing delay interrupted", e);
        }
    }
}