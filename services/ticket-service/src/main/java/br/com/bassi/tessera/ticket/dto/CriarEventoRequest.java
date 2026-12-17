package br.com.bassi.tessera.ticket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CriarEventoRequest(

        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 200, message = "Nome deve ter no máximo 200 caracteres")
        String nome,

        @NotBlank(message = "Local é obrigatório")
        @Size(max = 200, message = "Local deve ter no máximo 200 caracteres")
        String local,

        @NotNull(message = "Data de início é obrigatória")
        Instant iniciaEm) {
}
