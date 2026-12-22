package br.com.bassi.tessera.ticket.dto;

import br.com.bassi.tessera.ticket.domain.enums.StatusPagamento;

import java.util.UUID;

public record PagamentoProcessadoMensagem(UUID pagamentoId, UUID pedidoId, StatusPagamento status) {
}
