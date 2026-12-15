package bank.BancoCentral.controller;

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

import bank.BancoCentral.dto.ParticipanteRequest;
import bank.BancoCentral.model.ParticipanteSPI;
import bank.BancoCentral.service.ParticipanteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/participantes")
@RequiredArgsConstructor
public class ParticipanteController {

    private final ParticipanteService participanteService;

    @GetMapping
    public List<ParticipanteSPI> listar() {
        return participanteService.listar();
    }

    @GetMapping("/{id}")
    public ParticipanteSPI buscar(@PathVariable UUID id) {
        return participanteService.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ParticipanteSPI criar(@Valid @RequestBody ParticipanteRequest dados) {
        return participanteService.criar(dados);
    }

    @PutMapping("/{id}")
    public ParticipanteSPI atualizar(@PathVariable UUID id, @Valid @RequestBody ParticipanteRequest dados) {
        return participanteService.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable UUID id) {
        participanteService.excluir(id);
    }
}
