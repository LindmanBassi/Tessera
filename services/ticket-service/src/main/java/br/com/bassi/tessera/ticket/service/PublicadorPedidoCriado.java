package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.config.RabbitConfig;
import br.com.bassi.tessera.ticket.dto.PedidoCriadoMensagem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class PublicadorPedidoCriado {

    private final RabbitTemplate rabbitTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publicar(PedidoCriadoMensagem mensagem) {

        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE_PEDIDOS, RabbitConfig.ROTA_PEDIDO_CRIADO, mensagem);
        } catch (AmqpException e) {
            log.error("Falha ao publicar o pedido criado {}", mensagem.pedidoId(), e);
        }
    }
}
