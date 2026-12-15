package bank.recebedorPSP.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import bank.recebedorPSP.dto.ChavePixRequest;
import bank.recebedorPSP.model.ChavePix;
import bank.recebedorPSP.service.ChavePixService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/chaves")
@RequiredArgsConstructor
public class ChavePixController {

    private final ChavePixService chavePixService;

    @GetMapping
    public List<ChavePix> listar() {
        return chavePixService.listar();
    }

    @GetMapping("/{id}")
    public ChavePix buscar(@PathVariable UUID id) {
        return chavePixService.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChavePix criar(@Valid @RequestBody ChavePixRequest dados) {
        return chavePixService.criar(dados);
    }

    @PutMapping("/{id}")
    public ChavePix atualizar(@PathVariable UUID id, @Valid @RequestBody ChavePixRequest dados) {
        return chavePixService.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable UUID id) {
        chavePixService.excluir(id);
    }
}
