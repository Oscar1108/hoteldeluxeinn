// RoomController.java
package com.deluxeinn.controller;

import com.deluxeinn.model.Room;
import com.deluxeinn.model.Visit;
import com.deluxeinn.repo.RoomRepository;
import com.deluxeinn.repo.VisitRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/rooms")
public class RoomController {

    private final RoomRepository roomRepo;
    private final VisitRepository visitRepo;

    public RoomController(RoomRepository roomRepo, VisitRepository visitRepo) {
        this.roomRepo = roomRepo;
        this.visitRepo = visitRepo;
    }

    @GetMapping
    public String grid(Model model) {
        List<Room> rooms = roomRepo.findAll()
                .stream()
                .sorted(Comparator.comparing(Room::getNumber))
                .collect(Collectors.toList());

        // map roomId -> activeVisitId (si está ocupada) o null (si está libre)
        Map<Long, Long> activeVisitByRoom = new HashMap<>();
        for (Room r : rooms) {
            visitRepo.findFirstByRoomIdAndCheckOutIsNull(r.getId())
                    .ifPresentOrElse(v -> activeVisitByRoom.put(r.getId(), v.getId()),
                            () -> activeVisitByRoom.put(r.getId(), null));
        }

        model.addAttribute("rooms", rooms);
        model.addAttribute("activeVisitByRoom", activeVisitByRoom);
        return "rooms/grid";
    }
}
