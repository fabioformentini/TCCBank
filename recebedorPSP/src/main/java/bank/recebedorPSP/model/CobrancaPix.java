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

/** Cobrança Pix emitida para a loja ("Criar Cobrança Pix", Figura 3). */
@Entity
@Getter
@Setter
public class CobrancaPix {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Identificador da transação: 32 caracteres alfanuméricos. */
    @Column(nullable = false, unique = true, length = 250)
    private String txid;

    @Column(nullable = false)
    private Double valor;

    @Column(length = 250)
    private String descricao;

    /** Valor da chave Pix do lojista. */
    @Column(nullable = false, length = 250)
    private String chaveDestino;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusPix status;

    @Column(nullable = false)
    private LocalDateTime expiracao;

    @Column(nullable = false)
    private LocalDateTime dataCriacao;

    /** Uma ChavePix recebe 0..N cobranças. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "chave_pix_id")
    private ChavePix chavePix;
}
