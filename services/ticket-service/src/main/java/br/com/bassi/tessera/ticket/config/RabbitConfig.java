package br.com.bassi.tessera.ticket.config;

import br.com.bassi.tessera.ticket.exception.TesseraException;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.rabbitmq.autoconfigure.RabbitListenerRetrySettingsCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE_PEDIDOS = "tessera.pedidos";
    public static final String ROTA_PEDIDO_CRIADO = "pedido.criado";

    public static final String EXCHANGE_PAGAMENTOS = "tessera.pagamentos";
    public static final String ROTA_PAGAMENTOS = "pagamento.*";
    public static final String FILA_PAGAMENTO_PROCESSADO = "ticket-service.pagamento-processado";
    public static final String FILA_PAGAMENTO_PROCESSADO_DLQ = "ticket-service.pagamento-processado.dlq";

    @Bean
    TopicExchange exchangePedidos() {
        return new TopicExchange(EXCHANGE_PEDIDOS);
    }

    @Bean
    TopicExchange exchangePagamentos() {
        return new TopicExchange(EXCHANGE_PAGAMENTOS);
    }

    @Bean
    Queue filaPagamentoProcessado() {
        return QueueBuilder.durable(FILA_PAGAMENTO_PROCESSADO)
                .deadLetterExchange("")
                .deadLetterRoutingKey(FILA_PAGAMENTO_PROCESSADO_DLQ)
                .build();
    }

    @Bean
    Queue filaPagamentoProcessadoDlq() {
        return QueueBuilder.durable(FILA_PAGAMENTO_PROCESSADO_DLQ).build();
    }

    @Bean
    Binding bindingPagamentoProcessado() {
        return BindingBuilder.bind(filaPagamentoProcessado()).to(exchangePagamentos()).with(ROTA_PAGAMENTOS);
    }

    @Bean
    MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    RabbitListenerRetrySettingsCustomizer naoRepetirErroPermanente() {
        return settings -> settings.setExceptionExcludes(List.of(MessageConversionException.class, TesseraException.class));
    }
}
