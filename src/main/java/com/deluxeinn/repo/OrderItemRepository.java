package com.deluxeinn.repo;

import com.deluxeinn.model.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
  List<OrderItem> findByVisitId(Long visitId);
  List<OrderItem> findByVisitIdIn(Collection<Long> visitIds);

  // ← nuevo: para validar borrado seguro
  long countByProductId(Long productId);
}
