package org.ikigaidigital.infrastructure.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

// A relative server URL: Swagger UI calls the host it was loaded from, and the committed contract does not depend on
// a host or port.
@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(
        info = @Info(
                title = "Time Deposit API",
                version = "1.0",
                description = "XA Bank time deposits: retrieve them with their withdrawals, and apply the monthly "
                        + "interest to every balance."),
        servers = @Server(url = "/"))
class OpenApiConfig {
}
