package bank.pagadorPSP.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import bank.pagadorPSP.dto.ContaRequest;
import bank.pagadorPSP.model.Conta;
import bank.pagadorPSP.repository.ChavePixRepository;
import bank.pagadorPSP.repository.ContaRepository;
import bank.pagadorPSP.repository.PagamentoRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ContaService {

    private final ContaRepository contaRepository;
    private final ChavePixRepository chavePixRepository;
    private final PagamentoRepository pagamentoRepository;
    private final ClienteService clienteService;
    private final AuditoriaService auditoriaService;

    public List<Conta> listar() {
        return contaRepository.findAll(Sort.by("numero"));
    }

    public Conta buscar(UUID id) {
        return contaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conta não encontrada"));
    }

    public Conta criar(ContaRequest dados) {
        Conta conta = new Conta();
        preencher(conta, dados);
        conta = contaRepository.save(conta);
        auditoriaService.registrar("CONTA_CRIADA",
                "Conta " + conta.getAgencia() + "/" + conta.getNumero() + " de " + conta.getCliente().getNome(), conta.getId());
        return conta;
    }

    public Conta atualizar(UUID id, ContaRequest dados) {
        Conta conta = buscar(id);
        boolean mudouDadosDoDict = !conta.getNumero().equals(dados.numero()) || !conta.getAgencia().equals(dados.agencia());
        if (mudouDadosDoDict && chavePixRepository.existsByContaId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A conta possui chaves Pix registradas no DICT. Exclua as chaves antes de alterar número ou agência.");
        }
        preencher(conta, dados);
        conta = contaRepository.save(conta);
        auditoriaService.registrar("CONTA_ALTERADA", "Conta " + conta.getAgencia() + "/" + conta.getNumero() + " alterada", conta.getId());
        return conta;
    }

    public void excluir(UUID id) {
        Conta conta = buscar(id);
        if (chavePixRepository.existsByContaId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A conta possui chaves Pix. Exclua as chaves antes.");
        }
        if (pagamentoRepository.existsByContaId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A conta possui pagamentos e não pode ser excluída.");
        }
        contaRepository.delete(conta);
        auditoriaService.registrar("CONTA_EXCLUIDA", "Conta " + conta.getAgencia() + "/" + conta.getNumero() + " excluída", conta.getId());
    }

    /** Débito do valor pago, depois da liquidação no BancoCentral. */
    @Transactional
    public void debitar(UUID contaId, Double valor) {
        Conta conta = buscar(contaId);
        conta.setSaldo(conta.getSaldo() - valor);
        contaRepository.save(conta);
    }

    private void preencher(Conta conta, ContaRequest dados) {
        conta.setNumero(dados.numero());
        conta.setAgencia(dados.agencia());
        conta.setSaldo(dados.saldo());
        conta.setTipo(dados.tipo());
        conta.setCliente(clienteService.buscar(dados.clienteId()));
    }
}
