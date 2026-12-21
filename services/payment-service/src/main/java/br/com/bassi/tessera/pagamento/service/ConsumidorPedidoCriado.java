package br.com.bassi.tessera.pagamento.service;

import br.com.bassi.tessera.pagamento.config.RabbitConfig;
import br.com.bassi.tessera.pagamento.dto.PedidoCriadoMensagem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConsumidorPedidoCriado {

    private final PagamentoService pagamentoService;
    private final PublicadorPagamentoProcessado publicador;

    @RabbitListener(queues = RabbitConfig.FILA_PEDIDO_CRIADO)
    public void receber(PedidoCriadoMensagem pedido) {

        var resultado = pagamentoService.processar(pedido);
        publicador.publicar(resultado);

        log.info("Pagamento do pedido {} {}", pedido.pedidoId(), resultado.status());
    }
}
