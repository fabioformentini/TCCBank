package bank.recebedorPSP.model;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;

/** Registro de cada mensagem trocada com outro participante do arranjo. */
@Entity
@Getter
@Setter
public class MensagemSPI {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MensagemTipo tipo;

    /** JSON da mensagem. */
    @Column(columnDefinition = "text")
    private String payload;

    @Column(nullable = false)
    private LocalDateTime dataEnvio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusSPI statusEnvio;

    /** Id da transação relacionada (UUID simples, sem chave estrangeira). */
    private UUID transacaoId;
}
