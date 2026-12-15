package bank.BancoCentral.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import bank.BancoCentral.model.TransacaoLiquidacao;
import jakarta.persistence.LockModeType;

public interface TransacaoLiquidacaoRepository extends JpaRepository<TransacaoLiquidacao, UUID> {

    Optional<TransacaoLiquidacao> findByTxid(String txid);

    /** Busca com bloqueio da linha: impede liquidar ou rejeitar a mesma transação duas vezes. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TransacaoLiquidacao t where t.txid = :txid")
    Optional<TransacaoLiquidacao> findByTxidParaAtualizar(String txid);

    boolean existsByTxid(String txid);

    List<TransacaoLiquidacao> findAllByOrderByDataCriacaoDesc();

    boolean existsByPagadorISPBIdOrRecebedorISPBId(UUID pagadorId, UUID recebedorId);
}
