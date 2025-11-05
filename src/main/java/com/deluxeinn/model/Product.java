package com.deluxeinn.model;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name="product")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Product {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable=false)
  private String name;

  @Column(nullable=false)
  private Double price;

  @Column(nullable=false)
  private Boolean active = true;

  @PrePersist
  public void prePersist() {
    if (active == null) active = true;
  }
}
