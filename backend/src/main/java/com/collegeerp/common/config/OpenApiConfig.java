package com.collegeerp.common.config;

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
    public OpenAPI collegeErpOpenApi() {
        final String bearerScheme = "bearerAuth";
        final String tenantHeaderScheme = "tenantHeader";

        return new OpenAPI()
                .info(new Info()
                        .title("College ERP & Parent Ecosystem API")
                        .version("v1.0")
                        .description("Multi-Tenant College ERP Core REST API"))
                .addSecurityItem(new SecurityRequirement()
                        .addList(bearerScheme)
                        .addList(tenantHeaderScheme))
                .components(new Components()
                        .addSecuritySchemes(bearerScheme, new SecurityScheme()
                                .name(bearerScheme)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT"))
                        .addSecuritySchemes(tenantHeaderScheme, new SecurityScheme()
                                .name("X-College-ID")
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)));
    }
}