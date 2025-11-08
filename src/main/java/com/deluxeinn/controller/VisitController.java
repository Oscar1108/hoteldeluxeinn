package com.deluxeinn.controller;

import com.deluxeinn.model.Modality;
import com.deluxeinn.model.OrderItem;
import com.deluxeinn.model.Product;
import com.deluxeinn.model.Room;
import com.deluxeinn.model.Visit;
import com.deluxeinn.repo.OrderItemRepository;
import com.deluxeinn.repo.ProductRepository;
import com.deluxeinn.repo.RoomRepository;
import com.deluxeinn.repo.VisitRepository;
import com.deluxeinn.service.VisitService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/visits")
public class VisitController {

  private final VisitRepository visitRepo;
  private final RoomRepository roomRepo;
  private final ProductRepository productRepo;
  private final OrderItemRepository orderRepo;
  private final VisitService visitService;

  public VisitController(VisitRepository visitRepo,
                         RoomRepository roomRepo,
                         ProductRepository productRepo,
                         OrderItemRepository orderRepo,
                         VisitService visitService) {
    this.visitRepo = visitRepo;
    this.roomRepo = roomRepo;
    this.productRepo = productRepo;
    this.orderRepo = orderRepo;
    this.visitService = visitService;
  }

  /** Historial */
  @GetMapping
  public String list(Model model) {
    model.addAttribute("visits", visitRepo.findAll());
    return "visits/list";
  }

  /** Detalle */
  @GetMapping("/{id}")
  public String detail(@PathVariable Long id, Model model) {
    Visit v = visitRepo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Visita no encontrada: " + id));

    // Solo productos activos
    List<Product> activeProducts = productRepo.findAll().stream()
            .filter(p -> Boolean.TRUE.equals(p.getActive()))
            .toList();

    // Habitaciones libres ordenadas (si usas cambio de habitación)
    var freeRooms = roomRepo.findAll().stream()
            .filter(r -> !r.getId().equals(v.getRoom().getId()))
            .filter(r -> !visitRepo.existsByRoomIdAndCheckOutIsNull(r.getId()))
            .sorted(Comparator.comparingInt(r -> r.getNumber()))
            .toList();

    model.addAttribute("visit", v);
    model.addAttribute("products", activeProducts);
    model.addAttribute("orders", orderRepo.findByVisitId(id));
    model.addAttribute("freeRooms", freeRooms);
    return "visits/detail";
  }

  /** Check-in: el valor del <select> se enlaza directo al enum */
  @PostMapping("/checkin")
  public String checkIn(@RequestParam int roomNumber,
                        @RequestParam(name = "modality") Modality modality,
                        RedirectAttributes ra) {

    Room room = roomRepo.findByNumber(roomNumber)
            .orElseThrow(() -> new IllegalArgumentException("Habitación no encontrada: " + roomNumber));

    Visit v = visitService.checkIn(room, modality);
    ra.addFlashAttribute("msg", "Visita #" + v.getId() + " creada (Modalidad: " + v.getModality() + ").");
    return "redirect:/visits/" + v.getId();
  }

  /** Agregar consumo a la visita */
  @PostMapping("/{id}/add")
  public String addOrder(@PathVariable Long id,
                         @RequestParam Long productId,
                         @RequestParam int qty,
                         RedirectAttributes ra) {

    Visit visit = visitRepo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Visita no encontrada: " + id));
    Product product = productRepo.findById(productId)
            .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + productId));

    if (!Boolean.TRUE.equals(product.getActive())) {
      ra.addFlashAttribute("msg", "El producto \"" + product.getName() + "\" está INACTIVO y no puede agregarse.");
      return "redirect:/visits/" + id;
    }
    if (qty <= 0) {
      ra.addFlashAttribute("msg", "La cantidad debe ser mayor a 0.");
      return "redirect:/visits/" + id;
    }

    visitService.addOrder(visit, product, qty);
    ra.addFlashAttribute("msg", "Producto agregado correctamente.");
    return "redirect:/visits/" + id;
  }

  /** Actualizar un consumo (cambiar producto y/o cantidad) */
  @PostMapping("/{visitId}/orders/{orderId}/update")
  public String updateOrder(@PathVariable Long visitId,
                            @PathVariable Long orderId,
                            @RequestParam Long productId,
                            @RequestParam int qty,
                            RedirectAttributes ra) {
    Visit visit = visitRepo.findById(visitId).orElseThrow();
    OrderItem order = orderRepo.findById(orderId).orElseThrow();
    Product newProduct = productRepo.findById(productId).orElseThrow();

    try {
      visitService.updateOrder(visit, order, newProduct, qty);
      ra.addFlashAttribute("msg", "Consumo actualizado.");
    } catch (IllegalArgumentException ex) {
      ra.addFlashAttribute("msg", ex.getMessage());
    }
    return "redirect:/visits/" + visitId;
  }

  /** Eliminar un consumo */
  @PostMapping("/{visitId}/orders/{orderId}/delete")
  public String deleteOrder(@PathVariable Long visitId,
                            @PathVariable Long orderId,
                            RedirectAttributes ra) {
    Visit visit = visitRepo.findById(visitId).orElseThrow();
    visitService.deleteOrder(visit, orderId);
    ra.addFlashAttribute("msg", "Consumo eliminado.");
    return "redirect:/visits/" + visitId;
  }

  /** Check-out (no cambia modalidad ni base) */
  @PostMapping("/{id}/checkout")
  public String checkout(@PathVariable Long id, RedirectAttributes ra) {
    Visit v = visitRepo.findById(id).orElseThrow();
    visitService.checkOut(v);
    ra.addFlashAttribute("msg", "Check-out registrado.");
    return "redirect:/";
  }

  @PostMapping("/{id}/transfer")
  public String transferRoom(@PathVariable Long id,
                             @RequestParam("newRoomNumber") int newRoomNumber,
                             RedirectAttributes ra) {
    try {
      Visit visit = visitRepo.findById(id)
              .orElseThrow(() -> new IllegalArgumentException("Visita no encontrada: " + id));

      Room newRoom = roomRepo.findByNumber(newRoomNumber)
              .orElseThrow(() -> new IllegalArgumentException("Habitación no encontrada: " + newRoomNumber));

      visitService.transferRoom(visit, newRoom);
      ra.addFlashAttribute("msg", "Habitación cambiada a " + newRoom.getNumber() + ".");
    } catch (IllegalStateException | IllegalArgumentException ex) {
      // Mensaje claro si ya tenía check-out o la habitación está ocupada / no existe
      ra.addFlashAttribute("msg", ex.getMessage());
    }
    return "redirect:/visits/" + id;
  }


}
