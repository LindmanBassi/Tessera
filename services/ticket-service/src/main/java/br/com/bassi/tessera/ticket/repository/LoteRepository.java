package br.com.bassi.tessera.ticket.repository;

import br.com.bassi.tessera.ticket.domain.Lote;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoteRepository extends JpaRepository<Lote, UUID> {

    List<Lote> findByEventoIdOrderByPrecoAsc(UUID eventoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Lote l where l.id = :id")
    Optional<Lote> buscarParaAtualizar(UUID id);

    @Modifying
    @Query("update Lote l set l.quantidadeDisponivel = :quantidadeDisponivel where l.id = :id")
    void gravarQuantidadeDisponivel(UUID id, int quantidadeDisponivel);

    @Modifying
    @Query("""
            update Lote l
               set l.quantidadeDisponivel = l.quantidadeDisponivel - :quantidade,
                   l.versao = l.versao + 1
             where l.id = :id
               and l.quantidadeDisponivel >= :quantidade
            """)
    int baixarEstoqueSeDisponivel(UUID id, int quantidade);

    @Modifying
    @Query("""
            update Lote l
               set l.quantidadeDisponivel = l.quantidadeDisponivel + :quantidade,
                   l.versao = l.versao + 1
             where l.id = :id
            """)
    void devolverEstoque(UUID id, int quantidade);
}
