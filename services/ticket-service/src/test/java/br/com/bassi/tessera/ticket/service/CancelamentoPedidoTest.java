package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.TestcontainersConfiguration;
import br.com.bassi.tessera.ticket.domain.Evento;
import br.com.bassi.tessera.ticket.domain.Lote;
import br.com.bassi.tessera.ticket.domain.enums.StatusPedido;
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

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CancelamentoPedidoTest {

    private static final int ESTOQUE = 10;
    private static final int TENTATIVAS = 10;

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

    private StatusPedido statusDo(UUID pedidoId) {
        return pedidoRepository.findById(pedidoId).orElseThrow().getStatus();
    }

    @Test
    @DisplayName("Deve cancelar o pedido e devolver o estoque")
    void deveCancelarPedidoEDevolverEstoque() {

        //Arrange
        var pedido = pedidoService.comprar(UUID.randomUUID(), pista.getId(), 2);

        //Act
        pedidoService.cancelar(pedido.id());

        //Assert
        assertEquals(StatusPedido.CANCELADO, statusDo(pedido.id()));
        assertEquals(ESTOQUE, estoqueAtual());
    }

    @Test
    @DisplayName("Deve devolver o estoque uma única vez quando o mesmo pedido for cancelado ao mesmo tempo")
    void deveDevolverEstoqueUmaVezQuandoCanceladoAoMesmoTempo() {

        //Arrange
        pedidoService.comprar(UUID.randomUUID(), pista.getId(), 6);
        var pedido = pedidoService.comprar(UUID.randomUUID(), pista.getId(), 2);

        //Act
        var resultado = ExecucaoConcorrente.executar(TENTATIVAS, () -> pedidoService.cancelar(pedido.id()));

        //Assert
        assertEquals(TENTATIVAS, resultado.sucessos());
        assertEquals(StatusPedido.CANCELADO, statusDo(pedido.id()));
        assertEquals(4, estoqueAtual());
    }
}
