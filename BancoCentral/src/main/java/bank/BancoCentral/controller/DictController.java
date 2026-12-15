package bank.BancoCentral.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import bank.BancoCentral.dto.ChaveDICTRequest;
import bank.BancoCentral.model.ChaveDICT;
import bank.BancoCentral.service.DictService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/dict/chaves")
@RequiredArgsConstructor
public class DictController {

    private final DictService dictService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChaveDICT registrar(@Valid @RequestBody ChaveDICTRequest dados) {
        return dictService.registrar(dados);
    }

    @GetMapping
    public List<ChaveDICT> listar() {
        return dictService.listar();
    }

    @GetMapping("/{valor}")
    public ChaveDICT consultar(@PathVariable String valor) {
        return dictService.consultar(valor);
    }

    @DeleteMapping("/{valor}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable String valor) {
        dictService.remover(valor);
    }
}
