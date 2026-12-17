package br.com.bassi.tessera.ticket.dto;

import br.com.bassi.tessera.ticket.domain.Pedido;
import br.com.bassi.tessera.ticket.domain.enums.StatusPedido;

import java.time.Instant;
import java.util.UUID;

public record PedidoResponse(UUID id, UUID loteId, int quantidade, StatusPedido status, Instant criadoEm) {

    public static PedidoResponse from(Pedido pedido) {
        return new PedidoResponse(pedido.getId(), pedido.getLote().getId(), pedido.getQuantidade(),
                pedido.getStatus(), pedido.getCriadoEm());
    }
}
