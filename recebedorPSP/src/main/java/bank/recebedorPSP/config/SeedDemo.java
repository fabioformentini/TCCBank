package bank.recebedorPSP.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import bank.recebedorPSP.client.BancoCentralClient;
import bank.recebedorPSP.dto.ChavePixRequest;
import bank.recebedorPSP.dto.ClienteRequest;
import bank.recebedorPSP.dto.ContaRequest;
import bank.recebedorPSP.model.ChavePixTipo;
import bank.recebedorPSP.model.Cliente;
import bank.recebedorPSP.model.Conta;
import bank.recebedorPSP.model.ContaTipo;
import bank.recebedorPSP.repository.ClienteRepository;
import bank.recebedorPSP.service.ChavePixService;
import bank.recebedorPSP.service.ClienteService;
import bank.recebedorPSP.service.ContaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Dados de demonstração (SEED_DEMO=true): o lojista "Loja Demo" com conta e chave
 * Pix EMAIL registrada no DICT. Só roda com o banco vazio.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeedDemo implements ApplicationRunner {

    private static final int TENTATIVAS = 10;
    private static final long INTERVALO_MS = 3000;

    private final ClienteRepository clienteRepository;
    private final ClienteService clienteService;
    private final ContaService contaService;
    private final ChavePixService chavePixService;
    private final BancoCentralClient bancoCentralClient;

    @Value("${tccbank.seed-demo}")
    private boolean seedDemo;

    @Value("${tccbank.psp-ispb}")
    private String pspIspb;

    @Override
    public void run(ApplicationArguments args) throws InterruptedException {
        if (!seedDemo || clienteRepository.count() > 0) {
            return;
        }
        if (!aguardarBancoCentral()) {
            log.error("Seed não executado: o BancoCentral não respondeu após {} tentativas", TENTATIVAS);
            return;
        }
        Cliente loja = clienteService.criar(new ClienteRequest(
                "Loja Demo", "12345678000190", "contato@lojademo.dev", "(27) 3333-0000"));
        Conta conta = contaService.criar(new ContaRequest("10001", "0001", 0.0, ContaTipo.CORRENTE, loja.getId()));
        try {
            chavePixService.criar(new ChavePixRequest(ChavePixTipo.EMAIL, "loja@tccbank.dev", true, conta.getId()));
        } catch (ResponseStatusException e) {
            log.error("Seed: não foi possível registrar a chave da loja no DICT: {}", e.getReason());
        }
        log.info("Seed de demonstração criado: Loja Demo, conta 0001/10001, chave loja@tccbank.dev");
    }

    private boolean aguardarBancoCentral() throws InterruptedException {
        for (int tentativa = 1; tentativa <= TENTATIVAS; tentativa++) {
            if (bancoCentralClient.participanteCadastrado(pspIspb)) {
                return true;
            }
            log.info("Seed: aguardando o BancoCentral (tentativa {}/{})", tentativa, TENTATIVAS);
            Thread.sleep(INTERVALO_MS);
        }
        return false;
    }
}
