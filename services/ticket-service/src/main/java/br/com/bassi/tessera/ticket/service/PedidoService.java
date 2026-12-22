package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.domain.ChaveIdempotencia;
import br.com.bassi.tessera.ticket.domain.Pedido;
import br.com.bassi.tessera.ticket.domain.enums.StatusPedido;
import br.com.bassi.tessera.ticket.dto.PedidoCriadoMensagem;
import br.com.bassi.tessera.ticket.dto.PedidoResponse;
import br.com.bassi.tessera.ticket.exception.ChaveIdempotenciaConcorrenteException;
import br.com.bassi.tessera.ticket.exception.ChaveIdempotenciaReutilizadaException;
import br.com.bassi.tessera.ticket.exception.RecursoNaoEncontradoException;
import br.com.bassi.tessera.ticket.repository.ChaveIdempotenciaRepository;
import br.com.bassi.tessera.ticket.repository.LoteRepository;
import br.com.bassi.tessera.ticket.repository.PedidoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PedidoService {

    private final EstrategiaEstoque estrategiaEstoque;
    private final LoteRepository loteRepository;
    private final PedidoRepository pedidoRepository;
    private final ChaveIdempotenciaRepository chaveIdempotenciaRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Retryable(includes = {OptimisticLockingFailureException.class, ChaveIdempotenciaConcorrenteException.class},
            maxRetries = 20, delay = 10, jitter = 5)
    @Transactional
    public PedidoResponse comprar(UUID chaveIdempotencia, UUID loteId, int quantidade) {

        var chaveExistente = chaveIdempotenciaRepository.findByChave(chaveIdempotencia);

        if (chaveExistente.isPresent()) {
            return repetirCompra(chaveExistente.get(), loteId, quantidade);
        }

        estrategiaEstoque.reservar(loteId, quantidade);

        var lote = loteRepository.getReferenceById(loteId);
        var pedido = pedidoRepository.saveAndFlush(new Pedido(lote, quantidade));

        registrarChave(chaveIdempotencia, pedido);
        eventPublisher.publishEvent(PedidoCriadoMensagem.from(pedido));

        return PedidoResponse.from(pedido);
    }

    @Transactional(readOnly = true)
    public PedidoResponse buscar(UUID id) {

        return pedidoRepository.findById(id)
                .map(PedidoResponse::from)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado"));
    }

    @Transactional
    public PedidoResponse confirmar(UUID id) {

        var pedido = buscarParaAtualizar(id);

        if (pedido.getStatus() != StatusPedido.CONFIRMADO) {
            pedido.confirmar();
        }

        return PedidoResponse.from(pedido);
    }

    @Transactional
    public PedidoResponse cancelar(UUID id) {

        var pedido = buscarParaAtualizar(id);

        if (pedido.getStatus() != StatusPedido.CANCELADO) {
            cancelarEDevolverEstoque(pedido);
        }

        return PedidoResponse.from(pedido);
    }

    @Transactional
    public void expirar(UUID id) {

        var pedido = buscarParaAtualizar(id);

        if (pedido.getStatus() == StatusPedido.AGUARDANDO_PAGAMENTO) {
            cancelarEDevolverEstoque(pedido);
        }
    }

    private void cancelarEDevolverEstoque(Pedido pedido) {

        pedido.cancelar();
        loteRepository.devolverEstoque(pedido.getLote().getId(), pedido.getQuantidade());
    }

    private Pedido buscarParaAtualizar(UUID id) {

        return pedidoRepository.buscarParaAtualizar(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pedido não encontrado"));
    }

    private PedidoResponse repetirCompra(ChaveIdempotencia chave, UUID loteId, int quantidade) {

        if (!chave.correspondeA(loteId, quantidade)) {
            throw new ChaveIdempotenciaReutilizadaException();
        }

        return PedidoResponse.from(chave.getPedido());
    }

    private void registrarChave(UUID chaveIdempotencia, Pedido pedido) {

        try {
            chaveIdempotenciaRepository.saveAndFlush(new ChaveIdempotencia(chaveIdempotencia, pedido));
        } catch (DataIntegrityViolationException e) {
            throw new ChaveIdempotenciaConcorrenteException(e);
        }
    }
}
