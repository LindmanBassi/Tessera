package br.com.bassi.tessera.ticket.controller;

import br.com.bassi.tessera.ticket.dto.CriarEventoRequest;
import br.com.bassi.tessera.ticket.dto.CriarLoteRequest;
import br.com.bassi.tessera.ticket.dto.EventoResponse;
import br.com.bassi.tessera.ticket.dto.LoteResponse;
import br.com.bassi.tessera.ticket.service.EventoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@Tag(name = "Eventos")
@RestController
@RequestMapping("/api/eventos")
@RequiredArgsConstructor
public class EventoController {

    private final EventoService eventoService;

    @Operation(summary = "Criar um evento")
    @ApiResponse(responseCode = "201", description = "Evento criado")
    @ApiResponse(responseCode = "400", description = "Campos inválidos",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Evento no passado",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<EventoResponse> criar(@RequestBody @Valid CriarEventoRequest request) {

        var evento = eventoService.criar(request);
        return ResponseEntity.created(URI.create("/api/eventos/" + evento.id())).body(evento);
    }

    @Operation(summary = "Buscar um evento com os lotes e o estoque de cada um")
    @ApiResponse(responseCode = "200", description = "Evento encontrado")
    @ApiResponse(responseCode = "404", description = "Evento não encontrado",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}")
    public ResponseEntity<EventoResponse> buscar(@PathVariable UUID id) {

        return ResponseEntity.ok(eventoService.buscar(id));
    }

    @Operation(summary = "Criar um lote de ingressos no evento")
    @ApiResponse(responseCode = "201", description = "Lote criado com todo o estoque disponível")
    @ApiResponse(responseCode = "400", description = "Campos inválidos",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Evento não encontrado",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Evento já começou",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{id}/lotes")
    public ResponseEntity<LoteResponse> criarLote(@PathVariable UUID id, @RequestBody @Valid CriarLoteRequest request) {

        var lote = eventoService.criarLote(id, request);
        return ResponseEntity.created(URI.create("/api/eventos/" + id)).body(lote);
    }
}
