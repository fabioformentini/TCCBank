package bank.BancoCentral.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import bank.BancoCentral.model.MensagemSPI;
import bank.BancoCentral.model.MensagemTipo;
import bank.BancoCentral.model.StatusSPI;
import bank.BancoCentral.model.TransacaoLiquidacao;
import bank.BancoCentral.repository.MensagemSPIRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MensagemService {

    private final MensagemSPIRepository mensagemSPIRepository;
    private final ObjectMapper objectMapper;

    public void registrar(MensagemTipo tipo, Object payload, StatusSPI statusEnvio, TransacaoLiquidacao transacao) {
        MensagemSPI mensagem = new MensagemSPI();
        mensagem.setTipo(tipo);
        mensagem.setPayload(paraJson(payload));
        mensagem.setDataEnvio(LocalDateTime.now());
        mensagem.setStatusEnvio(statusEnvio);
        mensagem.setTransacao(transacao);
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
