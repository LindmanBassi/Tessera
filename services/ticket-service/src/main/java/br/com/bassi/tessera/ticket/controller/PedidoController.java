package br.com.bassi.tessera.ticket.controller;

import br.com.bassi.tessera.ticket.dto.CriarPedidoRequest;
import br.com.bassi.tessera.ticket.dto.PedidoResponse;
import br.com.bassi.tessera.ticket.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

@Tag(name = "Pedidos")
@RestController
@RequestMapping("/api/pedidos")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoService pedidoService;

    @Operation(summary = "Comprar ingressos de um lote",
            description = "Reenviar a mesma Idempotency-Key devolve o pedido já criado, sem comprar de novo.")
    @ApiResponse(responseCode = "201", description = "Pedido criado (ou devolvido, se a chave já foi usada)")
    @ApiResponse(responseCode = "400", description = "Campos inválidos ou Idempotency-Key ausente",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Lote não encontrado",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Estoque insuficiente",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Idempotency-Key já usada com dados diferentes",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<PedidoResponse> comprar(
            @Parameter(description = "UUID gerado pelo cliente para cada intenção de compra")
            @RequestHeader("Idempotency-Key") UUID chaveIdempotencia,
            @RequestBody @Valid CriarPedidoRequest request) {

        var pedido = pedidoService.comprar(chaveIdempotencia, request.loteId(), request.quantidade());
        return ResponseEntity.created(URI.create("/api/pedidos/" + pedido.id())).body(pedido);
    }

    @Operation(summary = "Buscar um pedido")
    @ApiResponse(responseCode = "200", description = "Pedido encontrado")
    @ApiResponse(responseCode = "404", description = "Pedido não encontrado",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}")
    public ResponseEntity<PedidoResponse> buscar(@PathVariable UUID id) {

        return ResponseEntity.ok(pedidoService.buscar(id));
    }
}
