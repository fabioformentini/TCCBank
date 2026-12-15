package bank.recebedorPSP.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import bank.recebedorPSP.model.CobrancaPix;
import bank.recebedorPSP.model.StatusPix;
import jakarta.persistence.LockModeType;

public interface CobrancaPixRepository extends JpaRepository<CobrancaPix, UUID> {

    Optional<CobrancaPix> findByTxid(String txid);

    /** Busca com bloqueio da linha: evita que dois webhooks iguais creditem duas vezes. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CobrancaPix c where c.txid = :txid")
    Optional<CobrancaPix> findByTxidParaAtualizar(String txid);

    List<CobrancaPix> findAllByOrderByDataCriacaoDesc();

    List<CobrancaPix> findByStatusAndExpiracaoBefore(StatusPix status, LocalDateTime limite);

    boolean existsByChavePixId(UUID chavePixId);
}
