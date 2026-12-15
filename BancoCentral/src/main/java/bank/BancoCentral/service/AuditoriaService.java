package bank.BancoCentral.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import bank.BancoCentral.model.AuditoriaDICT;
import bank.BancoCentral.repository.AuditoriaDICTRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final AuditoriaDICTRepository auditoriaDICTRepository;

    public void registrar(String evento, String detalhe, UUID referenciaID) {
        AuditoriaDICT registro = new AuditoriaDICT();
        registro.setEvento(evento);
        registro.setDetalhe(detalhe != null && detalhe.length() > 250 ? detalhe.substring(0, 250) : detalhe);
        registro.setData(LocalDateTime.now());
        registro.setReferenciaID(referenciaID);
        auditoriaDICTRepository.save(registro);
        log.info("[AUDITORIA] {} - {}", evento, detalhe);
    }

    public List<AuditoriaDICT> listar() {
        return auditoriaDICTRepository.findTop200ByOrderByDataDesc();
    }
}
