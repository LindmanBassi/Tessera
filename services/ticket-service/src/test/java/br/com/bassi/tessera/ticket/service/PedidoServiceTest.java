package br.com.bassi.tessera.ticket.service;

import br.com.bassi.tessera.ticket.domain.ChaveIdempotencia;
import br.com.bassi.tessera.ticket.domain.Evento;
import br.com.bassi.tessera.ticket.domain.Lote;
import br.com.bassi.tessera.ticket.domain.Pedido;
import br.com.bassi.tessera.ticket.domain.enums.StatusPedido;
import br.com.bassi.tessera.ticket.dto.PedidoCriadoMensagem;
import br.com.bassi.tessera.ticket.exception.ChaveIdempotenciaConcorrenteException;
import br.com.bassi.tessera.ticket.exception.ChaveIdempotenciaReutilizadaException;
import br.com.bassi.tessera.ticket.exception.EstoqueInsuficienteException;
import br.com.bassi.tessera.ticket.exception.RecursoNaoEncontradoException;
import br.com.bassi.tessera.ticket.exception.RegraNegocioException;
import br.com.bassi.tessera.ticket.repository.ChaveIdempotenciaRepository;
import br.com.bassi.tessera.ticket.repository.LoteRepository;
import br.com.bassi.tessera.ticket.repository.PedidoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    private static final UUID LOTE_ID = UUID.randomUUID();
    private static final UUID CHAVE = UUID.randomUUID();

    @Mock
    private EstrategiaEstoque estrategiaEstoque;

    @Mock
    private LoteRepository loteRepository;

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private ChaveIdempotenciaRepository chaveIdempotenciaRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private PedidoService pedidoService;

    @BeforeEach
    void setUp() {
        pedidoService = new PedidoService(estrategiaEstoque, loteRepository, pedidoRepository, chaveIdempotenciaRepository, eventPublisher);
    }

    private Lote pistaComId() {
        var show = new Evento("Show", "Arena", Instant.parse("2027-03-20T23:00:00Z"), Instant.parse("2026-12-01T00:00:00Z"));
        var lote = new Lote(show, "Pista", new BigDecimal("150.00"), 10);
        ReflectionTestUtils.setField(lote, "id", LOTE_ID);
        return lote;
    }

    private ChaveIdempotencia chaveJaUsada(int quantidade) {
        var pedido = new Pedido(pistaComId(), quantidade);
        ReflectionTestUtils.setField(pedido, "id", UUID.randomUUID());
        return new ChaveIdempotencia(CHAVE, pedido);
    }

    @Nested
    class comprar {

        @Test
        @DisplayName("Deve reservar o estoque, salvar o pedido e registrar a chave, nessa ordem")
        void deveReservarSalvarERegistrarChave() {

            //Arrange
            when(chaveIdempotenciaRepository.findByChave(CHAVE)).thenReturn(Optional.empty());
            when(loteRepository.getReferenceById(LOTE_ID)).thenReturn(pistaComId());
            when(pedidoRepository.saveAndFlush(any(Pedido.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

            //Act
            var response = pedidoService.comprar(CHAVE, LOTE_ID, 2);

            //Assert
            assertEquals(LOTE_ID, response.loteId());
            assertEquals(2, response.quantidade());

            var ordem = inOrder(estrategiaEstoque, pedidoRepository, chaveIdempotenciaRepository);
            ordem.verify(estrategiaEstoque).reservar(LOTE_ID, 2);
            ordem.verify(pedidoRepository).saveAndFlush(any(Pedido.class));
            ordem.verify(chaveIdempotenciaRepository).saveAndFlush(any(ChaveIdempotencia.class));
        }

        @Test
        @DisplayName("Deve publicar o pedido criado com o valor total da compra")
        void devePublicarPedidoCriadoComValorTotal() {

            //Arrange
            when(chaveIdempotenciaRepository.findByChave(CHAVE)).thenReturn(Optional.empty());
            when(loteRepository.getReferenceById(LOTE_ID)).thenReturn(pistaComId());
            when(pedidoRepository.saveAndFlush(any(Pedido.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

            //Act
            pedidoService.comprar(CHAVE, LOTE_ID, 2);

            //Assert
            var captor = ArgumentCaptor.forClass(PedidoCriadoMensagem.class);
            verify(eventPublisher).publishEvent(captor.capture());
            assertEquals(LOTE_ID, captor.getValue().loteId());
            assertEquals(2, captor.getValue().quantidade());
            assertEquals(new BigDecimal("300.00"), captor.getValue().valorTotal());
        }

        @Test
        @DisplayName("Não deve salvar o pedido nem a chave quando o estoque for insuficiente")
        void naoDeveSalvarPedidoQuandoEstoqueInsuficiente() {

            //Arrange
            when(chaveIdempotenciaRepository.findByChave(CHAVE)).thenReturn(Optional.empty());
            doThrow(new EstoqueInsuficienteException()).when(estrategiaEstoque).reservar(LOTE_ID, 2);

            //Act & Assert
            assertThrows(EstoqueInsuficienteException.class, () -> pedidoService.comprar(CHAVE, LOTE_ID, 2));
            verifyNoInteractions(pedidoRepository, eventPublisher);
            verify(chaveIdempotenciaRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("Deve devolver o pedido existente sem reservar estoque quando a chave já foi usada")
        void deveDevolverPedidoExistenteQuandoChaveJaUsada() {

            //Arrange
            var chave = chaveJaUsada(2);
            when(chaveIdempotenciaRepository.findByChave(CHAVE)).thenReturn(Optional.of(chave));

            //Act
            var response = pedidoService.comprar(CHAVE, LOTE_ID, 2);

            //Assert
            assertEquals(chave.getPedido().getId(), response.id());
            verifyNoInteractions(estrategiaEstoque, pedidoRepository, eventPublisher);
        }

        @Test
        @DisplayName("Deve lançar exceção quando a chave já foi usada com dados diferentes")
        void deveLancarExcecaoQuandoChaveUsadaComDadosDiferentes() {

            //Arrange
            when(chaveIdempotenciaRepository.findByChave(CHAVE)).thenReturn(Optional.of(chaveJaUsada(2)));

            //Act & Assert
            assertThrows(ChaveIdempotenciaReutilizadaException.class, () -> pedidoService.comprar(CHAVE, LOTE_ID, 3));
            verifyNoInteractions(estrategiaEstoque, pedidoRepository);
        }

        @Test
        @DisplayName("Deve sinalizar para tentar de novo quando outra requisição gravou a mesma chave antes")
        void deveSinalizarRetryQuandoChaveGravadaPorOutraRequisicao() {

            //Arrange
            when(chaveIdempotenciaRepository.findByChave(CHAVE)).thenReturn(Optional.empty());
            when(loteRepository.getReferenceById(LOTE_ID)).thenReturn(pistaComId());
            when(pedidoRepository.saveAndFlush(any(Pedido.class))).thenAnswer(invocacao -> invocacao.getArgument(0));
            when(chaveIdempotenciaRepository.saveAndFlush(any(ChaveIdempotencia.class)))
                    .thenThrow(new DataIntegrityViolationException("uk_chaves_idempotencia_chave"));

            //Act & Assert
            assertThrows(ChaveIdempotenciaConcorrenteException.class, () -> pedidoService.comprar(CHAVE, LOTE_ID, 2));
        }
    }

    @Nested
    class buscar {

        @Test
        @DisplayName("Deve retornar o pedido quando existir")
        void deveRetornarPedidoQuandoExistir() {

            //Arrange
            var pedido = new Pedido(pistaComId(), 3);
            var pedidoId = UUID.randomUUID();
            ReflectionTestUtils.setField(pedido, "id", pedidoId);
            when(pedidoRepository.findById(pedidoId)).thenReturn(Optional.of(pedido));

            //Act
            var response = pedidoService.buscar(pedidoId);

            //Assert
            assertEquals(pedidoId, response.id());
            assertEquals(LOTE_ID, response.loteId());
            assertEquals(3, response.quantidade());
        }

        @Test
        @DisplayName("Deve lançar exceção quando o pedido não existir")
        void deveLancarExcecaoQuandoPedidoNaoExistir() {

            //Arrange
            var pedidoId = UUID.randomUUID();
            when(pedidoRepository.findById(pedidoId)).thenReturn(Optional.empty());

            //Act & Assert
            var excecao = assertThrows(RecursoNaoEncontradoException.class, () -> pedidoService.buscar(pedidoId));
            assertEquals("Pedido não encontrado", excecao.getMessage());
        }
    }

    private Pedido pedidoSalvo(UUID pedidoId) {
        var pedido = new Pedido(pistaComId(), 2);
        ReflectionTestUtils.setField(pedido, "id", pedidoId);
        when(pedidoRepository.buscarParaAtualizar(pedidoId)).thenReturn(Optional.of(pedido));
        return pedido;
    }

    @Nested
    class confirmar {

        @Test
        @DisplayName("Deve confirmar o pedido sem mexer no estoque")
        void deveConfirmarPedidoSemMexerNoEstoque() {

            //Arrange
            var pedidoId = UUID.randomUUID();
            pedidoSalvo(pedidoId);

            //Act
            var response = pedidoService.confirmar(pedidoId);

            //Assert
            assertEquals(StatusPedido.CONFIRMADO, response.status());
            verifyNoInteractions(loteRepository);
        }

        @Test
        @DisplayName("Deve ignorar quando o pedido já estiver confirmado")
        void deveIgnorarQuandoPedidoJaConfirmado() {

            //Arrange
            var pedidoId = UUID.randomUUID();
            pedidoSalvo(pedidoId).confirmar();

            //Act
            var response = pedidoService.confirmar(pedidoId);

            //Assert
            assertEquals(StatusPedido.CONFIRMADO, response.status());
        }

        @Test
        @DisplayName("Deve lançar exceção quando o pedido estiver cancelado")
        void deveLancarExcecaoQuandoPedidoCancelado() {

            //Arrange
            var pedidoId = UUID.randomUUID();
            pedidoSalvo(pedidoId).cancelar();

            //Act & Assert
            assertThrows(RegraNegocioException.class, () -> pedidoService.confirmar(pedidoId));
        }

        @Test
        @DisplayName("Deve lançar exceção quando o pedido não existir")
        void deveLancarExcecaoQuandoPedidoNaoExistir() {

            //Arrange
            var pedidoId = UUID.randomUUID();
            when(pedidoRepository.buscarParaAtualizar(pedidoId)).thenReturn(Optional.empty());

            //Act & Assert
            assertThrows(RecursoNaoEncontradoException.class, () -> pedidoService.confirmar(pedidoId));
        }
    }

    @Nested
    class cancelar {

        @Test
        @DisplayName("Deve cancelar o pedido e devolver o estoque")
        void deveCancelarPedidoEDevolverEstoque() {

            //Arrange
            var pedidoId = UUID.randomUUID();
            pedidoSalvo(pedidoId);

            //Act
            var response = pedidoService.cancelar(pedidoId);

            //Assert
            assertEquals(StatusPedido.CANCELADO, response.status());
            verify(loteRepository).devolverEstoque(LOTE_ID, 2);
        }

        @Test
        @DisplayName("Não deve devolver o estoque de novo quando o pedido já estiver cancelado")
        void naoDeveDevolverEstoqueQuandoPedidoJaCancelado() {

            //Arrange
            var pedidoId = UUID.randomUUID();
            pedidoSalvo(pedidoId).cancelar();

            //Act
            var response = pedidoService.cancelar(pedidoId);

            //Assert
            assertEquals(StatusPedido.CANCELADO, response.status());
            verify(loteRepository, never()).devolverEstoque(any(), anyInt());
        }

        @Test
        @DisplayName("Deve lançar exceção e não devolver o estoque quando o pedido estiver confirmado")
        void deveLancarExcecaoQuandoPedidoConfirmado() {

            //Arrange
            var pedidoId = UUID.randomUUID();
            pedidoSalvo(pedidoId).confirmar();

            //Act & Assert
            assertThrows(RegraNegocioException.class, () -> pedidoService.cancelar(pedidoId));
            verify(loteRepository, never()).devolverEstoque(any(), anyInt());
        }
    }

    @Nested
    class expirar {

        @Test
        @DisplayName("Deve cancelar e devolver o estoque quando o pedido ainda estiver aguardando pagamento")
        void deveCancelarQuandoAguardandoPagamento() {

            //Arrange
            var pedidoId = UUID.randomUUID();
            var pedido = pedidoSalvo(pedidoId);

            //Act
            pedidoService.expirar(pedidoId);

            //Assert
            assertEquals(StatusPedido.CANCELADO, pedido.getStatus());
            verify(loteRepository).devolverEstoque(LOTE_ID, 2);
        }

        @Test
        @DisplayName("Não deve mexer no pedido quando o pagamento já tiver sido confirmado")
        void naoDeveMexerQuandoPedidoConfirmado() {

            //Arrange
            var pedidoId = UUID.randomUUID();
            var pedido = pedidoSalvo(pedidoId);
            pedido.confirmar();

            //Act
            pedidoService.expirar(pedidoId);

            //Assert
            assertEquals(StatusPedido.CONFIRMADO, pedido.getStatus());
            verify(loteRepository, never()).devolverEstoque(any(), anyInt());
        }

        @Test
        @DisplayName("Não deve devolver o estoque de novo quando o pedido já estiver cancelado")
        void naoDeveDevolverEstoqueQuandoPedidoJaCancelado() {

            //Arrange
            var pedidoId = UUID.randomUUID();
            pedidoSalvo(pedidoId).cancelar();

            //Act
            pedidoService.expirar(pedidoId);

            //Assert
            verify(loteRepository, never()).devolverEstoque(any(), anyInt());
        }
    }
}
