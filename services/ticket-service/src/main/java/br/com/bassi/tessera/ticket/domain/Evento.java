package br.com.bassi.tessera.ticket.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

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

    public Evento(String nome, String local, Instant iniciaEm) {
        this.nome = nome;
        this.local = local;
        this.iniciaEm = iniciaEm;
    }
}
