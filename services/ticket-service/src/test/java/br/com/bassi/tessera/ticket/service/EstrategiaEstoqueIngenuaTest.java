package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.TestcontainersConfiguration;
import br.com.bassi.tessera.ticket.domain.Evento;
import br.com.bassi.tessera.ticket.domain.Lote;
import br.com.bassi.tessera.ticket.repository.EventoRepository;
import br.com.bassi.tessera.ticket.repository.LoteRepository;
import br.com.bassi.tessera.ticket.repository.PedidoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "tessera.estoque.estrategia=ingenua")
@Import(TestcontainersConfiguration.class)
class EstrategiaEstoqueIngenuaTest {

    private static final int ESTOQUE = 10;
    private static final int COMPRADORES = 50;

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private EventoRepository eventoRepository;

    @Autowired
    private LoteRepository loteRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    private Lote pista;

    @BeforeEach
    void setUp() {
        var show = eventoRepository.save(new Evento("Show", "Arena", Instant.parse("2027-03-20T23:00:00Z"), Instant.parse("2026-12-01T00:00:00Z")));
        pista = loteRepository.save(new Lote(show, "Pista", new BigDecimal("150.00"), ESTOQUE));
    }

    private int estoqueAtual() {
        return loteRepository.findById(pista.getId()).orElseThrow().getQuantidadeDisponivel();
    }

    @Test
    @DisplayName("Deve devolver o pedido gravado com id e data de criação")
    void deveDevolverPedidoGravado() {

        //Act
        var pedido = pedidoService.comprar(UUID.randomUUID(), pista.getId(), 2);

        //Assert
        assertNotNull(pedido.id());
        assertNotNull(pedido.criadoEm());
        assertEquals(pista.getId(), pedido.loteId());
        assertEquals(ESTOQUE - 2, estoqueAtual());
    }

    @Test
    @DisplayName("Deve baixar o estoque corretamente quando as compras forem uma de cada vez")
    void deveBaixarEstoqueQuandoComprasSequenciais() {

        //Act
        for (int i = 0; i < COMPRADORES; i++) {
            try {
                pedidoService.comprar(UUID.randomUUID(), pista.getId(), 1);
            } catch (Exception ignorada) {
            }
        }

        //Assert
        assertEquals(ESTOQUE, pedidoRepository.somarQuantidadeDoLote(pista.getId()));
        assertEquals(0, estoqueAtual());
    }

    @Test
    @DisplayName("Deve vender mais ingressos do que o estoque quando as compras forem simultâneas")
    void deveVenderMaisQueEstoqueQuandoComprasSimultaneas() {

        //Act
        var resultado = ExecucaoConcorrente.executar(COMPRADORES, () -> pedidoService.comprar(UUID.randomUUID(), pista.getId(), 1));

        //Assert
        assertTrue(resultado.sucessos() > ESTOQUE);
        assertTrue(pedidoRepository.somarQuantidadeDoLote(pista.getId()) > ESTOQUE);
    }
}
