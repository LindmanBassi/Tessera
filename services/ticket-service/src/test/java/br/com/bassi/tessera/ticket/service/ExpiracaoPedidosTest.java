package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.domain.enums.StatusPedido;
import br.com.bassi.tessera.ticket.repository.PedidoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpiracaoPedidosTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"), ZoneOffset.UTC);
    private static final Instant LIMITE = Instant.parse("2026-12-22T14:45:00Z");

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private PedidoService pedidoService;

    private ExpiracaoPedidos expiracao;

    @BeforeEach
    void setUp() {
        expiracao = new ExpiracaoPedidos(pedidoRepository, pedidoService, CLOCK, Duration.ofMinutes(15));
    }

    @Nested
    class expirarAguardandoPagamento {

        @Test
        @DisplayName("Deve expirar cada pedido aguardando pagamento há mais tempo que o prazo")
        void deveExpirarPedidosForaDoPrazo() {

            //Arrange
            var primeiro = UUID.randomUUID();
            var segundo = UUID.randomUUID();
            when(pedidoRepository.buscarIdsPorStatusCriadosAntesDe(StatusPedido.AGUARDANDO_PAGAMENTO, LIMITE))
                    .thenReturn(List.of(primeiro, segundo));

            //Act
            expiracao.expirarAguardandoPagamento();

            //Assert
            verify(pedidoService).expirar(primeiro);
            verify(pedidoService).expirar(segundo);
        }

        @Test
        @DisplayName("Não deve expirar nada quando nenhum pedido passou do prazo")
        void naoDeveExpirarQuandoNenhumPedidoForaDoPrazo() {

            //Arrange
            when(pedidoRepository.buscarIdsPorStatusCriadosAntesDe(StatusPedido.AGUARDANDO_PAGAMENTO, LIMITE))
                    .thenReturn(List.of());

            //Act
            expiracao.expirarAguardandoPagamento();

            //Assert
            verifyNoInteractions(pedidoService);
        }
    }
}
