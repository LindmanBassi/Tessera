package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.repository.ChaveIdempotenciaRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Slf4j
@Component
public class LimpezaChavesIdempotencia {

    private final ChaveIdempotenciaRepository chaveIdempotenciaRepository;
    private final Clock clock;
    private final Duration validade;

    public LimpezaChavesIdempotencia(ChaveIdempotenciaRepository chaveIdempotenciaRepository, Clock clock,
                                     @Value("${tessera.idempotencia.validade}") Duration validade) {
        this.chaveIdempotenciaRepository = chaveIdempotenciaRepository;
        this.clock = clock;
        this.validade = validade;
    }

    @Scheduled(fixedDelayString = "${tessera.idempotencia.intervalo-limpeza}")
    @Transactional
    public void apagarVencidas() {

        var limite = Instant.now(clock).minus(validade);
        var apagadas = chaveIdempotenciaRepository.apagarCriadasAntesDe(limite);

        log.info("Chaves de idempotência vencidas apagadas: {}", apagadas);
    }
}
