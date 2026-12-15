package bank.pagadorPSP.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import bank.pagadorPSP.model.ChavePix;

public interface ChavePixRepository extends JpaRepository<ChavePix, UUID> {

    boolean existsByValor(String valor);

    boolean existsByContaId(UUID contaId);
}
