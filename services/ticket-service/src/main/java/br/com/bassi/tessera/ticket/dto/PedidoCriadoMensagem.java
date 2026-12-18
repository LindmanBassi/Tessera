package br.com.bassi.tessera.ticket.dto;

import br.com.bassi.tessera.ticket.domain.Pedido;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PedidoCriadoMensagem(UUID pedidoId, UUID loteId, int quantidade, BigDecimal valorTotal, Instant criadoEm) {

    public static PedidoCriadoMensagem from(Pedido pedido) {
        var valorTotal = pedido.getLote().getPreco().multiply(BigDecimal.valueOf(pedido.getQuantidade()));
        return new PedidoCriadoMensagem(pedido.getId(), pedido.getLote().getId(), pedido.getQuantidade(),
                valorTotal, pedido.getCriadoEm());
    }
}
