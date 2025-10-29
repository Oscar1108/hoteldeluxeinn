package com.deluxeinn.model;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name="room")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Room {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable=false, unique=true)
  private Integer number;

  private String name;
  @Column(nullable=false)
  private String status = "Libre"; // Libre / Ocupada
  @Column(nullable=false)
  private Double rate = 0.0;
}
