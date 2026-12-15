package bank.recebedorPSP.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import bank.recebedorPSP.model.AuditoriaLog;
import bank.recebedorPSP.repository.AuditoriaLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final AuditoriaLogRepository auditoriaLogRepository;

    public void registrar(String evento, String detalhe, UUID referenciaId) {
        AuditoriaLog registro = new AuditoriaLog();
        registro.setEvento(evento);
        registro.setDetalhe(detalhe != null && detalhe.length() > 250 ? detalhe.substring(0, 250) : detalhe);
        registro.setData(LocalDateTime.now());
        registro.setReferenciaId(referenciaId);
        auditoriaLogRepository.save(registro);
        log.info("[AUDITORIA] {} - {}", evento, detalhe);
    }

    public List<AuditoriaLog> listar() {
        return auditoriaLogRepository.findTop200ByOrderByDataDesc();
    }
}
