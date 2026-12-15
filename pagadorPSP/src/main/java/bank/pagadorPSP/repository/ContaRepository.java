package bank.pagadorPSP.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import bank.pagadorPSP.model.Conta;

public interface ContaRepository extends JpaRepository<Conta, UUID> {

    boolean existsByClienteId(UUID clienteId);
}
