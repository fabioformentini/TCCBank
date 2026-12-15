package bank.recebedorPSP.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import bank.recebedorPSP.dto.CobrancaRequest;
import bank.recebedorPSP.dto.CobrancaResponse;
import bank.recebedorPSP.service.CobrancaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/cobrancas")
@RequiredArgsConstructor
public class CobrancaController {

    private final CobrancaService cobrancaService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CobrancaResponse criar(@Valid @RequestBody CobrancaRequest dados) {
        return cobrancaService.criar(dados);
    }

    @GetMapping
    public List<CobrancaResponse> listar() {
        return cobrancaService.listar();
    }

    @GetMapping("/{txid}")
    public CobrancaResponse consultar(@PathVariable String txid) {
        return cobrancaService.consultar(txid);
    }

    @GetMapping(value = "/{txid}/qrcode", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] qrCode(@PathVariable String txid) {
        return cobrancaService.gerarQrCode(txid);
    }
}
