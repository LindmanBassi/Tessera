package br.com.bassi.tessera.ticket.repository;

import br.com.bassi.tessera.ticket.domain.Pedido;
import br.com.bassi.tessera.ticket.domain.enums.StatusPedido;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PedidoRepository extends JpaRepository<Pedido, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.id = :id")
    Optional<Pedido> buscarParaAtualizar(UUID id);

    @Query("""
            select coalesce(sum(p.quantidade), 0) from Pedido p
             where p.lote.id = :loteId
            """)
    long somarQuantidadeDoLote(UUID loteId);

    @Query("""
            select p.id from Pedido p
             where p.status = :status
               and p.criadoEm < :limite
            """)
    List<UUID> buscarIdsPorStatusCriadosAntesDe(StatusPedido status, Instant limite);
}
