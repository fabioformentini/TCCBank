package bank.pagadorPSP.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import bank.pagadorPSP.client.BancoCentralClient;
import bank.pagadorPSP.dto.ChavePixRequest;
import bank.pagadorPSP.dto.ClienteRequest;
import bank.pagadorPSP.dto.ContaRequest;
import bank.pagadorPSP.model.ChavePixTipo;
import bank.pagadorPSP.model.Cliente;
import bank.pagadorPSP.model.Conta;
import bank.pagadorPSP.model.ContaTipo;
import bank.pagadorPSP.repository.ClienteRepository;
import bank.pagadorPSP.service.ChavePixService;
import bank.pagadorPSP.service.ClienteService;
import bank.pagadorPSP.service.ContaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Dados de demonstração (SEED_DEMO=true): "Maria Consumidora" com saldo 1000.00 e
 * chave Pix CPF registrada no DICT, e "João Sem Saldo" com saldo 5.00 (para
 * demonstrar saldo insuficiente). Só roda com o banco vazio.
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
        Cliente maria = clienteService.criar(new ClienteRequest(
                "Maria Consumidora", "12345678909", "maria@exemplo.dev", "(27) 99999-0001"));
        Conta contaMaria = contaService.criar(new ContaRequest("20001", "0001", 1000.0, ContaTipo.CORRENTE, maria.getId()));
        try {
            chavePixService.criar(new ChavePixRequest(ChavePixTipo.CPF, maria.getRegistro(), true, contaMaria.getId()));
        } catch (ResponseStatusException e) {
            log.error("Seed: não foi possível registrar a chave da Maria no DICT: {}", e.getReason());
        }

        Cliente joao = clienteService.criar(new ClienteRequest(
                "João Sem Saldo", "98765432100", "joao@exemplo.dev", "(27) 99999-0002"));
        contaService.criar(new ContaRequest("20002", "0001", 5.0, ContaTipo.CORRENTE, joao.getId()));
        log.info("Seed de demonstração criado: Maria Consumidora (saldo 1000.00) e João Sem Saldo (saldo 5.00)");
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
