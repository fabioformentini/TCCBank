package bank.recebedorPSP.model;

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

@Entity
@Getter
@Setter
public class ChavePix {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ChavePixTipo tipo;

    @Column(nullable = false, unique = true, length = 250)
    private String valor;

    @Column(nullable = false)
    private boolean ativa;

    /** Uma Conta possui 0..N Chaves Pix. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "conta_id")
    private Conta conta;
}
