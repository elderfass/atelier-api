package com.clscode.atelier.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI atelierOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ATELIER API")
                        .version("0.6.0")
                        .description("API de comprobantes y control básico para talleres mecánicos (CLSCODE S.A.S). "
                                + "Fases 1-4: acceso, usuarios, taller, comprobantes (con vehículo y servicios escritos en cada factura), resúmenes, PDF y pantalla web (documento interno: no es factura electrónica DIAN)."))
                .addSecurityItem(new SecurityRequirement().addList("bearer-jwt"))
                .components(new Components().addSecuritySchemes("bearer-jwt",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
