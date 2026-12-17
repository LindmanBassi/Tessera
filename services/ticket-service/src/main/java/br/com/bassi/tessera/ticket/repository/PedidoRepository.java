package br.com.bassi.tessera.ticket.repository;

import br.com.bassi.tessera.ticket.domain.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface PedidoRepository extends JpaRepository<Pedido, UUID> {

    @Query("""
            select coalesce(sum(p.quantidade), 0) from Pedido p
             where p.lote.id = :loteId
            """)
    long somarQuantidadeDoLote(UUID loteId);
}
