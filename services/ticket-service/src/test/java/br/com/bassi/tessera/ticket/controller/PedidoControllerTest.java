package br.com.bassi.tessera.ticket.controller;

import br.com.bassi.tessera.ticket.TestcontainersConfiguration;
import br.com.bassi.tessera.ticket.domain.Evento;
import br.com.bassi.tessera.ticket.domain.Lote;
import br.com.bassi.tessera.ticket.repository.EventoRepository;
import br.com.bassi.tessera.ticket.repository.LoteRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PedidoControllerTest {

    private static final int ESTOQUE = 10;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventoRepository eventoRepository;

    @Autowired
    private LoteRepository loteRepository;

    private Lote pista;

    @BeforeEach
    void setUp() {
        var show = eventoRepository.save(new Evento("Show", "Arena", Instant.parse("2027-03-20T23:00:00Z"), Instant.parse("2026-12-01T00:00:00Z")));
        pista = loteRepository.save(new Lote(show, "Pista", new BigDecimal("150.00"), ESTOQUE));
    }

    private ResultActions comprar(Object chave, String corpo) throws Exception {
        return mockMvc.perform(post("/api/pedidos")
                .header("Idempotency-Key", chave)
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo));
    }

    private ResultActions comprar(Object chave, Object loteId, int quantidade) throws Exception {
        return comprar(chave, """
                {"loteId": "%s", "quantidade": %d}
                """.formatted(loteId, quantidade));
    }

    private ResultActions comprar(String corpo) throws Exception {
        return comprar(UUID.randomUUID(), corpo);
    }

    private ResultActions comprar(Object loteId, int quantidade) throws Exception {
        return comprar(UUID.randomUUID(), loteId, quantidade);
    }

    private int estoqueAtual() {
        return loteRepository.findById(pista.getId()).orElseThrow().getQuantidadeDisponivel();
    }

    @Nested
    class comprar {

        @Test
        @DisplayName("Deve criar o pedido, retornar 201 com Location e baixar o estoque")
        void deveCriarPedido() throws Exception {

            //Act & Assert
            comprar(pista.getId(), 2)
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", startsWith("/api/pedidos/")))
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.loteId").value(pista.getId().toString()))
                    .andExpect(jsonPath("$.quantidade").value(2))
                    .andExpect(jsonPath("$.criadoEm").exists());

            assertEquals(ESTOQUE - 2, estoqueAtual());
        }

        @Test
        @DisplayName("Deve retornar 409 quando o estoque for insuficiente")
        void deveRetornar409QuandoEstoqueInsuficiente() throws Exception {

            //Arrange
            comprar(pista.getId(), 6);

            //Act & Assert
            comprar(pista.getId(), 5)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.title").value("Estoque insuficiente"));

            assertEquals(ESTOQUE - 6, estoqueAtual());
        }

        @Test
        @DisplayName("Deve retornar 404 quando o lote não existir")
        void deveRetornar404QuandoLoteNaoExistir() throws Exception {

            //Act & Assert
            comprar(UUID.randomUUID(), 1)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Lote não encontrado"));
        }

        @Test
        @DisplayName("Deve retornar 400 com os campos inválidos quando a validação falhar")
        void deveRetornar400QuandoCamposInvalidos() throws Exception {

            //Act & Assert
            comprar("""
                    {"quantidade": 7}
                    """)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Parâmetros inválidos"))
                    .andExpect(jsonPath("$['campos-invalidos'][*].campo").value(containsInAnyOrder("loteId", "quantidade")));

            assertEquals(ESTOQUE, estoqueAtual());
        }

        @Test
        @DisplayName("Deve retornar 400 quando o corpo estiver malformado")
        void deveRetornar400QuandoCorpoMalformado() throws Exception {

            //Act & Assert
            comprar("""
                    {"loteId": "nao-e-um-uuid", "quantidade": 1}
                    """)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Requisição inválida"));
        }
    }

    @Nested
    class idempotencia {

        @Test
        @DisplayName("Deve devolver o mesmo pedido e baixar o estoque uma vez só quando a chave for reenviada")
        void deveDevolverMesmoPedidoQuandoChaveReenviada() throws Exception {

            //Arrange
            var chave = UUID.randomUUID();
            var primeira = comprar(chave, pista.getId(), 2).andReturn().getResponse().getContentAsString();
            String idPrimeira = JsonPath.read(primeira, "$.id");

            //Act & Assert
            comprar(chave, pista.getId(), 2)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(idPrimeira));

            assertEquals(ESTOQUE - 2, estoqueAtual());
        }

        @Test
        @DisplayName("Deve retornar 422 quando a chave for reenviada com dados diferentes")
        void deveRetornar422QuandoChaveReenviadaComDadosDiferentes() throws Exception {

            //Arrange
            var chave = UUID.randomUUID();
            comprar(chave, pista.getId(), 2);

            //Act & Assert
            comprar(chave, pista.getId(), 3)
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.title").value("Chave de idempotência reutilizada"));

            assertEquals(ESTOQUE - 2, estoqueAtual());
        }

        @Test
        @DisplayName("Deve retornar 400 quando o header Idempotency-Key não for enviado")
        void deveRetornar400QuandoHeaderAusente() throws Exception {

            //Act & Assert
            mockMvc.perform(post("/api/pedidos")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"loteId": "%s", "quantidade": 1}
                                    """.formatted(pista.getId())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Header obrigatório ausente: Idempotency-Key"));

            assertEquals(ESTOQUE, estoqueAtual());
        }

        @Test
        @DisplayName("Deve retornar 400 quando a Idempotency-Key não for um UUID")
        void deveRetornar400QuandoChaveNaoForUuid() throws Exception {

            //Act & Assert
            comprar("abc", pista.getId(), 1)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Valor inválido para o parâmetro 'Idempotency-Key'"));
        }
    }

    @Nested
    class buscar {

        @Test
        @DisplayName("Deve retornar o pedido criado")
        void deveRetornarPedidoCriado() throws Exception {

            //Arrange
            var resposta = comprar(pista.getId(), 1).andReturn().getResponse().getContentAsString();
            String id = JsonPath.read(resposta, "$.id");

            //Act & Assert
            mockMvc.perform(get("/api/pedidos/{id}", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id))
                    .andExpect(jsonPath("$.quantidade").value(1));
        }

        @Test
        @DisplayName("Deve retornar 404 quando o pedido não existir")
        void deveRetornar404QuandoPedidoNaoExistir() throws Exception {

            //Act & Assert
            mockMvc.perform(get("/api/pedidos/{id}", UUID.randomUUID()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Pedido não encontrado"));
        }

        @Test
        @DisplayName("Deve retornar 400 quando o id não for um UUID")
        void deveRetornar400QuandoIdInvalido() throws Exception {

            //Act & Assert
            mockMvc.perform(get("/api/pedidos/{id}", "abc"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Valor inválido para o parâmetro 'id'"));
        }
    }
}
