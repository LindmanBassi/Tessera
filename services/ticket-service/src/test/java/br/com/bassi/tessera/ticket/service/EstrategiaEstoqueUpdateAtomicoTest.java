package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.TestcontainersConfiguration;
import br.com.bassi.tessera.ticket.domain.Evento;
import br.com.bassi.tessera.ticket.domain.Lote;
import br.com.bassi.tessera.ticket.exception.EstoqueInsuficienteException;
import br.com.bassi.tessera.ticket.exception.RecursoNaoEncontradoException;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "tessera.estoque.estrategia=atomico")
@Import(TestcontainersConfiguration.class)
class EstrategiaEstoqueUpdateAtomicoTest {

    private static final int ESTOQUE = 10;
    private static final int COMPRADORES = 50;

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

    private int estoqueAtual() {
        return loteRepository.findById(pista.getId()).orElseThrow().getQuantidadeDisponivel();
    }

    @Test
    @DisplayName("Deve vender exatamente o estoque quando as compras forem simultâneas")
    void deveVenderExatamenteEstoqueQuandoComprasSimultaneas() {

        //Act
        var resultado = ExecucaoConcorrente.executar(COMPRADORES, () -> pedidoService.comprar(UUID.randomUUID(), pista.getId(), 1));

        //Assert
        assertEquals(ESTOQUE, resultado.sucessos());
        assertEquals(COMPRADORES - ESTOQUE, resultado.falhas());
        assertEquals(ESTOQUE, pedidoRepository.somarQuantidadeDoLote(pista.getId()));
        assertEquals(0, estoqueAtual());
    }

    @Test
    @DisplayName("Deve lançar exceção e manter o estoque quando a quantidade for maior que a disponível")
    void deveLancarExcecaoQuandoQuantidadeMaiorQueDisponivel() {

        //Act & Assert
        assertThrows(EstoqueInsuficienteException.class, () -> pedidoService.comprar(UUID.randomUUID(), pista.getId(), ESTOQUE + 1));
        assertEquals(ESTOQUE, estoqueAtual());
        assertEquals(0, pedidoRepository.somarQuantidadeDoLote(pista.getId()));
    }

    @Test
    @DisplayName("Deve lançar exceção quando o lote não existir")
    void deveLancarExcecaoQuandoLoteNaoExistir() {

        //Act & Assert
        assertThrows(RecursoNaoEncontradoException.class, () -> pedidoService.comprar(UUID.randomUUID(), UUID.randomUUID(), 1));
    }
}
