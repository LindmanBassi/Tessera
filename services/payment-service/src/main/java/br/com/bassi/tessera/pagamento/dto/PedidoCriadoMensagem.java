package br.com.bassi.tessera.pagamento.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PedidoCriadoMensagem(UUID pedidoId, UUID loteId, int quantidade, BigDecimal valorTotal, Instant criadoEm) {
}
