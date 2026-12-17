package br.com.bassi.tessera.ticket.controller;

import br.com.bassi.tessera.ticket.TestcontainersConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OpenApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Deve documentar a compra com o header Idempotency-Key e as respostas de erro")
    void deveDocumentarCompra() throws Exception {

        //Act & Assert
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Tessera - Ticket Service"))
                .andExpect(jsonPath("$.paths['/api/pedidos'].post.parameters[0].name").value("Idempotency-Key"))
                .andExpect(jsonPath("$.paths['/api/pedidos'].post.parameters[0].required").value(true))
                .andExpect(jsonPath("$.paths['/api/pedidos'].post.responses.keys()").value(hasItems("201", "400", "404", "409", "422")))
                .andExpect(jsonPath("$.paths['/api/pedidos/{id}'].get").exists());
    }

    @Test
    @DisplayName("Deve disponibilizar a página do Swagger UI")
    void deveDisponibilizarSwaggerUi() throws Exception {

        //Act & Assert
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
