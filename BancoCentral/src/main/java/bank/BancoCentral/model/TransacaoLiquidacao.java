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

/**
 * Operação entre o participante pagador e o participante recebedor.
 * O BancoCentral não conhece dados comerciais da venda (descrição, produto).
 */
@Entity
@Getter
@Setter
public class TransacaoLiquidacao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 250)
    private String txid;

    @Column(nullable = false)
    private Double valor;

    /** Participante pagador: nulo até a liquidação. */
    @ManyToOne
    @JoinColumn(name = "pagador_ispb_id")
    private ParticipanteSPI pagadorISPB;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recebedor_ispb_id")
    private ParticipanteSPI recebedorISPB;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusSPI status;

    @Column(nullable = false)
    private LocalDateTime dataCriacao;

    private LocalDateTime dataLiquidacao;
}
