package bank.pagadorPSP.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import bank.pagadorPSP.model.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, UUID> {

    boolean existsByRegistro(String registro);
}
