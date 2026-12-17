package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.repository.ChaveIdempotenciaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class LimpezaChavesIdempotenciaTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-17T15:00:00Z"), ZoneOffset.UTC);

    @Mock
    private ChaveIdempotenciaRepository chaveIdempotenciaRepository;

    @Test
    @DisplayName("Deve apagar as chaves criadas antes de agora menos a validade")
    void deveApagarChavesMaisVelhasQueValidade() {

        //Arrange
        var limpeza = new LimpezaChavesIdempotencia(chaveIdempotenciaRepository, CLOCK, Duration.ofHours(24));

        //Act
        limpeza.apagarVencidas();

        //Assert
        verify(chaveIdempotenciaRepository).apagarCriadasAntesDe(Instant.parse("2026-12-16T15:00:00Z"));
    }
}
