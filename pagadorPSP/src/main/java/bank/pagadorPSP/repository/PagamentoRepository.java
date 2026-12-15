package bank.pagadorPSP.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import bank.pagadorPSP.model.Pagamento;

public interface PagamentoRepository extends JpaRepository<Pagamento, UUID> {

    boolean existsByContaId(UUID contaId);
}
