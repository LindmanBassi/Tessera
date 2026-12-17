package br.com.bassi.tessera.ticket.repository;

import br.com.bassi.tessera.ticket.domain.Pedido;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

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
}
