package com.bookmydoc.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI bookMyDocOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("BookMyDOC API")
                        .version("1.0.0")
                        .description("REST API for browsing doctors, booking appointments with double-booking protection, viewing patient appointments, and cancelling appointments."));
    }
}
