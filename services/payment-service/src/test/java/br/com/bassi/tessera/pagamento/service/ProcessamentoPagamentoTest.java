package br.com.bassi.tessera.pagamento.service;

import br.com.bassi.tessera.pagamento.TestcontainersConfiguration;
import br.com.bassi.tessera.pagamento.config.RabbitConfig;
import br.com.bassi.tessera.pagamento.domain.enums.StatusPagamento;
import br.com.bassi.tessera.pagamento.dto.PagamentoProcessadoMensagem;
import br.com.bassi.tessera.pagamento.repository.PagamentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ProcessamentoPagamentoTest {

    private static final String FILA_RESULTADOS = "teste.pagamentos";

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private AmqpAdmin amqpAdmin;

    @Autowired
    private TopicExchange exchangePagamentos;

    @Autowired
    private PagamentoRepository pagamentoRepository;

    @BeforeEach
    void setUp() {
        var fila = new Queue(FILA_RESULTADOS);
        amqpAdmin.declareQueue(fila);
        amqpAdmin.declareBinding(BindingBuilder.bind(fila).to(exchangePagamentos).with("pagamento.*"));
        amqpAdmin.purgeQueue(FILA_RESULTADOS, false);
        amqpAdmin.purgeQueue(RabbitConfig.FILA_PEDIDO_CRIADO_DLQ, false);
    }

    private void publicarComoTicketService(String json) {
        var propriedades = new MessageProperties();
        propriedades.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        propriedades.setHeader("__TypeId__", "br.com.bassi.tessera.ticket.dto.PedidoCriadoMensagem");
        rabbitTemplate.send(RabbitConfig.EXCHANGE_PEDIDOS, RabbitConfig.ROTA_PEDIDO_CRIADO,
                new Message(json.getBytes(StandardCharsets.UTF_8), propriedades));
    }

    private void publicarPedidoCriado(UUID pedidoId, String valorTotal) {
        publicarComoTicketService("""
                {"pedidoId":"%s","loteId":"%s","quantidade":2,"valorTotal":%s,"criadoEm":"2026-12-01T00:00:00Z"}
                """.formatted(pedidoId, UUID.randomUUID(), valorTotal));
    }

    private PagamentoProcessadoMensagem receberResultado() {
        return rabbitTemplate.receiveAndConvert(FILA_RESULTADOS, 10000, new ParameterizedTypeReference<>() {
        });
    }

    @Test
    @DisplayName("Deve processar o pedido criado e publicar o pagamento aprovado")
    void deveProcessarPedidoEPublicarPagamentoAprovado() {

        //Arrange
        var pedidoId = UUID.randomUUID();

        //Act
        publicarPedidoCriado(pedidoId, "300.00");

        //Assert
        var resultado = receberResultado();
        assertNotNull(resultado);
        assertEquals(pedidoId, resultado.pedidoId());
        assertEquals(StatusPagamento.APROVADO, resultado.status());
        assertTrue(pagamentoRepository.findByPedidoId(pedidoId).isPresent());
    }

    @Test
    @DisplayName("Deve publicar o pagamento recusado quando o valor passar do limite")
    void devePublicarPagamentoRecusadoQuandoValorPassarDoLimite() {

        //Arrange
        var pedidoId = UUID.randomUUID();

        //Act
        publicarPedidoCriado(pedidoId, "1200.00");

        //Assert
        var resultado = receberResultado();
        assertNotNull(resultado);
        assertEquals(StatusPagamento.RECUSADO, resultado.status());
    }

    @Test
    @DisplayName("Deve cobrar uma vez só e repetir o resultado quando a mensagem chegar duplicada")
    void deveCobrarUmaVezQuandoMensagemDuplicada() {

        //Arrange
        var pedidoId = UUID.randomUUID();

        //Act
        publicarPedidoCriado(pedidoId, "300.00");
        publicarPedidoCriado(pedidoId, "300.00");

        //Assert
        var primeiro = receberResultado();
        var segundo = receberResultado();
        assertNotNull(primeiro);
        assertNotNull(segundo);
        assertEquals(primeiro.pagamentoId(), segundo.pagamentoId());
        assertEquals(1, pagamentoRepository.findAll().stream().filter(p -> p.getPedidoId().equals(pedidoId)).count());
    }

    @Test
    @DisplayName("Deve mandar para a DLQ a mensagem que não consegue ser lida")
    void deveMandarParaDlqMensagemInvalida() {

        //Act
        publicarComoTicketService("isso não é json");

        //Assert
        var mensagem = rabbitTemplate.receive(RabbitConfig.FILA_PEDIDO_CRIADO_DLQ, 10000);
        assertNotNull(mensagem);
        assertEquals("isso não é json", new String(mensagem.getBody(), StandardCharsets.UTF_8));
        assertNull(rabbitTemplate.receive(FILA_RESULTADOS, 1000));
    }
}
