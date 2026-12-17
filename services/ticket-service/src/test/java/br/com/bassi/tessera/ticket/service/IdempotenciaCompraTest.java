package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.TestcontainersConfiguration;
import br.com.bassi.tessera.ticket.domain.Evento;
import br.com.bassi.tessera.ticket.domain.Lote;
import br.com.bassi.tessera.ticket.repository.EventoRepository;
import br.com.bassi.tessera.ticket.repository.LoteRepository;
import br.com.bassi.tessera.ticket.repository.PedidoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class IdempotenciaCompraTest {

    private static final int ESTOQUE = 10;
    private static final int REENVIOS = 20;

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private EventoRepository eventoRepository;

    @Autowired
    private LoteRepository loteRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

    private Lote pista;

    @BeforeEach
    void setUp() {
        var show = eventoRepository.save(new Evento("Show", "Arena", Instant.parse("2027-03-20T23:00:00Z"), Instant.parse("2026-12-01T00:00:00Z")));
        pista = loteRepository.save(new Lote(show, "Pista", new BigDecimal("150.00"), ESTOQUE));
    }

    @Test
    @DisplayName("Deve criar um único pedido quando a mesma chave chegar várias vezes ao mesmo tempo")
    void deveCriarUmUnicoPedidoQuandoMesmaChaveSimultanea() {

        //Arrange
        var chave = UUID.randomUUID();
        Set<UUID> idsDevolvidos = ConcurrentHashMap.newKeySet();

        //Act
        var resultado = ExecucaoConcorrente.executar(REENVIOS,
                () -> idsDevolvidos.add(pedidoService.comprar(chave, pista.getId(), 2).id()));

        //Assert
        assertEquals(REENVIOS, resultado.sucessos());
        assertEquals(1, idsDevolvidos.size());
        assertEquals(2, pedidoRepository.somarQuantidadeDoLote(pista.getId()));
        assertEquals(ESTOQUE - 2, loteRepository.findById(pista.getId()).orElseThrow().getQuantidadeDisponivel());
    }
}
