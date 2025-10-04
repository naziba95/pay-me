package com.payme.payment_processor.service;

import com.payme.payment_processor.config.AppConfig;
import com.payme.payment_processor.exception.CurrencyConversionException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class CurrencyConversionService {

    private final WebClient webClient;
    private final AppConfig appConfig;

    /**
     * Converts foreign currency amount to Naira
     * Uses exchangerate-api.com (free tier)
     *
     * @param amount Amount in foreign currency
     * @param fromCurrency Source currency code (e.g., USD, GBP)
     * @return ConversionResult with Naira equivalent and exchange rate
     */
    public ConversionResult convertToNaira(BigDecimal amount, String fromCurrency) {
        log.info("Converting {} {} to NGN", amount, fromCurrency);

        try {
            if ("NGN".equalsIgnoreCase(fromCurrency)) {
                // No conversion needed
                return new ConversionResult(amount, BigDecimal.ONE);
            }

            // Get exchange rate
            BigDecimal exchangeRate = getExchangeRate(fromCurrency, "NGN");

            // Calculate Naira equivalent
            BigDecimal nairaEquivalent = amount.multiply(exchangeRate)
                    .setScale(2, RoundingMode.HALF_UP);

            log.info("Conversion successful: {} {} = {} NGN (Rate: {})",
                    amount, fromCurrency, nairaEquivalent, exchangeRate);

            return new ConversionResult(nairaEquivalent, exchangeRate);

        } catch (Exception e) {
            log.error("Currency conversion failed: {}", e.getMessage(), e);
            throw new CurrencyConversionException("Failed to convert currency: " + e.getMessage(), e);
        }
    }

    /**
     * Gets exchange rate from API with caching
     * Cache expires after 1 hour
     */
    @Cacheable(value = "exchangeRates", key = "#fromCurrency + '-' + #toCurrency")
    public BigDecimal getExchangeRate(String fromCurrency, String toCurrency) {
        log.info("Fetching exchange rate: {} to {}", fromCurrency, toCurrency);

        try {
            String url = appConfig.getCurrency().getApi().getBaseUrl() + "/" + fromCurrency;

            ExchangeRateResponse response = webClient.get()
                    .uri(url)
                    .retrieve()
                    .bodyToMono(ExchangeRateResponse.class)
                    .timeout(Duration.ofMillis(appConfig.getCurrency().getApi().getTimeout()))
                    .block();

            if (response == null || response.getRates() == null) {
                throw new CurrencyConversionException("Invalid response from currency API");
            }

            BigDecimal rate = response.getRates().get(toCurrency);
            if (rate == null) {
                throw new CurrencyConversionException("Exchange rate not found for currency: " + toCurrency);
            }

            log.info("Exchange rate fetched successfully: 1 {} = {} {}", fromCurrency, rate, toCurrency);
            return rate;

        } catch (Exception e) {
            log.error("Failed to fetch exchange rate: {}", e.getMessage());
            throw new CurrencyConversionException("Failed to fetch exchange rate: " + e.getMessage(), e);
        }
    }

    /**
     * Result of currency conversion
     */
    @Data
    @RequiredArgsConstructor
    public static class ConversionResult {
        private final BigDecimal nairaEquivalent;
        private final BigDecimal exchangeRate;
    }

    /**
     * Response from exchangerate-api.com
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class ExchangeRateResponse {
        @JsonProperty("base")
        private String base;

        @JsonProperty("rates")
        private Map<String, BigDecimal> rates;

        @JsonProperty("date")
        private String date;
    }
}
