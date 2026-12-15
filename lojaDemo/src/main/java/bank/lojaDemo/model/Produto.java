package bank.lojaDemo.model;

import java.util.List;

/** Produtos fixos da vitrine (sem cadastro). imagem é um emoji. */
public record Produto(int id, String nome, Double preco, String imagem) {

    public static final List<Produto> CATALOGO = List.of(
            new Produto(1, "Caneca TCCBank", 29.90, "☕"),
            new Produto(2, "Camiseta Pix", 49.90, "👕"),
            new Produto(3, "Livro de Spring Boot", 89.90, "📘"));
}
