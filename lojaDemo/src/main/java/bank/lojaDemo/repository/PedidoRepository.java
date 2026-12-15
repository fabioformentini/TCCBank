package bank.lojaDemo.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import bank.lojaDemo.model.Pedido;
import bank.lojaDemo.model.PedidoStatus;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    List<Pedido> findAllByOrderByIdDesc();

    List<Pedido> findByStatus(PedidoStatus status);
}
