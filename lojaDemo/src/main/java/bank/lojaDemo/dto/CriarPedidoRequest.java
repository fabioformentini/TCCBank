package bank.lojaDemo.dto;

import jakarta.validation.constraints.NotNull;

public record CriarPedidoRequest(@NotNull(message = "é obrigatório") Integer produtoId) {
}
