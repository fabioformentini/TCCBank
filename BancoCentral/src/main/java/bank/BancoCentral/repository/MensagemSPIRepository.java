package bank.BancoCentral.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import bank.BancoCentral.model.MensagemSPI;

public interface MensagemSPIRepository extends JpaRepository<MensagemSPI, UUID> {

    List<MensagemSPI> findTop200ByOrderByDataEnvioDesc();
}
