package com.deluxeinn.controller;

import com.deluxeinn.model.Modality;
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

    // Solo productos activos (si active es null lo tratamos como inactivo)
    List<Product> activeProducts = productRepo.findAll().stream()
            .filter(p -> Boolean.TRUE.equals(p.getActive()))
            .toList();

    model.addAttribute("visit", v);
    model.addAttribute("products", activeProducts);
    model.addAttribute("orders", orderRepo.findByVisitId(id));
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

  /** Agregar consumo a la visita (form en detail.html) */
  @PostMapping("/{id}/add")
  public String addOrder(@PathVariable Long id,
                         @RequestParam Long productId,
                         @RequestParam int qty,
                         RedirectAttributes ra) {

    Visit visit = visitRepo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Visita no encontrada: " + id));
    Product product = productRepo.findById(productId)
            .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + productId));

    // Validaciones en controlador (además de las del servicio)
    if (!Boolean.TRUE.equals(product.getActive())) {
      ra.addFlashAttribute("msg",
              "El producto \"" + product.getName() + "\" está INACTIVO y no puede agregarse.");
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

  /** Check-out (no cambia modalidad ni base) */
  @PostMapping("/{id}/checkout")
  public String checkout(@PathVariable Long id, RedirectAttributes ra) {
    Visit v = visitRepo.findById(id).orElseThrow();
    visitService.checkOut(v);
    ra.addFlashAttribute("msg", "Check-out registrado.");
    // 👉 volver al Home:
    return "redirect:/";
  }
}
