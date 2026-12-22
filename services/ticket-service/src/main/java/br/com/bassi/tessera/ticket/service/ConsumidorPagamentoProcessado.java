package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.config.RabbitConfig;
import br.com.bassi.tessera.ticket.dto.PagamentoProcessadoMensagem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConsumidorPagamentoProcessado {

    private final PedidoService pedidoService;

    @RabbitListener(queues = RabbitConfig.FILA_PAGAMENTO_PROCESSADO)
    public void receber(PagamentoProcessadoMensagem pagamento) {

        var pedido = switch (pagamento.status()) {
            case APROVADO -> pedidoService.confirmar(pagamento.pedidoId());
            case RECUSADO -> pedidoService.cancelar(pagamento.pedidoId());
        };

        log.info("Pedido {} {}", pedido.id(), pedido.status());
    }
}
