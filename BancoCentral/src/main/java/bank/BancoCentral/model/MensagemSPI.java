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
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

/** Mensagem do SPI gerada por uma transação de liquidação. */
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

    /** Uma TransacaoLiquidacao gera 0..N mensagens (opcional). */
    @ManyToOne
    @JoinColumn(name = "transacao_id")
    private TransacaoLiquidacao transacao;
}
