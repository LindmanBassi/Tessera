package br.com.bassi.tessera.ticket.domain;

import br.com.bassi.tessera.ticket.domain.enums.StatusPedido;
import br.com.bassi.tessera.ticket.exception.RegraNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class PedidoTest {

    private final Evento show = new Evento("Show", "Arena", Instant.parse("2027-03-20T23:00:00Z"), Instant.parse("2026-12-01T00:00:00Z"));

    private final Pedido pedido = new Pedido(new Lote(show, "Pista", new BigDecimal("150.00"), 10), 2);

    @Nested
    class criar {

        @Test
        @DisplayName("Deve começar aguardando pagamento")
        void deveComecarAguardandoPagamento() {

            //Act & Assert
            assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, pedido.getStatus());
        }
    }

    @Nested
    class confirmar {

        @Test
        @DisplayName("Deve confirmar o pedido aguardando pagamento")
        void deveConfirmarPedidoAguardandoPagamento() {

            //Act
            pedido.confirmar();

            //Assert
            assertEquals(StatusPedido.CONFIRMADO, pedido.getStatus());
        }

        @Test
        @DisplayName("Não deve confirmar um pedido cancelado")
        void naoDeveConfirmarPedidoCancelado() {

            //Arrange
            pedido.cancelar();

            //Act & Assert
            assertThrows(RegraNegocioException.class, pedido::confirmar);
            assertEquals(StatusPedido.CANCELADO, pedido.getStatus());
        }
    }

    @Nested
    class cancelar {

        @Test
        @DisplayName("Deve cancelar o pedido aguardando pagamento")
        void deveCancelarPedidoAguardandoPagamento() {

            //Act
            pedido.cancelar();

            //Assert
            assertEquals(StatusPedido.CANCELADO, pedido.getStatus());
        }

        @Test
        @DisplayName("Não deve cancelar um pedido confirmado")
        void naoDeveCancelarPedidoConfirmado() {

            //Arrange
            pedido.confirmar();

            //Act & Assert
            assertThrows(RegraNegocioException.class, pedido::cancelar);
            assertEquals(StatusPedido.CONFIRMADO, pedido.getStatus());
        }
    }
}
