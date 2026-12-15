package bank.recebedorPSP.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import bank.recebedorPSP.model.AuditoriaLog;

public interface AuditoriaLogRepository extends JpaRepository<AuditoriaLog, UUID> {

    List<AuditoriaLog> findTop200ByOrderByDataDesc();
}
