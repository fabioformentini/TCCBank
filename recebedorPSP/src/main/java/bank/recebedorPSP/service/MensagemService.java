package bank.recebedorPSP.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import bank.recebedorPSP.model.MensagemSPI;
import bank.recebedorPSP.model.MensagemTipo;
import bank.recebedorPSP.model.StatusSPI;
import bank.recebedorPSP.repository.MensagemSPIRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MensagemService {

    private final MensagemSPIRepository mensagemSPIRepository;
    private final ObjectMapper objectMapper;

    /** Grava a mensagem trocada com outro participante, com o payload em JSON. */
    public void registrar(MensagemTipo tipo, Object payload, StatusSPI statusEnvio, UUID transacaoId) {
        MensagemSPI mensagem = new MensagemSPI();
        mensagem.setTipo(tipo);
        mensagem.setPayload(paraJson(payload));
        mensagem.setDataEnvio(LocalDateTime.now());
        mensagem.setStatusEnvio(statusEnvio);
        mensagem.setTransacaoId(transacaoId);
        mensagemSPIRepository.save(mensagem);
    }

    public List<MensagemSPI> listar() {
        return mensagemSPIRepository.findTop200ByOrderByDataEnvioDesc();
    }

    private String paraJson(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Não foi possível converter a mensagem para JSON", e);
        }
    }
}
