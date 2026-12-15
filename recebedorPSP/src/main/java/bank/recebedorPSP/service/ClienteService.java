package bank.recebedorPSP.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import bank.recebedorPSP.dto.ClienteRequest;
import bank.recebedorPSP.model.Cliente;
import bank.recebedorPSP.repository.ClienteRepository;
import bank.recebedorPSP.repository.ContaRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final ContaRepository contaRepository;
    private final AuditoriaService auditoriaService;

    public List<Cliente> listar() {
        return clienteRepository.findAll(Sort.by("nome"));
    }

    public Cliente buscar(UUID id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado"));
    }

    public Cliente criar(ClienteRequest dados) {
        if (clienteRepository.existsByRegistro(dados.registro())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe cliente com o registro " + dados.registro());
        }
        Cliente cliente = new Cliente();
        preencher(cliente, dados);
        cliente = clienteRepository.save(cliente);
        auditoriaService.registrar("CLIENTE_CRIADO", "Cliente " + cliente.getNome() + " cadastrado", cliente.getId());
        return cliente;
    }

    public Cliente atualizar(UUID id, ClienteRequest dados) {
        Cliente cliente = buscar(id);
        if (!cliente.getRegistro().equals(dados.registro()) && clienteRepository.existsByRegistro(dados.registro())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe cliente com o registro " + dados.registro());
        }
        preencher(cliente, dados);
        cliente = clienteRepository.save(cliente);
        auditoriaService.registrar("CLIENTE_ALTERADO", "Cliente " + cliente.getNome() + " alterado", cliente.getId());
        return cliente;
    }

    public void excluir(UUID id) {
        Cliente cliente = buscar(id);
        if (contaRepository.existsByClienteId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O cliente possui contas. Exclua as contas antes.");
        }
        clienteRepository.delete(cliente);
        auditoriaService.registrar("CLIENTE_EXCLUIDO", "Cliente " + cliente.getNome() + " excluído", cliente.getId());
    }

    private void preencher(Cliente cliente, ClienteRequest dados) {
        cliente.setNome(dados.nome());
        cliente.setRegistro(dados.registro());
        cliente.setEmail(dados.email());
        cliente.setTelefone(dados.telefone());
    }
}
