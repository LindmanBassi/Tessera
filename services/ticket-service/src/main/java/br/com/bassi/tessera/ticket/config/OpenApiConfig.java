package br.com.bassi.tessera.ticket.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Tessera - Ticket Service")
                        .description("Venda de ingressos sem overselling: compra de pedidos com controle de estoque concorrente, idempotency key e confirmação assíncrona do pagamento.")
                        .version("v0.2"));
    }
}
