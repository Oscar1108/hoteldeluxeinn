package com.deluxeinn.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import com.deluxeinn.model.Visit;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VisitRepository extends JpaRepository<Visit, Long> {
  List<Visit> findByCheckInBetween(LocalDateTime start, LocalDateTime end);

  // ¿existe una visita sin check-out para la habitación?
  boolean existsByRoomIdAndCheckOutIsNull(Long roomId);

  // si te resulta útil abrir la activa:
  Optional<Visit> findFirstByRoomIdAndCheckOutIsNull(Long roomId);


}
