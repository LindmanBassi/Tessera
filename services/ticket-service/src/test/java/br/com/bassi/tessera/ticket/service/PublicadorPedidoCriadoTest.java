package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.config.RabbitConfig;
import br.com.bassi.tessera.ticket.dto.PedidoCriadoMensagem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.net.ConnectException;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PublicadorPedidoCriadoTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    private PublicadorPedidoCriado publicador;

    private final PedidoCriadoMensagem mensagem = new PedidoCriadoMensagem(UUID.randomUUID(), UUID.randomUUID(), 2,
            new BigDecimal("300.00"), Instant.parse("2026-12-01T00:00:00Z"));

    @BeforeEach
    void setUp() {
        publicador = new PublicadorPedidoCriado(rabbitTemplate);
    }

    @Nested
    class publicar {

        @Test
        @DisplayName("Deve enviar a mensagem para a exchange de pedidos com a rota de pedido criado")
        void deveEnviarMensagemParaExchangeDePedidos() {

            //Act
            publicador.publicar(mensagem);

            //Assert
            verify(rabbitTemplate).convertAndSend(RabbitConfig.EXCHANGE_PEDIDOS, RabbitConfig.ROTA_PEDIDO_CRIADO, mensagem);
        }

        @Test
        @DisplayName("Não deve lançar exceção quando o RabbitMQ estiver fora do ar")
        void naoDeveLancarExcecaoQuandoRabbitForaDoAr() {

            //Arrange
            doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                    .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));

            //Act & Assert
            assertDoesNotThrow(() -> publicador.publicar(mensagem));
        }
    }
}
