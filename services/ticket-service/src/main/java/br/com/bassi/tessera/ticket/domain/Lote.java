package br.com.bassi.tessera.ticket.domain;

import br.com.bassi.tessera.ticket.exception.EstoqueInsuficienteException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "lotes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Lote extends EntidadeBase {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id", nullable = false, updatable = false)
    private Evento evento;

    @Column(name = "nome", nullable = false, length = 100)
    private String nome;

    @Column(name = "preco", nullable = false, precision = 19, scale = 2)
    private BigDecimal preco;

    @Column(name = "quantidade_total", nullable = false, updatable = false)
    private int quantidadeTotal;

    @Column(name = "quantidade_disponivel", nullable = false)
    private int quantidadeDisponivel;

    @Version
    @Column(name = "versao", nullable = false)
    private long versao;

    public Lote(Evento evento, String nome, BigDecimal preco, int quantidadeTotal) {
        this.evento = evento;
        this.nome = nome;
        this.preco = preco;
        this.quantidadeTotal = quantidadeTotal;
        this.quantidadeDisponivel = quantidadeTotal;
    }

    public void baixarEstoque(int quantidade) {

        if (quantidade > quantidadeDisponivel) {
            throw new EstoqueInsuficienteException();
        }

        quantidadeDisponivel -= quantidade;
    }
}
