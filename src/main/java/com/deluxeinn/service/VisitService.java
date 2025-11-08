package com.deluxeinn.service;

import com.deluxeinn.model.Modality;
import com.deluxeinn.model.OrderItem;
import com.deluxeinn.model.Product;
import com.deluxeinn.model.Room;
import com.deluxeinn.model.Visit;
import com.deluxeinn.repo.OrderItemRepository;
import com.deluxeinn.repo.VisitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class VisitService {

  private final VisitRepository visitRepo;
  private final OrderItemRepository orderRepo;

  public VisitService(VisitRepository visitRepo, OrderItemRepository orderRepo) {
    this.visitRepo = visitRepo;
    this.orderRepo = orderRepo;
  }

  private double computeBase(Modality modality) {
    return (modality == Modality.NOCHE) ? 15.0 : 12.0;
  }

  /** Check-in: recibe ENUM directamente y lo guarda tal cual (en mayúsculas) */
  @Transactional
  public Visit checkIn(Room room, Modality modality) {
    Modality finalMod = (modality != null) ? modality : Modality.RATO;

    Visit v = new Visit();
    v.setRoom(room);
    v.setCheckIn(LocalDateTime.now());
    v.setModality(Modality.valueOf(finalMod.name().toUpperCase()));
    v.setBaseAmount(computeBase(finalMod));
    v.setExtrasTotal(0.0);
    v.setTotalAmount(v.getBaseAmount());
    return visitRepo.save(v);
  }

  /** Recalcular totales desde los OrderItem */
  @Transactional
  public Visit recalcTotals(Visit visit) {
    double extras = orderRepo.findByVisitId(visit.getId())
            .stream()
            .mapToDouble(OrderItem::getLineTotal)
            .sum();
    double base = (visit.getBaseAmount() != null) ? visit.getBaseAmount() : 0.0;
    visit.setExtrasTotal(extras);
    visit.setTotalAmount(base + extras);
    return visitRepo.save(visit);
  }

  /** Agregar producto y recalcular (sin tocar modalidad ni base) */
  @Transactional
  public Visit addOrder(Visit visit, Product p, int qty) {
    if (!Boolean.TRUE.equals(p.getActive())) {
      throw new IllegalArgumentException("No se puede agregar un producto INACTIVO a la visita: " + p.getId());
    }
    if (qty <= 0) {
      throw new IllegalArgumentException("Cantidad inválida");
    }

    double price = (p.getPrice() != null) ? p.getPrice() : 0.0;
    double lineTotal = price * qty;

    OrderItem oi = new OrderItem();
    oi.setVisit(visit);
    oi.setProduct(p);
    oi.setQuantity(qty);
    oi.setUnitPrice(price);
    oi.setLineTotal(lineTotal);
    orderRepo.save(oi);

    return recalcTotals(visit);
  }

  /** Actualizar un consumo (cambiar producto y/o cantidad) y recalcular */
  @Transactional
  public Visit updateOrder(Visit visit, OrderItem order, Product newProduct, int newQty) {
    if (!Boolean.TRUE.equals(newProduct.getActive())) {
      throw new IllegalArgumentException("El producto destino está INACTIVO.");
    }
    if (newQty <= 0) {
      throw new IllegalArgumentException("Cantidad inválida");
    }
    double price = (newProduct.getPrice() != null) ? newProduct.getPrice() : 0.0;

    order.setProduct(newProduct);
    order.setQuantity(newQty);
    order.setUnitPrice(price);
    order.setLineTotal(price * newQty);
    orderRepo.save(order);

    return recalcTotals(visit);
  }

  /** Eliminar un consumo y recalcular */
  @Transactional
  public Visit deleteOrder(Visit visit, Long orderId) {
    orderRepo.deleteById(orderId);
    return recalcTotals(visit);
  }

  /** Check-out */
  @Transactional
  public Visit checkOut(Visit visit) {
    visit.setCheckOut(LocalDateTime.now());
    return recalcTotals(visit);
  }

  // VisitService.java (añade dentro de la clase)
  @Transactional
  public Visit transferRoom(Visit visit, Room newRoom) {
    // 1) No permitir transferir si ya tiene check-out
    if (visit.getCheckOut() != null) {
      throw new IllegalStateException("No se puede cambiar de habitación: la visita ya tiene check-out.");
    }

    // 2) Si es la misma habitación, no hacemos nada
    if (visit.getRoom() != null && visit.getRoom().getId().equals(newRoom.getId())) {
      return visit;
    }

    // 3) Validar que la nueva habitación esté libre (sin visita abierta)
    boolean occupied = visitRepo.existsByRoomIdAndCheckOutIsNull(newRoom.getId());
    if (occupied) {
      throw new IllegalStateException("La habitación " + newRoom.getNumber() + " está ocupada.");
    }

    visit.setRoom(newRoom);
    return visitRepo.save(visit);
  }



}
