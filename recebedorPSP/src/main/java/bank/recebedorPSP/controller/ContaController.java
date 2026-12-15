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

import bank.recebedorPSP.dto.ContaRequest;
import bank.recebedorPSP.model.Conta;
import bank.recebedorPSP.service.ContaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/contas")
@RequiredArgsConstructor
public class ContaController {

    private final ContaService contaService;

    @GetMapping
    public List<Conta> listar() {
        return contaService.listar();
    }

    @GetMapping("/{id}")
    public Conta buscar(@PathVariable UUID id) {
        return contaService.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Conta criar(@Valid @RequestBody ContaRequest dados) {
        return contaService.criar(dados);
    }

    @PutMapping("/{id}")
    public Conta atualizar(@PathVariable UUID id, @Valid @RequestBody ContaRequest dados) {
        return contaService.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable UUID id) {
        contaService.excluir(id);
    }
}
