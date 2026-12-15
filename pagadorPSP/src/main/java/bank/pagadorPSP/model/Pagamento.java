package bank.pagadorPSP.model;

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

/** Ordem de pagamento iniciada pelo consumidor a partir do txid. */
@Entity
@Getter
@Setter
public class Pagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 250)
    private String txid;

    @Column(nullable = false)
    private Double valor;

    @Column(length = 250)
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusPix status;

    @Column(length = 250)
    private String chaveDestino;

    /** Conta pagadora (nula quando o consumidor recusa sem escolher conta). */
    @ManyToOne
    @JoinColumn(name = "conta_id")
    private Conta conta;
}
