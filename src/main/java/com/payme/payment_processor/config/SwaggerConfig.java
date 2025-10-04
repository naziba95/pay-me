package com.payme.payment_processor.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI paymentProcessorOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Payment Processor API")
                        .description("Enterprise-grade payment processing system for local and foreign transactions")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("API Support")
                                .email("support@enterprise.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")));
    }
}