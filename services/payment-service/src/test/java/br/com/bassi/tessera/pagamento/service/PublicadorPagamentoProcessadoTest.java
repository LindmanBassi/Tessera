package br.com.bassi.tessera.pagamento.service;

import br.com.bassi.tessera.pagamento.config.RabbitConfig;
import br.com.bassi.tessera.pagamento.domain.enums.StatusPagamento;
import br.com.bassi.tessera.pagamento.dto.PagamentoProcessadoMensagem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PublicadorPagamentoProcessadoTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    private PublicadorPagamentoProcessado publicador;

    @BeforeEach
    void setUp() {
        publicador = new PublicadorPagamentoProcessado(rabbitTemplate);
    }

    @Nested
    class publicar {

        @Test
        @DisplayName("Deve usar a rota de pagamento aprovado quando o pagamento for aprovado")
        void deveUsarRotaAprovadoQuandoAprovado() {

            //Arrange
            var mensagem = new PagamentoProcessadoMensagem(UUID.randomUUID(), UUID.randomUUID(), StatusPagamento.APROVADO);

            //Act
            publicador.publicar(mensagem);

            //Assert
            verify(rabbitTemplate).convertAndSend(RabbitConfig.EXCHANGE_PAGAMENTOS, RabbitConfig.ROTA_PAGAMENTO_APROVADO, mensagem);
        }

        @Test
        @DisplayName("Deve usar a rota de pagamento recusado quando o pagamento for recusado")
        void deveUsarRotaRecusadoQuandoRecusado() {

            //Arrange
            var mensagem = new PagamentoProcessadoMensagem(UUID.randomUUID(), UUID.randomUUID(), StatusPagamento.RECUSADO);

            //Act
            publicador.publicar(mensagem);

            //Assert
            verify(rabbitTemplate).convertAndSend(RabbitConfig.EXCHANGE_PAGAMENTOS, RabbitConfig.ROTA_PAGAMENTO_RECUSADO, mensagem);
        }
    }
}
