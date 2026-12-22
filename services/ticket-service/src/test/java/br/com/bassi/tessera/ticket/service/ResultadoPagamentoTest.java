package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.TestcontainersConfiguration;
import br.com.bassi.tessera.ticket.config.RabbitConfig;
import br.com.bassi.tessera.ticket.domain.Evento;
import br.com.bassi.tessera.ticket.domain.Lote;
import br.com.bassi.tessera.ticket.domain.enums.StatusPedido;
import br.com.bassi.tessera.ticket.repository.EventoRepository;
import br.com.bassi.tessera.ticket.repository.LoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ResultadoPagamentoTest {

    private static final int ESTOQUE = 10;

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private EventoRepository eventoRepository;

    @Autowired
    private LoteRepository loteRepository;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private AmqpAdmin amqpAdmin;

    private Lote pista;

    @BeforeEach
    void setUp() {
        amqpAdmin.purgeQueue(RabbitConfig.FILA_PAGAMENTO_PROCESSADO_DLQ, false);

        var show = eventoRepository.save(new Evento("Show", "Arena", Instant.parse("2027-03-20T23:00:00Z"), Instant.parse("2026-12-01T00:00:00Z")));
        pista = loteRepository.save(new Lote(show, "Pista", new BigDecimal("150.00"), ESTOQUE));
    }

    private UUID comprar(int quantidade) {
        return pedidoService.comprar(UUID.randomUUID(), pista.getId(), quantidade).id();
    }

    private int estoqueAtual() {
        return loteRepository.findById(pista.getId()).orElseThrow().getQuantidadeDisponivel();
    }

    private void publicarComoPaymentService(UUID pedidoId, String rota, String status) {
        var json = """
                {"pagamentoId":"%s","pedidoId":"%s","status":"%s"}
                """.formatted(UUID.randomUUID(), pedidoId, status);
        var propriedades = new MessageProperties();
        propriedades.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        propriedades.setHeader("__TypeId__", "br.com.bassi.tessera.pagamento.dto.PagamentoProcessadoMensagem");
        rabbitTemplate.send(RabbitConfig.EXCHANGE_PAGAMENTOS, rota,
                new Message(json.getBytes(StandardCharsets.UTF_8), propriedades));
    }

    private void aprovar(UUID pedidoId) {
        publicarComoPaymentService(pedidoId, "pagamento.aprovado", "APROVADO");
    }

    private void recusar(UUID pedidoId) {
        publicarComoPaymentService(pedidoId, "pagamento.recusado", "RECUSADO");
    }

    private void esperarStatus(UUID pedidoId, StatusPedido status) {
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertEquals(status, pedidoService.buscar(pedidoId).status()));
    }

    @Test
    @DisplayName("Deve confirmar o pedido e manter o estoque baixado quando o pagamento for aprovado")
    void deveConfirmarPedidoQuandoPagamentoAprovado() {

        //Arrange
        var pedidoId = comprar(2);

        //Act
        aprovar(pedidoId);

        //Assert
        esperarStatus(pedidoId, StatusPedido.CONFIRMADO);
        assertEquals(ESTOQUE - 2, estoqueAtual());
    }

    @Test
    @DisplayName("Deve cancelar o pedido e devolver o estoque quando o pagamento for recusado")
    void deveCancelarPedidoQuandoPagamentoRecusado() {

        //Arrange
        var pedidoId = comprar(2);

        //Act
        recusar(pedidoId);

        //Assert
        esperarStatus(pedidoId, StatusPedido.CANCELADO);
        assertEquals(ESTOQUE, estoqueAtual());
    }

    @Test
    @DisplayName("Deve devolver o estoque uma única vez quando a recusa chegar duplicada")
    void deveDevolverEstoqueUmaVezQuandoRecusaDuplicada() {

        //Arrange
        var recusado = comprar(2);
        var aprovado = comprar(6);

        //Act
        recusar(recusado);
        recusar(recusado);
        aprovar(aprovado);

        //Assert
        esperarStatus(aprovado, StatusPedido.CONFIRMADO);
        assertEquals(StatusPedido.CANCELADO, pedidoService.buscar(recusado).status());
        assertEquals(ESTOQUE - 6, estoqueAtual());
    }

    @Test
    @DisplayName("Deve mandar para a DLQ a recusa de um pedido já confirmado")
    void deveMandarParaDlqRecusaDePedidoConfirmado() {

        //Arrange
        var pedidoId = comprar(2);
        aprovar(pedidoId);
        esperarStatus(pedidoId, StatusPedido.CONFIRMADO);

        //Act
        recusar(pedidoId);

        //Assert
        assertNotNull(rabbitTemplate.receive(RabbitConfig.FILA_PAGAMENTO_PROCESSADO_DLQ, 10000));
        assertEquals(StatusPedido.CONFIRMADO, pedidoService.buscar(pedidoId).status());
        assertEquals(ESTOQUE - 2, estoqueAtual());
    }
}
