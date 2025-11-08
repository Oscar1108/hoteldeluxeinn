package com.deluxeinn.repo;

import com.deluxeinn.model.RoomChange;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomChangeRepository extends JpaRepository<RoomChange, Long> {
    List<RoomChange> findByVisitIdOrderByChangedAtAsc(Long visitId);
}
