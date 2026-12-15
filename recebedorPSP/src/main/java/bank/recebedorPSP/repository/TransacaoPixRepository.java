package bank.recebedorPSP.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import bank.recebedorPSP.model.TransacaoPix;

public interface TransacaoPixRepository extends JpaRepository<TransacaoPix, UUID> {

    List<TransacaoPix> findAllByOrderByDataCriacaoDesc();

    boolean existsByContaRecebedoraId(UUID contaId);
}
