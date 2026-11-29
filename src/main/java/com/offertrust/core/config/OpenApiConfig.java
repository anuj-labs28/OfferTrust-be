package com.offertrust.core.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI offerTrustOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("OfferTrust API")
                        .version("v1.0.0")
                        .description("Transparent and Verified Recruitment Offer Portal — REST API with JWT Authentication, RBAC, Rate Limiting, Consent-Based Compensation Sharing, Fraud Reporting, and Blacklist Governance.")
                        .contact(new Contact().name("OfferTrust Engineering").email("support@offertrust.io")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste your JWT Access Token here")));
    }
}
