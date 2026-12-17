package br.com.bassi.tessera.ticket.dto;

import br.com.bassi.tessera.ticket.domain.Evento;
import br.com.bassi.tessera.ticket.domain.Lote;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record EventoResponse(UUID id, String nome, String local, Instant iniciaEm, List<LoteResponse> lotes) {

    public static EventoResponse from(Evento evento, List<Lote> lotes) {
        return new EventoResponse(evento.getId(), evento.getNome(), evento.getLocal(), evento.getIniciaEm(),
                lotes.stream().map(LoteResponse::from).toList());
    }
}
