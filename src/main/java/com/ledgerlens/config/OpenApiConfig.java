package com.ledgerlens.config;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

// Swagger UI is at /swagger-ui.html. Paste a token from /api/auth/login into "Authorize"
// and every request made from the page sends it as a bearer token.
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "LedgerLens API", version = "0.0.1", description = "Personal spending API"),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
