package com.deluxeinn.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "room_change")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Visit visit;

    @ManyToOne(optional = false)
    @JoinColumn(name = "old_room_id")
    private Room oldRoom;

    @ManyToOne(optional = false)
    @JoinColumn(name = "new_room_id")
    private Room newRoom;

    @Column(nullable = false)
    private LocalDateTime changedAt;
}
