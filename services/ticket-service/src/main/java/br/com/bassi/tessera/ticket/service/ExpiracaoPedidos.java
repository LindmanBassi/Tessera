package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.domain.enums.StatusPedido;
import br.com.bassi.tessera.ticket.repository.PedidoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Slf4j
@Component
public class ExpiracaoPedidos {

    private final PedidoRepository pedidoRepository;
    private final PedidoService pedidoService;
    private final Clock clock;
    private final Duration prazoPagamento;

    public ExpiracaoPedidos(PedidoRepository pedidoRepository, PedidoService pedidoService, Clock clock,
                            @Value("${tessera.pedido.prazo-pagamento}") Duration prazoPagamento) {
        this.pedidoRepository = pedidoRepository;
        this.pedidoService = pedidoService;
        this.clock = clock;
        this.prazoPagamento = prazoPagamento;
    }

    @Scheduled(fixedDelayString = "${tessera.pedido.intervalo-expiracao}")
    public void expirarAguardandoPagamento() {

        var limite = Instant.now(clock).minus(prazoPagamento);
        var ids = pedidoRepository.buscarIdsPorStatusCriadosAntesDe(StatusPedido.AGUARDANDO_PAGAMENTO, limite);

        ids.forEach(pedidoService::expirar);

        if (!ids.isEmpty()) {
            log.info("Pedidos expirados por falta de pagamento: {}", ids.size());
        }
    }
}
