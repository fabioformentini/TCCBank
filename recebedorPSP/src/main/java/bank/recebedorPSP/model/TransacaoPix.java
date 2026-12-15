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
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

/** Transação recebida, criada quando o webhook chega ("Registrar Transação", Figura 3). */
@Entity
@Getter
@Setter
public class TransacaoPix {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 250)
    private String txid;

    @Column(nullable = false)
    private Double valor;

    @Column(nullable = false, length = 250)
    private String chaveDestino;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusPix status;

    @Column(nullable = false)
    private LocalDateTime dataCriacao;

    private LocalDateTime dataConclusao;

    /** Conta do lojista que recebeu o crédito. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "conta_recebedora_id")
    private Conta contaRecebedora;
}
