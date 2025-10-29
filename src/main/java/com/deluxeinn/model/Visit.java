package com.deluxeinn.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.*;

@Entity
@Table(name = "visit")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Visit {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "room_id")
    private Room room;

    @Column(name = "check_in", nullable = false)
    private LocalDateTime checkIn;

    @Column(name = "check_out")
    private LocalDateTime checkOut;

    // Visit.java
    @Enumerated(EnumType.STRING)
    @Column(name = "modality", nullable = false, columnDefinition = "modality_enum")
    private Modality modality;


    @Column(name = "base_amount")
    private Double baseAmount;

    @Column(name = "extras_total")
    private Double extrasTotal;

    @Column(name = "total_amount")
    private Double totalAmount;
}
