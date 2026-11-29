package bg.tuvarna.mechtech.repository;

import bg.tuvarna.mechtech.model.OrderPart;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderPartRepository extends JpaRepository<OrderPart, Long> {
}
