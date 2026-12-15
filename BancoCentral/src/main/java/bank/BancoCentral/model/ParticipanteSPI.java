package bank.BancoCentral.model;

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

/** Instituição participante do SPI, identificada pelo código ISPB. */
@Entity
@Getter
@Setter
public class ParticipanteSPI {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 250)
    private String nome;

    @Column(nullable = false, unique = true, length = 25)
    private String codigoISPB;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ParticipanteTipo tipo;

    /** Saldo da Conta Reservas do participante no BancoCentral. */
    @Column(nullable = false)
    private Double saldoContaRes;

    @Column(nullable = false)
    private boolean ativo;
}
