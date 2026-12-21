package br.com.bassi.tessera.pagamento.dto;

import br.com.bassi.tessera.pagamento.domain.Pagamento;
import br.com.bassi.tessera.pagamento.domain.enums.StatusPagamento;

import java.util.UUID;

public record PagamentoProcessadoMensagem(UUID pagamentoId, UUID pedidoId, StatusPagamento status) {

    public static PagamentoProcessadoMensagem from(Pagamento pagamento) {
        return new PagamentoProcessadoMensagem(pagamento.getId(), pagamento.getPedidoId(), pagamento.getStatus());
    }
}
