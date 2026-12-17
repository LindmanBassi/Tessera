package br.com.bassi.tessera.ticket.domain;

import br.com.bassi.tessera.ticket.exception.EstoqueInsuficienteException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class LoteTest {

    private final Evento show = new Evento("Show", "Arena", Instant.parse("2027-03-20T23:00:00Z"), Instant.parse("2026-12-01T00:00:00Z"));

    private final Lote pista = new Lote(show, "Pista", new BigDecimal("150.00"), 10);

    @Nested
    class criar {

        @Test
        @DisplayName("Deve começar com todo o estoque disponível")
        void deveComecarComTodoEstoqueDisponivel() {

            //Act & Assert
            assertEquals(10, pista.getQuantidadeTotal());
            assertEquals(10, pista.getQuantidadeDisponivel());
        }
    }

    @Nested
    class baixarEstoque {

        @Test
        @DisplayName("Deve diminuir a quantidade disponível")
        void deveDiminuirQuantidadeDisponivel() {

            //Act
            pista.baixarEstoque(3);

            //Assert
            assertEquals(7, pista.getQuantidadeDisponivel());
            assertEquals(10, pista.getQuantidadeTotal());
        }

        @Test
        @DisplayName("Deve permitir vender até o último ingresso")
        void devePermitirVenderAteUltimoIngresso() {

            //Act
            pista.baixarEstoque(10);

            //Assert
            assertEquals(0, pista.getQuantidadeDisponivel());
        }

        @Test
        @DisplayName("Deve lançar exceção e manter o estoque quando a quantidade for maior que a disponível")
        void deveLancarExcecaoQuandoQuantidadeMaiorQueDisponivel() {

            //Act & Assert
            assertThrows(EstoqueInsuficienteException.class, () -> pista.baixarEstoque(11));
            assertEquals(10, pista.getQuantidadeDisponivel());
        }
    }
}
