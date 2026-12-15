package bank.pagadorPSP.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import bank.pagadorPSP.model.AuditoriaLog;
import bank.pagadorPSP.model.MensagemSPI;
import bank.pagadorPSP.service.AuditoriaService;
import bank.pagadorPSP.service.MensagemService;
import lombok.RequiredArgsConstructor;

/** Listagens somente leitura das mensagens SPI e da auditoria (mais recentes primeiro). */
@RestController
@RequiredArgsConstructor
public class RegistroController {

    private final MensagemService mensagemService;
    private final AuditoriaService auditoriaService;

    @GetMapping("/mensagens")
    public List<MensagemSPI> mensagens() {
        return mensagemService.listar();
    }

    @GetMapping("/auditoria")
    public List<AuditoriaLog> auditoria() {
        return auditoriaService.listar();
    }
}
