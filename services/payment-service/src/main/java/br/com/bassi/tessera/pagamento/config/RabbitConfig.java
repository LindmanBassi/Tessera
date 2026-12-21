package br.com.bassi.tessera.pagamento.config;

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
    public static final String FILA_PEDIDO_CRIADO = "payment-service.pedido-criado";
    public static final String FILA_PEDIDO_CRIADO_DLQ = "payment-service.pedido-criado.dlq";

    public static final String EXCHANGE_PAGAMENTOS = "tessera.pagamentos";
    public static final String ROTA_PAGAMENTO_APROVADO = "pagamento.aprovado";
    public static final String ROTA_PAGAMENTO_RECUSADO = "pagamento.recusado";

    @Bean
    TopicExchange exchangePedidos() {
        return new TopicExchange(EXCHANGE_PEDIDOS);
    }

    @Bean
    Queue filaPedidoCriado() {
        return QueueBuilder.durable(FILA_PEDIDO_CRIADO)
                .deadLetterExchange("")
                .deadLetterRoutingKey(FILA_PEDIDO_CRIADO_DLQ)
                .build();
    }

    @Bean
    Queue filaPedidoCriadoDlq() {
        return QueueBuilder.durable(FILA_PEDIDO_CRIADO_DLQ).build();
    }

    @Bean
    Binding bindingPedidoCriado() {
        return BindingBuilder.bind(filaPedidoCriado()).to(exchangePedidos()).with(ROTA_PEDIDO_CRIADO);
    }

    @Bean
    TopicExchange exchangePagamentos() {
        return new TopicExchange(EXCHANGE_PAGAMENTOS);
    }

    @Bean
    MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    RabbitListenerRetrySettingsCustomizer naoRepetirMensagemInvalida() {
        return settings -> settings.setExceptionExcludes(List.of(MessageConversionException.class));
    }
}
