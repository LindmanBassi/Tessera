package br.com.bassi.tessera.pagamento.domain;

import br.com.bassi.tessera.pagamento.domain.enums.StatusPagamento;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PagamentoTest {

    private static final BigDecimal LIMITE = new BigDecimal("1000.00");

    @Nested
    class criar {

        @Test
        @DisplayName("Deve aprovar quando o valor estiver abaixo do limite")
        void deveAprovarQuandoValorAbaixoDoLimite() {

            //Act
            var pagamento = new Pagamento(UUID.randomUUID(), new BigDecimal("300.00"), LIMITE);

            //Assert
            assertEquals(StatusPagamento.APROVADO, pagamento.getStatus());
        }

        @Test
        @DisplayName("Deve aprovar quando o valor for igual ao limite")
        void deveAprovarQuandoValorIgualAoLimite() {

            //Act
            var pagamento = new Pagamento(UUID.randomUUID(), new BigDecimal("1000.00"), LIMITE);

            //Assert
            assertEquals(StatusPagamento.APROVADO, pagamento.getStatus());
        }

        @Test
        @DisplayName("Deve recusar quando o valor passar do limite")
        void deveRecusarQuandoValorPassarDoLimite() {

            //Act
            var pagamento = new Pagamento(UUID.randomUUID(), new BigDecimal("1000.01"), LIMITE);

            //Assert
            assertEquals(StatusPagamento.RECUSADO, pagamento.getStatus());
        }
    }
}
