package com.payme.payment_processor.config;

import com.payme.payment_processor.enums.QueryType;
import lombok.Getter;
import lombok.Setter;
import org.modelmapper.ModelMapper;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ClientHttpConnector;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
@ConfigurationProperties(prefix = "app")
@Getter
@Setter
public class AppConfig {

    private Database database = new Database();
    private Currency currency = new Currency();
    private Transaction transaction = new Transaction();
    private boolean useStoredProcedures; // Maps to app.features.use-stored-procedures

    @Getter
    @Setter
    public static class Database {
        private QueryType queryType = QueryType.NATIVE_QUERY;
    }

    @Getter
    @Setter
    public static class Currency {
        private Api api = new Api();

        @Getter
        @Setter
        public static class Api {
            private String baseUrl;  // Maps to app.currency.base-url
            private int timeout;      // Maps to app.currency.timeout
            private String apiKey;   // Maps to app.currency.api-key
        }
    }

    @Getter
    @Setter
    public static class Transaction {
        private int timeout;  // Maps to app.idempotency.timeout-minutes
    }

    @Bean
    public ModelMapper modelMapper() {
        return new ModelMapper();
    }

    @Bean
    public WebClient webClient() {
        // Configure WebClient with timeout from app.currency.api.timeout
        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofSeconds(currency.getApi().getTimeout()));
        ClientHttpConnector connector = new ReactorClientHttpConnector(httpClient);

        return WebClient.builder()
                .baseUrl(currency.getApi().getBaseUrl()) // Set base URL from properties
                .defaultHeader("Authorization", "Bearer " + currency.getApi().getApiKey()) // Optional: Add API key
                .clientConnector(connector)
                .build();
    }
}