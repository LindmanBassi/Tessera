package br.com.bassi.tessera.ticket.controller;

import br.com.bassi.tessera.ticket.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class EventoControllerTest {

    private static final Instant DAQUI_A_UM_MES = Instant.now().plus(30, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);

    @Autowired
    private MockMvc mockMvc;

    private ResultActions criarEvento(Instant iniciaEm) throws Exception {
        return mockMvc.perform(post("/api/eventos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nome": "Show", "local": "Arena", "iniciaEm": "%s"}
                        """.formatted(iniciaEm)));
    }

    private String criarEventoId() throws Exception {
        var resposta = criarEvento(DAQUI_A_UM_MES).andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.id");
    }

    private ResultActions criarLote(Object eventoId, String nome, String preco, int quantidade) throws Exception {
        return mockMvc.perform(post("/api/eventos/{id}/lotes", eventoId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nome": "%s", "preco": %s, "quantidade": %d}
                        """.formatted(nome, preco, quantidade)));
    }

    @Nested
    class criar {

        @Test
        @DisplayName("Deve criar o evento e retornar 201 com Location")
        void deveCriarEvento() throws Exception {

            //Act & Assert
            criarEvento(DAQUI_A_UM_MES)
                    .andExpect(status().isCreated())
                    .andExpect(header().exists("Location"))
                    .andExpect(jsonPath("$.nome").value("Show"))
                    .andExpect(jsonPath("$.iniciaEm").value(DAQUI_A_UM_MES.toString()))
                    .andExpect(jsonPath("$.lotes").isEmpty());
        }

        @Test
        @DisplayName("Deve retornar 422 quando o evento começar no passado")
        void deveRetornar422QuandoEventoNoPassado() throws Exception {

            //Act & Assert
            criarEvento(Instant.now().minus(1, ChronoUnit.DAYS))
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.detail").value("Evento não pode começar no passado"));
        }

        @Test
        @DisplayName("Deve retornar 400 com os campos inválidos")
        void deveRetornar400QuandoCamposInvalidos() throws Exception {

            //Act & Assert
            mockMvc.perform(post("/api/eventos")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"nome": " "}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$['campos-invalidos'][*].campo").value(containsInAnyOrder("nome", "local", "iniciaEm")));
        }
    }

    @Nested
    class criarLote {

        @Test
        @DisplayName("Deve criar o lote com todo o estoque disponível")
        void deveCriarLote() throws Exception {

            //Arrange
            var eventoId = criarEventoId();

            //Act & Assert
            criarLote(eventoId, "Pista", "150.00", 100)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.preco").value(150.00))
                    .andExpect(jsonPath("$.quantidadeTotal").value(100))
                    .andExpect(jsonPath("$.quantidadeDisponivel").value(100));
        }

        @Test
        @DisplayName("Deve retornar 404 quando o evento não existir")
        void deveRetornar404QuandoEventoNaoExistir() throws Exception {

            //Act & Assert
            criarLote(UUID.randomUUID(), "Pista", "150.00", 100)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Evento não encontrado"));
        }

        @Test
        @DisplayName("Deve retornar 400 quando o preço for negativo, tiver mais de 2 casas ou a quantidade for zero")
        void deveRetornar400QuandoCamposInvalidos() throws Exception {

            //Arrange
            var eventoId = criarEventoId();

            //Act & Assert
            criarLote(eventoId, "Pista", "-1", 0)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$['campos-invalidos'][*].campo").value(containsInAnyOrder("preco", "quantidade")));

            criarLote(eventoId, "Pista", "10.999", 1)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$['campos-invalidos'][0].mensagem").value("Preço deve ter no máximo 2 casas decimais"));
        }
    }

    @Nested
    class buscar {

        @Test
        @DisplayName("Deve mostrar o estoque do lote baixando depois de uma compra")
        void deveMostrarEstoqueBaixandoDepoisDeCompra() throws Exception {

            //Arrange
            var eventoId = criarEventoId();
            criarLote(eventoId, "Camarote", "400.00", 50);
            var resposta = criarLote(eventoId, "Pista", "150.00", 100).andReturn().getResponse().getContentAsString();
            String pistaId = JsonPath.read(resposta, "$.id");

            mockMvc.perform(post("/api/pedidos")
                    .header("Idempotency-Key", UUID.randomUUID())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"loteId": "%s", "quantidade": 3}
                            """.formatted(pistaId)));

            //Act & Assert
            mockMvc.perform(get("/api/eventos/{id}", eventoId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.lotes.length()").value(2))
                    .andExpect(jsonPath("$.lotes[0].nome").value("Pista"))
                    .andExpect(jsonPath("$.lotes[0].quantidadeDisponivel").value(97))
                    .andExpect(jsonPath("$.lotes[1].nome").value("Camarote"))
                    .andExpect(jsonPath("$.lotes[1].quantidadeDisponivel").value(50));
        }

        @Test
        @DisplayName("Deve retornar 404 quando o evento não existir")
        void deveRetornar404QuandoEventoNaoExistir() throws Exception {

            //Act & Assert
            mockMvc.perform(get("/api/eventos/{id}", UUID.randomUUID()))
                    .andExpect(status().isNotFound());
        }
    }
}
