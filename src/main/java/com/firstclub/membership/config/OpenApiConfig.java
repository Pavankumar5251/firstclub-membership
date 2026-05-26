package com.firstclub.membership.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI firstClubMembershipOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("FirstClub Membership API")
                        .description("Backend API for the FirstClub tiered membership program. " +
                                "Supports plans, tiers, subscriptions, purchase tracking, automatic tier evaluation, " +
                                "manual overrides, audit logging, and runtime configuration management.")
                        .version("v1.0"));
    }
}
