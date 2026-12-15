package bank.recebedorPSP.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import bank.recebedorPSP.model.ChavePix;

public interface ChavePixRepository extends JpaRepository<ChavePix, UUID> {

    Optional<ChavePix> findByValor(String valor);

    boolean existsByValor(String valor);

    boolean existsByContaId(UUID contaId);
}
