package bank.BancoCentral.model;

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

/** Chave registrada no Diretório de Identificadores de Contas Transacionais. */
@Entity
@Getter
@Setter
public class ChaveDICT {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ChaveTipo tipo;

    @Column(nullable = false, unique = true, length = 250)
    private String valor;

    @Column(nullable = false, length = 250)
    private String contaBanco;

    @Column(nullable = false, length = 250)
    private String agencia;

    /** ISPB do PSP dono da conta (texto simples, sem chave estrangeira). */
    @Column(nullable = false, length = 250)
    private String ispb;

    @Column(nullable = false)
    private boolean ativa;

    @Column(nullable = false)
    private LocalDateTime dataCriacao;
}
