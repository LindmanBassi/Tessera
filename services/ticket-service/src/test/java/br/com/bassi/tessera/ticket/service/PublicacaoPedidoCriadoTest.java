package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.TestcontainersConfiguration;
import br.com.bassi.tessera.ticket.config.RabbitConfig;
import br.com.bassi.tessera.ticket.domain.Evento;
import br.com.bassi.tessera.ticket.domain.Lote;
import br.com.bassi.tessera.ticket.dto.PedidoCriadoMensagem;
import br.com.bassi.tessera.ticket.exception.EstoqueInsuficienteException;
import br.com.bassi.tessera.ticket.repository.EventoRepository;
import br.com.bassi.tessera.ticket.repository.LoteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PublicacaoPedidoCriadoTest {

    private static final String FILA = "teste.pedido-criado";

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

    @Autowired
    private TopicExchange exchangePedidos;

    private Lote pista;

    @BeforeEach
    void setUp() {
        var fila = new Queue(FILA);
        amqpAdmin.declareQueue(fila);
        amqpAdmin.declareBinding(BindingBuilder.bind(fila).to(exchangePedidos).with(RabbitConfig.ROTA_PEDIDO_CRIADO));
        amqpAdmin.purgeQueue(FILA, false);

        var show = eventoRepository.save(new Evento("Show", "Arena", Instant.parse("2027-03-20T23:00:00Z"), Instant.parse("2026-12-01T00:00:00Z")));
        pista = loteRepository.save(new Lote(show, "Pista", new BigDecimal("150.00"), 10));
    }

    private PedidoCriadoMensagem receber(long esperaMillis) {
        return rabbitTemplate.receiveAndConvert(FILA, esperaMillis, new ParameterizedTypeReference<>() {
        });
    }

    @Test
    @DisplayName("Deve publicar a mensagem com os dados do pedido depois da compra")
    void devePublicarMensagemDepoisDaCompra() {

        //Act
        var pedido = pedidoService.comprar(UUID.randomUUID(), pista.getId(), 2);

        //Assert
        var mensagem = receber(5000);
        assertNotNull(mensagem);
        assertEquals(pedido.id(), mensagem.pedidoId());
        assertEquals(pista.getId(), mensagem.loteId());
        assertEquals(2, mensagem.quantidade());
        assertEquals(0, new BigDecimal("300.00").compareTo(mensagem.valorTotal()));
    }

    @Test
    @DisplayName("Não deve publicar mensagem quando a compra falhar")
    void naoDevePublicarQuandoCompraFalhar() {

        //Act
        assertThrows(EstoqueInsuficienteException.class, () -> pedidoService.comprar(UUID.randomUUID(), pista.getId(), 11));

        //Assert
        assertNull(receber(1000));
    }

    @Test
    @DisplayName("Não deve publicar de novo quando a compra for repetida com a mesma chave")
    void naoDevePublicarDeNovoQuandoCompraRepetida() {

        //Arrange
        var chave = UUID.randomUUID();
        pedidoService.comprar(chave, pista.getId(), 2);
        assertNotNull(receber(5000));

        //Act
        pedidoService.comprar(chave, pista.getId(), 2);

        //Assert
        assertNull(receber(1000));
    }
}
