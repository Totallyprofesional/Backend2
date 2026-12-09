package com.petsalud.backendpetsalud.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

    // Esquema de documentacion sobre el sistema.
    @Bean
    public OpenAPI petsaludOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("API PETSALUD")
                .description("Backend del sistema Petsalud: citas, mascotas, "
                    + "historiales, ventas, notificaciones y ofertas.")
                .version("1.0.0"))
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
            .components(new Components()
                    .addSecuritySchemes("bearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}