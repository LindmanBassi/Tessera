package br.com.bassi.tessera.pagamento.service;

import br.com.bassi.tessera.pagamento.domain.Pagamento;
import br.com.bassi.tessera.pagamento.dto.PagamentoProcessadoMensagem;
import br.com.bassi.tessera.pagamento.dto.PedidoCriadoMensagem;
import br.com.bassi.tessera.pagamento.repository.PagamentoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class PagamentoService {

    private final PagamentoRepository pagamentoRepository;
    private final BigDecimal limiteAprovacao;

    public PagamentoService(PagamentoRepository pagamentoRepository,
                            @Value("${tessera.pagamento.limite-aprovacao}") BigDecimal limiteAprovacao) {
        this.pagamentoRepository = pagamentoRepository;
        this.limiteAprovacao = limiteAprovacao;
    }

    @Transactional
    public PagamentoProcessadoMensagem processar(PedidoCriadoMensagem pedido) {

        var pagamento = pagamentoRepository.findByPedidoId(pedido.pedidoId())
                .orElseGet(() -> pagamentoRepository.saveAndFlush(
                        new Pagamento(pedido.pedidoId(), pedido.valorTotal(), limiteAprovacao)));

        return PagamentoProcessadoMensagem.from(pagamento);
    }
}
