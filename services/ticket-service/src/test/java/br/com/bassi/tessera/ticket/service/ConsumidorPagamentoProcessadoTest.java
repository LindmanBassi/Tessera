package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.domain.enums.StatusPagamento;
import br.com.bassi.tessera.ticket.domain.enums.StatusPedido;
import br.com.bassi.tessera.ticket.dto.PagamentoProcessadoMensagem;
import br.com.bassi.tessera.ticket.dto.PedidoResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConsumidorPagamentoProcessadoTest {

    private static final UUID PEDIDO_ID = UUID.randomUUID();

    @Mock
    private PedidoService pedidoService;

    @InjectMocks
    private ConsumidorPagamentoProcessado consumidor;

    private PedidoResponse pedidoCom(StatusPedido status) {
        return new PedidoResponse(PEDIDO_ID, UUID.randomUUID(), 2, status, Instant.parse("2026-12-01T00:00:00Z"));
    }

    @Nested
    class receber {

        @Test
        @DisplayName("Deve confirmar o pedido quando o pagamento for aprovado")
        void deveConfirmarPedidoQuandoPagamentoAprovado() {

            //Arrange
            when(pedidoService.confirmar(PEDIDO_ID)).thenReturn(pedidoCom(StatusPedido.CONFIRMADO));

            //Act
            consumidor.receber(new PagamentoProcessadoMensagem(UUID.randomUUID(), PEDIDO_ID, StatusPagamento.APROVADO));

            //Assert
            verify(pedidoService).confirmar(PEDIDO_ID);
            verifyNoMoreInteractions(pedidoService);
        }

        @Test
        @DisplayName("Deve cancelar o pedido quando o pagamento for recusado")
        void deveCancelarPedidoQuandoPagamentoRecusado() {

            //Arrange
            when(pedidoService.cancelar(PEDIDO_ID)).thenReturn(pedidoCom(StatusPedido.CANCELADO));

            //Act
            consumidor.receber(new PagamentoProcessadoMensagem(UUID.randomUUID(), PEDIDO_ID, StatusPagamento.RECUSADO));

            //Assert
            verify(pedidoService).cancelar(PEDIDO_ID);
            verifyNoMoreInteractions(pedidoService);
        }
    }
}
