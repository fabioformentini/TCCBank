package bank.recebedorPSP.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import bank.recebedorPSP.model.AuditoriaLog;
import bank.recebedorPSP.model.MensagemSPI;
import bank.recebedorPSP.service.AuditoriaService;
import bank.recebedorPSP.service.MensagemService;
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
