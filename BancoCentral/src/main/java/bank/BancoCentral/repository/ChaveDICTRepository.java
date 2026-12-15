package bank.BancoCentral.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import bank.BancoCentral.model.ChaveDICT;

public interface ChaveDICTRepository extends JpaRepository<ChaveDICT, UUID> {

    Optional<ChaveDICT> findByValor(String valor);

    boolean existsByValor(String valor);

    boolean existsByIspb(String ispb);
}
