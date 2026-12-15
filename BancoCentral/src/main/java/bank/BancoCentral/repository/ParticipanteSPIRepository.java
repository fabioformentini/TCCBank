package bank.BancoCentral.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import bank.BancoCentral.model.ParticipanteSPI;

public interface ParticipanteSPIRepository extends JpaRepository<ParticipanteSPI, UUID> {

    Optional<ParticipanteSPI> findByCodigoISPB(String codigoISPB);

    boolean existsByCodigoISPB(String codigoISPB);

    /** Soma (ou subtrai, com valor negativo) no saldo da Conta Reservas em um único UPDATE. */
    @Modifying
    @Query("update ParticipanteSPI p set p.saldoContaRes = p.saldoContaRes + :valor where p.id = :id")
    void ajustarSaldoContaRes(UUID id, Double valor);
}
