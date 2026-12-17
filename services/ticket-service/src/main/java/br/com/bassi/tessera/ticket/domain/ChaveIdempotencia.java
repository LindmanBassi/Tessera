package br.com.bassi.tessera.ticket.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "chaves_idempotencia")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChaveIdempotencia extends EntidadeBase {

    @Column(name = "chave", nullable = false, updatable = false)
    private UUID chave;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", nullable = false, updatable = false)
    private Pedido pedido;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    public ChaveIdempotencia(UUID chave, Pedido pedido) {
        this.chave = chave;
        this.pedido = pedido;
    }

    public boolean correspondeA(UUID loteId, int quantidade) {
        return pedido.getLote().getId().equals(loteId) && pedido.getQuantidade() == quantidade;
    }
}
