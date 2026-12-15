package bank.lojaDemo.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import bank.lojaDemo.client.RecebedorClient;
import bank.lojaDemo.dto.CobrancaRequest;
import bank.lojaDemo.dto.CobrancaResponse;
import bank.lojaDemo.dto.PedidoResponse;
import bank.lojaDemo.model.Pedido;
import bank.lojaDemo.model.PedidoStatus;
import bank.lojaDemo.model.Produto;
import bank.lojaDemo.repository.PedidoRepository;
import lombok.extern.slf4j.Slf4j;

/**
 * Pedidos da loja. A confirmação do pagamento é obtida consultando o status da
 * cobrança no recebedorPSP (a loja só conhece a API pública do recebedor).
 */
@Slf4j
@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final RecebedorClient recebedorClient;
    private final String chavePix;
    private final int expiracaoSegundos;
    private final String recebedorPublicUrl;

    public PedidoService(PedidoRepository pedidoRepository, RecebedorClient recebedorClient,
            @Value("${tccbank.loja-chave-pix}") String chavePix,
            @Value("${tccbank.loja-expiracao-s}") int expiracaoSegundos,
            @Value("${tccbank.recebedor-public-url}") String recebedorPublicUrl) {
        this.pedidoRepository = pedidoRepository;
        this.recebedorClient = recebedorClient;
        this.chavePix = chavePix;
        this.expiracaoSegundos = expiracaoSegundos;
        this.recebedorPublicUrl = recebedorPublicUrl;
    }

    /** Cria o pedido e solicita a cobrança Pix ao recebedorPSP ("Solicitar QR Code", Figura 3). */
    public PedidoResponse criar(Integer produtoId) {
        Produto produto = Produto.CATALOGO.stream()
                .filter(p -> p.id() == produtoId)
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado"));

        LocalDateTime agora = LocalDateTime.now();
        Pedido pedido = new Pedido();
        pedido.setProduto(produto.nome());
        pedido.setValor(produto.preco());
        pedido.setStatus(PedidoStatus.AGUARDANDO_PAGAMENTO);
        pedido.setCriadoEm(agora);
        pedido.setAtualizadoEm(agora);
        pedido = pedidoRepository.save(pedido);

        CobrancaResponse cobranca;
        try {
            cobranca = recebedorClient.criarCobranca(new CobrancaRequest(
                    produto.preco(), "Pedido " + pedido.getId() + " - " + produto.nome(), chavePix, expiracaoSegundos));
        } catch (ResponseStatusException e) {
            pedidoRepository.delete(pedido);
            throw e;
        }
        pedido.setTxid(cobranca.txid());
        pedido = pedidoRepository.save(pedido);
        log.info("Pedido {} criado com txid {}", pedido.getId(), pedido.getTxid());
        return PedidoResponse.comCobranca(pedido, cobranca, recebedorPublicUrl);
    }

    /** Lista os pedidos depois de sincronizar os que aguardam pagamento. */
    public List<PedidoResponse> listar() {
        for (Pedido pedido : pedidoRepository.findByStatus(PedidoStatus.AGUARDANDO_PAGAMENTO)) {
            sincronizar(pedido, recebedorClient.consultarCobranca(pedido.getTxid()));
        }
        return pedidoRepository.findAllByOrderByIdDesc().stream().map(PedidoResponse::semCobranca).toList();
    }

    /** Consulta um pedido (usado pelo checkout a cada 2 s), sincronizando com o recebedorPSP. */
    public PedidoResponse consultar(Long id) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado"));
        CobrancaResponse cobranca = recebedorClient.consultarCobranca(pedido.getTxid());
        if (pedido.getStatus() == PedidoStatus.AGUARDANDO_PAGAMENTO) {
            pedido = sincronizar(pedido, cobranca);
        }
        return PedidoResponse.comCobranca(pedido, cobranca, recebedorPublicUrl);
    }

    /** REALIZADO -> PAGO, REJEITADA -> RECUSADO, EXPIRADA -> EXPIRADO. */
    private Pedido sincronizar(Pedido pedido, CobrancaResponse cobranca) {
        PedidoStatus novo = switch (cobranca.status()) {
            case "REALIZADO" -> PedidoStatus.PAGO;
            case "REJEITADA" -> PedidoStatus.RECUSADO;
            case "EXPIRADA" -> PedidoStatus.EXPIRADO;
            default -> PedidoStatus.AGUARDANDO_PAGAMENTO;
        };
        if (novo == pedido.getStatus()) {
            return pedido;
        }
        log.info("Pedido {} mudou de {} para {}", pedido.getId(), pedido.getStatus(), novo);
        pedido.setStatus(novo);
        pedido.setAtualizadoEm(LocalDateTime.now());
        return pedidoRepository.save(pedido);
    }
}
