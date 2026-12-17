package br.com.bassi.tessera.ticket.domain;

import br.com.bassi.tessera.ticket.exception.RegraNegocioException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "eventos")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Evento extends EntidadeBase {

    @Column(name = "nome", nullable = false, length = 200)
    private String nome;

    @Column(name = "local", nullable = false, length = 200)
    private String local;

    @Column(name = "inicia_em", nullable = false)
    private Instant iniciaEm;

    public Evento(String nome, String local, Instant iniciaEm, Instant agora) {

        if (!iniciaEm.isAfter(agora)) {
            throw new RegraNegocioException("Evento não pode começar no passado");
        }

        this.nome = nome.trim();
        this.local = local.trim();
        this.iniciaEm = iniciaEm;
    }

    public Lote criarLote(String nome, BigDecimal preco, int quantidade, Instant agora) {

        if (jaComecou(agora)) {
            throw new RegraNegocioException("Não é possível criar lotes para um evento que já começou");
        }

        return new Lote(this, nome.trim(), preco, quantidade);
    }

    public boolean jaComecou(Instant agora) {
        return !iniciaEm.isAfter(agora);
    }
}
