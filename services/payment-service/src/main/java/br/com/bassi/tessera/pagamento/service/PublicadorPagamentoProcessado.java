package br.com.bassi.tessera.pagamento.service;

import br.com.bassi.tessera.pagamento.config.RabbitConfig;
import br.com.bassi.tessera.pagamento.domain.enums.StatusPagamento;
import br.com.bassi.tessera.pagamento.dto.PagamentoProcessadoMensagem;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PublicadorPagamentoProcessado {

    private final RabbitTemplate rabbitTemplate;

    public void publicar(PagamentoProcessadoMensagem mensagem) {

        var rota = mensagem.status() == StatusPagamento.APROVADO
                ? RabbitConfig.ROTA_PAGAMENTO_APROVADO
                : RabbitConfig.ROTA_PAGAMENTO_RECUSADO;

        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE_PAGAMENTOS, rota, mensagem);
    }
}
