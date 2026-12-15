package bank.BancoCentral.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import bank.BancoCentral.model.AuditoriaDICT;
import bank.BancoCentral.model.MensagemSPI;
import bank.BancoCentral.service.AuditoriaService;
import bank.BancoCentral.service.MensagemService;
import lombok.RequiredArgsConstructor;

/** Listagens somente leitura (mais recentes primeiro). */
@RestController
@RequiredArgsConstructor
public class RegistroController {

    private final AuditoriaService auditoriaService;
    private final MensagemService mensagemService;

    @GetMapping("/mensagens")
    public List<MensagemSPI> mensagens() {
        return mensagemService.listar();
    }

    @GetMapping("/auditoria")
    public List<AuditoriaDICT> auditoria() {
        return auditoriaService.listar();
    }
}
