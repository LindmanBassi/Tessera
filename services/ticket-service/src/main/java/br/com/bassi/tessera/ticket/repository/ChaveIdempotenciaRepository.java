package br.com.bassi.tessera.ticket.repository;

import br.com.bassi.tessera.ticket.domain.ChaveIdempotencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ChaveIdempotenciaRepository extends JpaRepository<ChaveIdempotencia, UUID> {

    Optional<ChaveIdempotencia> findByChave(UUID chave);

    @Modifying
    @Query("""
            delete from ChaveIdempotencia c
             where c.criadoEm < :limite
            """)
    int apagarCriadasAntesDe(Instant limite);
}
