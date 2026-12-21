package br.com.bassi.tessera.pagamento.service;

import br.com.bassi.tessera.pagamento.domain.Pagamento;
import br.com.bassi.tessera.pagamento.domain.enums.StatusPagamento;
import br.com.bassi.tessera.pagamento.dto.PedidoCriadoMensagem;
import br.com.bassi.tessera.pagamento.repository.PagamentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PagamentoServiceTest {

    private static final UUID PEDIDO_ID = UUID.randomUUID();

    @Mock
    private PagamentoRepository pagamentoRepository;

    private PagamentoService pagamentoService;

    @BeforeEach
    void setUp() {
        pagamentoService = new PagamentoService(pagamentoRepository, new BigDecimal("1000.00"));
    }

    private PedidoCriadoMensagem pedidoDe(String valor) {
        return new PedidoCriadoMensagem(PEDIDO_ID, UUID.randomUUID(), 2, new BigDecimal(valor), Instant.parse("2026-12-01T00:00:00Z"));
    }

    @Nested
    class processar {

        @Test
        @DisplayName("Deve salvar o pagamento aprovado quando o pedido ainda não foi processado")
        void deveSalvarPagamentoAprovado() {

            //Arrange
            when(pagamentoRepository.findByPedidoId(PEDIDO_ID)).thenReturn(Optional.empty());
            when(pagamentoRepository.saveAndFlush(any(Pagamento.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

            //Act
            var resultado = pagamentoService.processar(pedidoDe("300.00"));

            //Assert
            assertEquals(PEDIDO_ID, resultado.pedidoId());
            assertEquals(StatusPagamento.APROVADO, resultado.status());
            verify(pagamentoRepository).saveAndFlush(any(Pagamento.class));
        }

        @Test
        @DisplayName("Deve salvar o pagamento recusado quando o valor passar do limite")
        void deveSalvarPagamentoRecusado() {

            //Arrange
            when(pagamentoRepository.findByPedidoId(PEDIDO_ID)).thenReturn(Optional.empty());
            when(pagamentoRepository.saveAndFlush(any(Pagamento.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

            //Act
            var resultado = pagamentoService.processar(pedidoDe("1200.00"));

            //Assert
            assertEquals(StatusPagamento.RECUSADO, resultado.status());
        }

        @Test
        @DisplayName("Deve devolver o pagamento existente sem salvar outro quando o pedido já foi processado")
        void deveDevolverPagamentoExistenteQuandoPedidoJaProcessado() {

            //Arrange
            var existente = new Pagamento(PEDIDO_ID, new BigDecimal("300.00"), new BigDecimal("1000.00"));
            ReflectionTestUtils.setField(existente, "id", UUID.randomUUID());
            when(pagamentoRepository.findByPedidoId(PEDIDO_ID)).thenReturn(Optional.of(existente));

            //Act
            var resultado = pagamentoService.processar(pedidoDe("300.00"));

            //Assert
            assertEquals(existente.getId(), resultado.pagamentoId());
            verify(pagamentoRepository, never()).saveAndFlush(any());
        }
    }
}
