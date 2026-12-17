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
@ConditionalOnProperty(name = "tessera.estoque.estrategia", havingValue = "atomico", matchIfMissing = true)
@RequiredArgsConstructor
public class EstrategiaEstoqueUpdateAtomico implements EstrategiaEstoque {

    private final LoteRepository loteRepository;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void reservar(UUID loteId, int quantidade) {

        var linhasAtualizadas = loteRepository.baixarEstoqueSeDisponivel(loteId, quantidade);

        if (linhasAtualizadas == 1) {
            return;
        }

        if (!loteRepository.existsById(loteId)) {
            throw new RecursoNaoEncontradoException("Lote não encontrado");
        }

        throw new EstoqueInsuficienteException();
    }
}
