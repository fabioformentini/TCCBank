package bank.pagadorPSP.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import bank.pagadorPSP.client.BancoCentralClient;
import bank.pagadorPSP.dto.PagarRequest;
import bank.pagadorPSP.dto.ProcessarPagamentoRequest;
import bank.pagadorPSP.dto.RejeicaoBCRequest;
import bank.pagadorPSP.dto.RejeitarRequest;
import bank.pagadorPSP.dto.TransacaoBCResponse;
import bank.pagadorPSP.model.Conta;
import bank.pagadorPSP.model.MensagemTipo;
import bank.pagadorPSP.model.Pagamento;
import bank.pagadorPSP.model.StatusPix;
import bank.pagadorPSP.model.StatusSPI;
import bank.pagadorPSP.repository.PagamentoRepository;

/**
 * Iniciação do pagamento pelo consumidor (Figura 3). A chamada ao BancoCentral é
 * síncrona; a confirmação ao lojista chega depois, por webhook do BancoCentral.
 */
@Service
public class PagamentoService {

    private final PagamentoRepository pagamentoRepository;
    private final ContaService contaService;
    private final BancoCentralClient bancoCentralClient;
    private final MensagemService mensagemService;
    private final AuditoriaService auditoriaService;
    private final String pspIspb;

    public PagamentoService(PagamentoRepository pagamentoRepository, ContaService contaService,
            BancoCentralClient bancoCentralClient, MensagemService mensagemService,
            AuditoriaService auditoriaService, @Value("${tccbank.psp-ispb}") String pspIspb) {
        this.pagamentoRepository = pagamentoRepository;
        this.contaService = contaService;
        this.bancoCentralClient = bancoCentralClient;
        this.mensagemService = mensagemService;
        this.auditoriaService = auditoriaService;
        this.pspIspb = pspIspb;
    }

    public Map<String, String> pagar(PagarRequest pedido) {
        // 1. Conta pagadora
        Conta conta = contaService.buscar(pedido.contaId());

        // 2. "Solicitar Dados da Transação"
        TransacaoBCResponse transacao = consultarTransacaoPendente(pedido.txid());

        // 3. Saldo insuficiente: pagamento recusado no próprio PSP
        if (conta.getSaldo() < transacao.valor()) {
            Pagamento recusado = salvar(transacao, pedido.chaveDestino(), conta, StatusPix.REJEITADA);
            auditoriaService.registrar("PAGAMENTO_SALDO_INSUFICIENTE",
                    "txid " + transacao.txid() + ": saldo " + conta.getSaldo() + " menor que " + transacao.valor(), recusado.getId());
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Saldo insuficiente");
        }

        // 4. Pagamento PROCESSADA enquanto aguarda o BancoCentral
        Pagamento pagamento = salvar(transacao, pedido.chaveDestino(), conta, StatusPix.PROCESSADA);
        auditoriaService.registrar("PAGAMENTO_INICIADO", "txid " + transacao.txid() + " enviado ao BancoCentral", pagamento.getId());

        // 5. "Confirmar Pagamento": chamada síncrona ao BancoCentral
        ProcessarPagamentoRequest ordem = new ProcessarPagamentoRequest(transacao.txid(), pspIspb);
        try {
            bancoCentralClient.processarPagamento(ordem);
        } catch (ResponseStatusException e) {
            // 7. Erro do BancoCentral: pagamento rejeitado e erro repassado
            pagamento.setStatus(StatusPix.REJEITADA);
            pagamentoRepository.save(pagamento);
            mensagemService.registrar(MensagemTipo.PAGAMENTO, ordem, StatusSPI.REJEITADA, pagamento.getId());
            auditoriaService.registrar("PAGAMENTO_REJEITADO", "txid " + transacao.txid() + ": " + e.getReason(), pagamento.getId());
            throw e;
        }

        // 6. Liquidado: debita a conta e marca o pagamento como REALIZADO
        contaService.debitar(conta.getId(), transacao.valor());
        pagamento.setStatus(StatusPix.REALIZADO);
        pagamentoRepository.save(pagamento);
        mensagemService.registrar(MensagemTipo.PAGAMENTO, ordem, StatusSPI.PROCESSADA, pagamento.getId());
        auditoriaService.registrar("PAGAMENTO_LIQUIDADO",
                "txid " + transacao.txid() + ": débito de " + transacao.valor() + " na conta " + conta.getNumero(), pagamento.getId());

        return Map.of(
                "txid", transacao.txid(),
                "status", "PROCESSADA",
                "mensagem", "Pagamento enviado. Aguardando confirmação.");
    }

    /** Rejeição do pagamento pelo consumidor (Figura 4). */
    public Map<String, String> rejeitar(RejeitarRequest pedido) {
        Conta conta = pedido.contaId() != null ? contaService.buscar(pedido.contaId()) : null;

        // 1. Dados da transação (404 se não existe, 409 se não está pendente)
        TransacaoBCResponse transacao = consultarTransacaoPendente(pedido.txid());

        // 2. Avisa o BancoCentral, que notifica o recebedor por webhook
        RejeicaoBCRequest rejeicao = new RejeicaoBCRequest(transacao.txid(), pspIspb, "RECUSADA_PELO_PAGADOR");
        try {
            bancoCentralClient.rejeitarPagamento(rejeicao);
        } catch (ResponseStatusException e) {
            mensagemService.registrar(MensagemTipo.REJEICAO, rejeicao, StatusSPI.REJEITADA, null);
            throw e;
        }

        // 3. Registra o pagamento recusado
        Pagamento pagamento = salvar(transacao, pedido.chaveDestino(), conta, StatusPix.REJEITADA);
        mensagemService.registrar(MensagemTipo.REJEICAO, rejeicao, StatusSPI.PROCESSADA, pagamento.getId());
        auditoriaService.registrar("PAGAMENTO_RECUSADO_PELO_PAGADOR", "txid " + transacao.txid(), pagamento.getId());

        return Map.of("txid", transacao.txid(), "status", "REJEITADA");
    }

    public List<Pagamento> listar() {
        // Pagamento não tem data no modelo (Figura 5): a ordem de inserção é invertida para mostrar os mais recentes primeiro.
        List<Pagamento> pagamentos = new ArrayList<>(pagamentoRepository.findAll());
        Collections.reverse(pagamentos);
        return pagamentos;
    }

    private TransacaoBCResponse consultarTransacaoPendente(String txid) {
        TransacaoBCResponse transacao = bancoCentralClient.consultarTransacao(txid);
        if (!"PENDENTE".equals(transacao.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A transação " + txid + " não está pendente (status " + transacao.status() + ")");
        }
        return transacao;
    }

    private Pagamento salvar(TransacaoBCResponse transacao, String chaveDestino, Conta conta, StatusPix status) {
        Pagamento pagamento = new Pagamento();
        pagamento.setTxid(transacao.txid());
        pagamento.setValor(transacao.valor());
        pagamento.setDescricao("Pix para " + transacao.recebedorNome() + " (ISPB " + transacao.recebedorISPB() + ")");
        pagamento.setChaveDestino(chaveDestino);
        pagamento.setStatus(status);
        pagamento.setConta(conta);
        return pagamentoRepository.save(pagamento);
    }
}
