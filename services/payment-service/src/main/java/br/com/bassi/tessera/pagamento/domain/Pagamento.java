package br.com.bassi.tessera.pagamento.domain;

import br.com.bassi.tessera.pagamento.domain.enums.StatusPagamento;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "pagamentos")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Pagamento extends EntidadeBase {

    @Column(name = "pedido_id", nullable = false, updatable = false)
    private UUID pedidoId;

    @Column(name = "valor", nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, updatable = false, length = 10)
    private StatusPagamento status;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    public Pagamento(UUID pedidoId, BigDecimal valor, BigDecimal limiteAprovacao) {
        this.pedidoId = pedidoId;
        this.valor = valor;
        this.status = valor.compareTo(limiteAprovacao) <= 0 ? StatusPagamento.APROVADO : StatusPagamento.RECUSADO;
    }
}
