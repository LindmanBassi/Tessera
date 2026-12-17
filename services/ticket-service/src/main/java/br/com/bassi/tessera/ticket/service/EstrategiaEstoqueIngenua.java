package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.exception.EstoqueInsuficienteException;
import br.com.bassi.tessera.ticket.exception.RecursoNaoEncontradoException;
import br.com.bassi.tessera.ticket.repository.LoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@ConditionalOnProperty(name = "tessera.estoque.estrategia", havingValue = "ingenua")
@RequiredArgsConstructor
public class EstrategiaEstoqueIngenua implements EstrategiaEstoque {

    private final LoteRepository loteRepository;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void reservar(UUID loteId, int quantidade) {

        var lote = loteRepository.findById(loteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Lote não encontrado"));

        var disponivel = lote.getQuantidadeDisponivel();

        if (quantidade > disponivel) {
            throw new EstoqueInsuficienteException();
        }

        loteRepository.gravarQuantidadeDisponivel(loteId, disponivel - quantidade);
    }
}
