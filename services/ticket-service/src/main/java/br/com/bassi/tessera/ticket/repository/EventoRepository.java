package br.com.bassi.tessera.ticket.repository;

import br.com.bassi.tessera.ticket.domain.Evento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EventoRepository extends JpaRepository<Evento, UUID> {
}
