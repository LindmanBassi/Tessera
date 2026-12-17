package br.com.bassi.tessera.ticket.domain;

import br.com.bassi.tessera.ticket.exception.RegraNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class EventoTest {

    private static final Instant AGORA = Instant.parse("2026-12-17T15:00:00Z");
    private static final Instant INICIO = Instant.parse("2027-03-20T23:00:00Z");

    private final Evento show = new Evento(" Show ", " Arena ", INICIO, AGORA);

    @Nested
    class criar {

        @Test
        @DisplayName("Deve criar o evento removendo espaços do nome e do local")
        void deveCriarEvento() {

            //Act & Assert
            assertEquals("Show", show.getNome());
            assertEquals("Arena", show.getLocal());
            assertEquals(INICIO, show.getIniciaEm());
        }

        @Test
        @DisplayName("Deve lançar exceção quando o evento começar no passado ou agora")
        void deveLancarExcecaoQuandoEventoNoPassado() {

            //Act & Assert
            var excecao = assertThrows(RegraNegocioException.class,
                    () -> new Evento("Show", "Arena", AGORA.minusSeconds(1), AGORA));
            assertEquals("Evento não pode começar no passado", excecao.getMessage());
            assertThrows(RegraNegocioException.class, () -> new Evento("Show", "Arena", AGORA, AGORA));
        }
    }

    @Nested
    class criarLote {

        @Test
        @DisplayName("Deve criar o lote ligado ao evento com todo o estoque disponível")
        void deveCriarLote() {

            //Act
            var lote = show.criarLote(" Pista ", new BigDecimal("150.00"), 100, AGORA);

            //Assert
            assertSame(show, lote.getEvento());
            assertEquals("Pista", lote.getNome());
            assertEquals(100, lote.getQuantidadeTotal());
            assertEquals(100, lote.getQuantidadeDisponivel());
        }

        @Test
        @DisplayName("Deve lançar exceção quando o evento já tiver começado")
        void deveLancarExcecaoQuandoEventoJaComecou() {

            //Act & Assert
            var excecao = assertThrows(RegraNegocioException.class,
                    () -> show.criarLote("Pista", new BigDecimal("150.00"), 100, INICIO.plusSeconds(1)));
            assertEquals("Não é possível criar lotes para um evento que já começou", excecao.getMessage());
        }
    }
}
