package com.deluxeinn.controller;

import com.deluxeinn.repo.VisitRepository;
import com.deluxeinn.model.Visit;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.*;
import java.util.*;

@Controller
public class HomeController {
  private final VisitRepository visitRepo;
  public HomeController(VisitRepository v) { this.visitRepo = v; }

  @GetMapping("/")
  public String home(Model model, @RequestParam(value="roomNumber", required=false) Integer prefRoomNumber) {
    LocalDate today = LocalDate.now();
    LocalDateTime start = today.atStartOfDay();
    LocalDateTime end   = today.plusDays(1).atStartOfDay();

    List<Visit> todayVisits = visitRepo.findByCheckInBetween(start, end);
    model.addAttribute("todayVisits", todayVisits);
    if (prefRoomNumber != null) model.addAttribute("prefRoomNumber", prefRoomNumber);

    return "home";
  }

//  @GetMapping("/")
//  public  String home(
//          @RequestParam(name = "roomNumber", required = false) Integer roomNumber,
//          Model model) {
//    LocalDate today = LocalDate.now();
//    LocalDateTime start = today.atStartOfDay();
//    LocalDateTime end = today.plusDays(1).atStartOfDay();
//    List<Visit> list = visitRepo.findByCheckInBetween(start, end);
//    double base = list.stream().mapToDouble(v -> Optional.ofNullable(v.getBaseAmount()).orElse(0.0)).sum();
//    double extras = list.stream().mapToDouble(v -> Optional.ofNullable(v.getExtrasTotal()).orElse(0.0)).sum();
//    model.addAttribute("todayVisits", list);
//    model.addAttribute("base", base);
//    model.addAttribute("extras", extras);
//    model.addAttribute("total", base + extras);
//
//    model.addAttribute("prefRoomNumber", roomNumber); // puede venir null
//    return "home";
//  }
}
