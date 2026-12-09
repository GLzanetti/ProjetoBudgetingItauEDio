package br.com.ItauDIO.Budgeting.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI budgetingOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Budgeting API")
                        .description("API de gerenciamento de transações financeiras com assistente de IA por voz e texto.")
                        .version("v1"));
    }
}
