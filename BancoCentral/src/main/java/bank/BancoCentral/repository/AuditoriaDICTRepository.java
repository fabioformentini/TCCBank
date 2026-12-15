package bank.BancoCentral.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import bank.BancoCentral.model.AuditoriaDICT;

public interface AuditoriaDICTRepository extends JpaRepository<AuditoriaDICT, UUID> {

    List<AuditoriaDICT> findTop200ByOrderByDataDesc();
}
