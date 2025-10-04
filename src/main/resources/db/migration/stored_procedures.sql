-- File: src/main/resources/db/stored_procedures.sql
-- Stored Procedures for Payment Processor

USE PaymentDB;
GO

-- 1. Get Transaction by Reference
IF OBJECT_ID('dbo.sp_GetTransactionByReference', 'P') IS NOT NULL
    DROP PROCEDURE dbo.sp_GetTransactionByReference;
GO

CREATE PROCEDURE sp_GetTransactionByReference
    @reference NVARCHAR(50)
AS
BEGIN
    SET NOCOUNT ON;

    SELECT id, reference, idempotency_key, account_number, account_name,
           beneficiary_account, beneficiary_name, beneficiary_bank,
           amount, currency_code, naira_equivalent, exchange_rate,
           transaction_type, status, description, failure_reason,
           core_banking_reference, narration, created_at, updated_at,
           processed_at, version
    FROM transactions
    WHERE reference = @reference;
END;
GO

-- 2. Get Transaction by Idempotency Key
IF OBJECT_ID('dbo.sp_GetTransactionByIdempotencyKey', 'P') IS NOT NULL
    DROP PROCEDURE dbo.sp_GetTransactionByIdempotencyKey;
GO

CREATE PROCEDURE sp_GetTransactionByIdempotencyKey
    @idempotencyKey NVARCHAR(100)
AS
BEGIN
    SET NOCOUNT ON;

    SELECT id, reference, idempotency_key, account_number, account_name,
           beneficiary_account, beneficiary_name, beneficiary_bank,
           amount, currency_code, naira_equivalent, exchange_rate,
           transaction_type, status, description, failure_reason,
           core_banking_reference, narration, created_at, updated_at,
           processed_at, version
    FROM transactions
    WHERE idempotency_key = @idempotencyKey;
END;
GO

-- 3. Insert Transaction
IF OBJECT_ID('dbo.sp_InsertTransaction', 'P') IS NOT NULL
    DROP PROCEDURE dbo.sp_InsertTransaction;
GO

CREATE PROCEDURE sp_InsertTransaction
    @reference NVARCHAR(50),
    @idempotencyKey NVARCHAR(100),
    @accountNumber NVARCHAR(20),
    @accountName NVARCHAR(100),
    @beneficiaryAccount NVARCHAR(20),
    @beneficiaryName NVARCHAR(100),
    @beneficiaryBank NVARCHAR(100),
    @amount DECIMAL(19,2),
    @currencyCode NVARCHAR(3),
    @nairaEquivalent DECIMAL(19,2),
    @exchangeRate DECIMAL(19,6),
    @transactionType NVARCHAR(20),
    @status NVARCHAR(20),
    @description NVARCHAR(500),
    @narration NVARCHAR(200),
    @transactionId BIGINT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;

    BEGIN TRY
        INSERT INTO transactions (
            reference, idempotency_key, account_number, account_name,
            beneficiary_account, beneficiary_name, beneficiary_bank,
            amount, currency_code, naira_equivalent, exchange_rate,
            transaction_type, status, description, narration, created_at
        )
        VALUES (
            @reference, @idempotencyKey, @accountNumber, @accountName,
            @beneficiaryAccount, @beneficiaryName, @beneficiaryBank,
            @amount, @currencyCode, @nairaEquivalent, @exchangeRate,
            @transactionType, @status, @description, @narration, GETDATE()
        );

        SET @transactionId = SCOPE_IDENTITY();
    END TRY
    BEGIN CATCH
        THROW;
    END CATCH
END;
GO

-- 4. Update Transaction Status
IF OBJECT_ID('dbo.sp_UpdateTransactionStatus', 'P') IS NOT NULL
    DROP PROCEDURE dbo.sp_UpdateTransactionStatus;
GO

CREATE PROCEDURE sp_UpdateTransactionStatus
    @reference NVARCHAR(50),
    @status NVARCHAR(20),
    @failureReason NVARCHAR(500) = NULL,
    @coreBankingReference NVARCHAR(50) = NULL
AS
BEGIN
    SET NOCOUNT ON;

    BEGIN TRY
        UPDATE transactions
        SET status = @status,
            failure_reason = @failureReason,
            core_banking_reference = @coreBankingReference,
            processed_at = CASE
                WHEN @status IN ('SUCCESS', 'FAILED') THEN GETDATE()
                ELSE processed_at
            END,
            updated_at = GETDATE()
        WHERE reference = @reference;

        IF @@ROWCOUNT = 0
        BEGIN
            RAISERROR('Transaction not found', 16, 1);
        END
    END TRY
    BEGIN CATCH
        THROW;
    END CATCH
END;
GO

-- 5. Get Transactions for Reconciliation
IF OBJECT_ID('dbo.sp_GetTransactionsForReconciliation', 'P') IS NOT NULL
    DROP PROCEDURE dbo.sp_GetTransactionsForReconciliation;
GO

CREATE PROCEDURE sp_GetTransactionsForReconciliation
    @startDate DATETIME2,
    @endDate DATETIME2
AS
BEGIN
    SET NOCOUNT ON;

    SELECT id, reference, idempotency_key, account_number, account_name,
           beneficiary_account, beneficiary_name, beneficiary_bank,
           amount, currency_code, naira_equivalent, exchange_rate,
           transaction_type, status, description, failure_reason,
           core_banking_reference, narration, created_at, updated_at,
           processed_at, version
    FROM transactions
    WHERE created_at >= @startDate AND created_at < @endDate
    ORDER BY created_at DESC;
END;
GO

-- 6. Count Transactions by Date and Status
IF OBJECT_ID('dbo.sp_CountTransactionsByDateAndStatus', 'P') IS NOT NULL
    DROP PROCEDURE dbo.sp_CountTransactionsByDateAndStatus;
GO

CREATE PROCEDURE sp_CountTransactionsByDateAndStatus
    @startDate DATETIME2,
    @endDate DATETIME2,
    @status NVARCHAR(20),
    @transactionCount BIGINT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;

    SELECT @transactionCount = COUNT(*)
    FROM transactions
    WHERE created_at >= @startDate
      AND created_at < @endDate
      AND status = @status;
END;
GO

PRINT 'Stored procedures created successfully';