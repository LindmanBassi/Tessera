package br.com.bassi.tessera.ticket.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CriarPedidoRequest(

        @NotNull(message = "Lote é obrigatório")
        UUID loteId,

        @NotNull(message = "Quantidade é obrigatória")
        @Min(value = 1, message = "Quantidade deve ser no mínimo 1")
        @Max(value = 6, message = "Quantidade deve ser no máximo 6 por pedido")
        Integer quantidade) {
}
