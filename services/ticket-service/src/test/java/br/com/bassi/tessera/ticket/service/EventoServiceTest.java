package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.domain.Evento;
import br.com.bassi.tessera.ticket.domain.Lote;
import br.com.bassi.tessera.ticket.dto.CriarEventoRequest;
import br.com.bassi.tessera.ticket.dto.CriarLoteRequest;
import br.com.bassi.tessera.ticket.exception.RecursoNaoEncontradoException;
import br.com.bassi.tessera.ticket.repository.EventoRepository;
import br.com.bassi.tessera.ticket.repository.LoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventoServiceTest {

    private static final UUID EVENTO_ID = UUID.randomUUID();
    private static final Instant AGORA = Instant.parse("2026-12-17T15:00:00Z");
    private static final Clock CLOCK = Clock.fixed(AGORA, ZoneOffset.UTC);
    private static final Instant INICIO = Instant.parse("2027-03-20T23:00:00Z");

    @Mock
    private EventoRepository eventoRepository;

    @Mock
    private LoteRepository loteRepository;

    private EventoService eventoService;

    @BeforeEach
    void setUp() {
        eventoService = new EventoService(eventoRepository, loteRepository, CLOCK);
    }

    private Evento showComId() {
        var evento = new Evento("Show", "Arena", INICIO, AGORA);
        ReflectionTestUtils.setField(evento, "id", EVENTO_ID);
        return evento;
    }

    @Nested
    class criar {

        @Test
        @DisplayName("Deve salvar o evento e devolvê-lo sem lotes")
        void deveSalvarEvento() {

            //Arrange
            when(eventoRepository.save(any(Evento.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

            //Act
            var response = eventoService.criar(new CriarEventoRequest("Show", "Arena", INICIO));

            //Assert
            assertEquals("Show", response.nome());
            assertEquals(INICIO, response.iniciaEm());
            assertTrue(response.lotes().isEmpty());
        }
    }

    @Nested
    class buscar {

        @Test
        @DisplayName("Deve devolver o evento com os lotes")
        void deveDevolverEventoComLotes() {

            //Arrange
            var show = showComId();
            var pista = new Lote(show, "Pista", new BigDecimal("150.00"), 100);
            when(eventoRepository.findById(EVENTO_ID)).thenReturn(Optional.of(show));
            when(loteRepository.findByEventoIdOrderByPrecoAsc(EVENTO_ID)).thenReturn(List.of(pista));

            //Act
            var response = eventoService.buscar(EVENTO_ID);

            //Assert
            assertEquals(EVENTO_ID, response.id());
            assertEquals(1, response.lotes().size());
            assertEquals("Pista", response.lotes().getFirst().nome());
        }

        @Test
        @DisplayName("Deve lançar exceção quando o evento não existir")
        void deveLancarExcecaoQuandoEventoNaoExistir() {

            //Arrange
            when(eventoRepository.findById(EVENTO_ID)).thenReturn(Optional.empty());

            //Act & Assert
            var excecao = assertThrows(RecursoNaoEncontradoException.class, () -> eventoService.buscar(EVENTO_ID));
            assertEquals("Evento não encontrado", excecao.getMessage());
        }
    }

    @Nested
    class criarLote {

        @Test
        @DisplayName("Deve salvar o lote no evento")
        void deveSalvarLote() {

            //Arrange
            when(eventoRepository.findById(EVENTO_ID)).thenReturn(Optional.of(showComId()));
            when(loteRepository.save(any(Lote.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

            //Act
            var response = eventoService.criarLote(EVENTO_ID, new CriarLoteRequest("Pista", new BigDecimal("150.00"), 100));

            //Assert
            assertEquals("Pista", response.nome());
            assertEquals(100, response.quantidadeDisponivel());
            verify(loteRepository).save(any(Lote.class));
        }

        @Test
        @DisplayName("Não deve salvar o lote quando o evento não existir")
        void naoDeveSalvarLoteQuandoEventoNaoExistir() {

            //Arrange
            when(eventoRepository.findById(EVENTO_ID)).thenReturn(Optional.empty());

            //Act & Assert
            assertThrows(RecursoNaoEncontradoException.class,
                    () -> eventoService.criarLote(EVENTO_ID, new CriarLoteRequest("Pista", new BigDecimal("150.00"), 100)));
            verifyNoInteractions(loteRepository);
        }
    }
}
