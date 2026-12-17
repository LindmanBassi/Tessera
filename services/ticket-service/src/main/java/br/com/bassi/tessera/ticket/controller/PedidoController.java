package br.com.bassi.tessera.ticket.controller;

import br.com.bassi.tessera.ticket.dto.CriarPedidoRequest;
import br.com.bassi.tessera.ticket.dto.PedidoResponse;
import br.com.bassi.tessera.ticket.service.PedidoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/pedidos")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoService pedidoService;

    @PostMapping
    public ResponseEntity<PedidoResponse> comprar(@RequestHeader("Idempotency-Key") UUID chaveIdempotencia,
                                                  @RequestBody @Valid CriarPedidoRequest request) {

        var pedido = pedidoService.comprar(chaveIdempotencia, request.loteId(), request.quantidade());
        return ResponseEntity.created(URI.create("/api/pedidos/" + pedido.id())).body(pedido);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PedidoResponse> buscar(@PathVariable UUID id) {

        return ResponseEntity.ok(pedidoService.buscar(id));
    }
}
