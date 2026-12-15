package bank.BancoCentral.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import bank.BancoCentral.dto.ChaveDICTRequest;
import bank.BancoCentral.model.ChaveDICT;
import bank.BancoCentral.model.ParticipanteSPI;
import bank.BancoCentral.repository.ChaveDICTRepository;
import bank.BancoCentral.repository.ParticipanteSPIRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Diretório de Identificadores de Contas Transacionais (DICT). */
@Slf4j
@Service
@RequiredArgsConstructor
public class DictService {

    private final ChaveDICTRepository chaveDICTRepository;
    private final ParticipanteSPIRepository participanteSPIRepository;
    private final AuditoriaService auditoriaService;

    public ChaveDICT registrar(ChaveDICTRequest dados) {
        log.info("[SPI] PSP {} -> BancoCentral POST /dict/chaves chave={}", dados.ispb(), dados.valor());
        if (chaveDICTRepository.existsByValor(dados.valor())) {
            auditoriaService.registrar("DICT_REGISTRO_RECUSADO", "Chave " + dados.valor() + " já registrada", null);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chave " + dados.valor() + " já registrada no DICT");
        }
        ParticipanteSPI participante = participanteSPIRepository.findByCodigoISPB(dados.ispb()).orElse(null);
        if (participante == null || !participante.isAtivo()) {
            auditoriaService.registrar("DICT_REGISTRO_RECUSADO", "ISPB " + dados.ispb() + " não é participante ativo", null);
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "ISPB " + dados.ispb() + " não é participante ativo do SPI");
        }
        ChaveDICT chave = new ChaveDICT();
        chave.setTipo(dados.tipo());
        chave.setValor(dados.valor());
        chave.setContaBanco(dados.contaBanco());
        chave.setAgencia(dados.agencia());
        chave.setIspb(dados.ispb());
        chave.setAtiva(true);
        chave.setDataCriacao(LocalDateTime.now());
        chave = chaveDICTRepository.save(chave);
        auditoriaService.registrar("DICT_CHAVE_REGISTRADA",
                "Chave " + chave.getValor() + " (" + chave.getTipo() + ") do ISPB " + chave.getIspb(), chave.getId());
        return chave;
    }

    public List<ChaveDICT> listar() {
        return chaveDICTRepository.findAll(Sort.by(Sort.Direction.DESC, "dataCriacao"));
    }

    public ChaveDICT consultar(String valor) {
        ChaveDICT chave = chaveDICTRepository.findByValor(valor).orElse(null);
        if (chave == null) {
            auditoriaService.registrar("DICT_CONSULTA", "Chave " + valor + " não encontrada", null);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Chave " + valor + " não encontrada no DICT");
        }
        auditoriaService.registrar("DICT_CONSULTA", "Chave " + valor + " pertence ao ISPB " + chave.getIspb(), chave.getId());
        return chave;
    }

    public void remover(String valor) {
        log.info("[SPI] PSP -> BancoCentral DELETE /dict/chaves/{}", valor);
        ChaveDICT chave = chaveDICTRepository.findByValor(valor).orElse(null);
        if (chave == null) {
            auditoriaService.registrar("DICT_REMOCAO_RECUSADA", "Chave " + valor + " não encontrada", null);
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Chave " + valor + " não encontrada no DICT");
        }
        chaveDICTRepository.delete(chave);
        auditoriaService.registrar("DICT_CHAVE_REMOVIDA", "Chave " + valor + " do ISPB " + chave.getIspb(), chave.getId());
    }
}
