package br.com.bassi.tessera.ticket.domain;

import br.com.bassi.tessera.ticket.domain.enums.StatusPedido;
import br.com.bassi.tessera.ticket.exception.RegraNegocioException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "pedidos")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pedido extends EntidadeBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lote_id", nullable = false, updatable = false)
    private Lote lote;

    @Column(name = "quantidade", nullable = false, updatable = false)
    private int quantidade;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusPedido status;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    public Pedido(Lote lote, int quantidade) {
        this.lote = lote;
        this.quantidade = quantidade;
        this.status = StatusPedido.AGUARDANDO_PAGAMENTO;
    }

    public void confirmar() {

        if (status != StatusPedido.AGUARDANDO_PAGAMENTO) {
            throw new RegraNegocioException("Só é possível confirmar um pedido aguardando pagamento");
        }

        status = StatusPedido.CONFIRMADO;
    }

    public void cancelar() {

        if (status != StatusPedido.AGUARDANDO_PAGAMENTO) {
            throw new RegraNegocioException("Só é possível cancelar um pedido aguardando pagamento");
        }

        status = StatusPedido.CANCELADO;
    }
}
