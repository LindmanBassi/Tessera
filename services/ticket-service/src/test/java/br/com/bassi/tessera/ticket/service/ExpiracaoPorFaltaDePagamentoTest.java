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
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ExpiracaoPorFaltaDePagamentoTest {

    private static final int ESTOQUE = 20;

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private EventoRepository eventoRepository;

    @Autowired
    private LoteRepository loteRepository;

    private Lote pista;

    private ExpiracaoPedidos expiracao;

    @BeforeEach
    void setUp() {
        var daquiUmaHora = Clock.fixed(Instant.now().plus(Duration.ofHours(1)), ZoneOffset.UTC);
        expiracao = new ExpiracaoPedidos(pedidoRepository, pedidoService, daquiUmaHora, Duration.ofMinutes(15));

        var show = eventoRepository.save(new Evento("Show", "Arena", Instant.parse("2027-03-20T23:00:00Z"), Instant.parse("2026-12-01T00:00:00Z")));
        pista = loteRepository.save(new Lote(show, "Pista", new BigDecimal("150.00"), ESTOQUE));
    }

    private UUID comprar(int quantidade) {
        return pedidoService.comprar(UUID.randomUUID(), pista.getId(), quantidade).id();
    }

    private StatusPedido statusDo(UUID pedidoId) {
        return pedidoService.buscar(pedidoId).status();
    }

    private int estoqueAtual() {
        return loteRepository.findById(pista.getId()).orElseThrow().getQuantidadeDisponivel();
    }

    @Test
    @DisplayName("Deve cancelar só os pedidos que ainda aguardam pagamento e devolver o estoque deles")
    void deveCancelarSoPedidosAguardandoPagamento() {

        //Arrange
        var aguardando = comprar(2);
        var confirmado = comprar(3);
        var cancelado = comprar(1);
        pedidoService.confirmar(confirmado);
        pedidoService.cancelar(cancelado);

        //Act
        expiracao.expirarAguardandoPagamento();

        //Assert
        assertEquals(StatusPedido.CANCELADO, statusDo(aguardando));
        assertEquals(StatusPedido.CONFIRMADO, statusDo(confirmado));
        assertEquals(StatusPedido.CANCELADO, statusDo(cancelado));
        assertEquals(ESTOQUE - 3, estoqueAtual());
    }

    @Test
    @DisplayName("Deve manter o estoque correto quando a expiração e a confirmação do pagamento chegarem juntas")
    void deveManterEstoqueCorretoQuandoExpiracaoEConfirmacaoChegaremJuntas() {

        //Arrange
        var pedidos = new ArrayList<UUID>();
        for (int i = 0; i < ESTOQUE; i++) {
            pedidos.add(comprar(1));
        }

        //Act
        for (var pedidoId : pedidos) {
            var vez = new AtomicInteger();
            ExecucaoConcorrente.executar(2, () -> {
                if (vez.getAndIncrement() == 0) {
                    pedidoService.confirmar(pedidoId);
                } else {
                    pedidoService.expirar(pedidoId);
                }
            });
        }

        //Assert
        var confirmados = pedidos.stream().filter(id -> statusDo(id) == StatusPedido.CONFIRMADO).count();
        var cancelados = pedidos.stream().filter(id -> statusDo(id) == StatusPedido.CANCELADO).count();
        assertEquals(ESTOQUE, confirmados + cancelados);
        assertEquals(ESTOQUE - confirmados, estoqueAtual());
    }
}
