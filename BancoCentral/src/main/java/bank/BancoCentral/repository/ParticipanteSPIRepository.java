package bank.BancoCentral.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import bank.BancoCentral.model.ParticipanteSPI;

public interface ParticipanteSPIRepository extends JpaRepository<ParticipanteSPI, UUID> {

    Optional<ParticipanteSPI> findByCodigoISPB(String codigoISPB);

    boolean existsByCodigoISPB(String codigoISPB);
}
