package br.com.bassi.tessera.ticket.dto;

import br.com.bassi.tessera.ticket.domain.Lote;

import java.math.BigDecimal;
import java.util.UUID;

public record LoteResponse(UUID id, String nome, BigDecimal preco, int quantidadeTotal, int quantidadeDisponivel) {

    public static LoteResponse from(Lote lote) {
        return new LoteResponse(lote.getId(), lote.getNome(), lote.getPreco(), lote.getQuantidadeTotal(),
                lote.getQuantidadeDisponivel());
    }
}
