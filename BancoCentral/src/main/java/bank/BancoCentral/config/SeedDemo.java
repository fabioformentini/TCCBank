package bank.BancoCentral.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import bank.BancoCentral.dto.ParticipanteRequest;
import bank.BancoCentral.model.ParticipanteTipo;
import bank.BancoCentral.repository.ParticipanteSPIRepository;
import bank.BancoCentral.service.ParticipanteService;
import lombok.RequiredArgsConstructor;

/** Cria os dois participantes do SPI (Seção 4), se ainda não existirem. */
@Component
@RequiredArgsConstructor
public class SeedDemo implements ApplicationRunner {

    private static final double SALDO_INICIAL_CONTA_RESERVAS = 1_000_000.0;

    private final ParticipanteSPIRepository participanteSPIRepository;
    private final ParticipanteService participanteService;

    @Value("${tccbank.seed-demo}")
    private boolean seedDemo;

    @Override
    public void run(ApplicationArguments args) {
        if (!seedDemo) {
            return;
        }
        criarSeNaoExistir("TCCBank Recebedor", "11111111");
        criarSeNaoExistir("TCCBank Pagador", "22222222");
    }

    private void criarSeNaoExistir(String nome, String codigoISPB) {
        if (!participanteSPIRepository.existsByCodigoISPB(codigoISPB)) {
            participanteService.criar(new ParticipanteRequest(
                    nome, codigoISPB, ParticipanteTipo.BANCO, SALDO_INICIAL_CONTA_RESERVAS, true));
        }
    }
}
