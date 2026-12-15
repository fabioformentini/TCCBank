package bank.BancoCentral.model;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;

/** Trilha de auditoria das operações do BancoCentral. */
@Entity
@Getter
@Setter
public class AuditoriaDICT {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 250)
    private String evento;

    @Column(length = 250)
    private String detalhe;

    @Column(nullable = false)
    private LocalDateTime data;

    /** Id do registro relacionado (UUID simples, sem chave estrangeira). */
    private UUID referenciaID;
}
