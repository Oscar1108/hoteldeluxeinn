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
    // Forzar guardado en MAYÚSCULAS (defensivo)
    v.setModality(Modality.valueOf(finalMod.name().toUpperCase()));
    v.setBaseAmount(computeBase(finalMod));
    v.setExtrasTotal(0.0);
    v.setTotalAmount(v.getBaseAmount());
    return visitRepo.save(v);
  }

  /** Agregar producto y recalcular totales (sin tocar modalidad ni base) */
  @Transactional
  public Visit addOrder(Visit visit, Product p, int qty) {
    // Validaciones defensivas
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

    double extras = orderRepo.findByVisitId(visit.getId())
            .stream()
            .mapToDouble(OrderItem::getLineTotal)
            .sum();

    double base = (visit.getBaseAmount() != null) ? visit.getBaseAmount() : 0.0;
    visit.setExtrasTotal(extras);
    visit.setTotalAmount(base + extras);
    return visitRepo.save(visit);
  }

  /** Check-out */
  @Transactional
  public Visit checkOut(Visit visit) {
    visit.setCheckOut(LocalDateTime.now());
    double base = (visit.getBaseAmount() != null) ? visit.getBaseAmount() : 0.0;
    double extras = (visit.getExtrasTotal() != null) ? visit.getExtrasTotal() : 0.0;
    visit.setTotalAmount(base + extras);
    return visitRepo.save(visit);
  }
}
