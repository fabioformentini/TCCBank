package bank.recebedorPSP.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import bank.recebedorPSP.model.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, UUID> {

    boolean existsByRegistro(String registro);
}
