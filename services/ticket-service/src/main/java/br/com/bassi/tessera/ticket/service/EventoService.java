package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.domain.Evento;
import br.com.bassi.tessera.ticket.dto.CriarEventoRequest;
import br.com.bassi.tessera.ticket.dto.CriarLoteRequest;
import br.com.bassi.tessera.ticket.dto.EventoResponse;
import br.com.bassi.tessera.ticket.dto.LoteResponse;
import br.com.bassi.tessera.ticket.exception.RecursoNaoEncontradoException;
import br.com.bassi.tessera.ticket.repository.EventoRepository;
import br.com.bassi.tessera.ticket.repository.LoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventoService {

    private final EventoRepository eventoRepository;
    private final LoteRepository loteRepository;
    private final Clock clock;

    @Transactional
    public EventoResponse criar(CriarEventoRequest request) {

        var evento = eventoRepository.save(new Evento(request.nome(), request.local(), request.iniciaEm(), agora()));
        return EventoResponse.from(evento, List.of());
    }

    @Transactional(readOnly = true)
    public EventoResponse buscar(UUID id) {

        var evento = buscarEvento(id);
        return EventoResponse.from(evento, loteRepository.findByEventoIdOrderByPrecoAsc(id));
    }

    @Transactional
    public LoteResponse criarLote(UUID eventoId, CriarLoteRequest request) {

        var evento = buscarEvento(eventoId);
        var lote = evento.criarLote(request.nome(), request.preco(), request.quantidade(), agora());

        return LoteResponse.from(loteRepository.save(lote));
    }

    private Evento buscarEvento(UUID id) {
        return eventoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado"));
    }

    private Instant agora() {
        return Instant.now(clock);
    }
}
