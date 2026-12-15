package bank.pagadorPSP.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import bank.pagadorPSP.dto.PagarRequest;
import bank.pagadorPSP.model.Pagamento;
import bank.pagadorPSP.service.PagamentoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class PagamentoController {

    private final PagamentoService pagamentoService;

    @PostMapping("/pagar")
    public Map<String, String> pagar(@Valid @RequestBody PagarRequest pedido) {
        return pagamentoService.pagar(pedido);
    }

    @GetMapping("/pagamentos")
    public List<Pagamento> pagamentos() {
        return pagamentoService.listar();
    }
}
