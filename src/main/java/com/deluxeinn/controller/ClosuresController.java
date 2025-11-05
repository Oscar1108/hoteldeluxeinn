package com.deluxeinn.controller;

import com.deluxeinn.model.Modality;
import com.deluxeinn.model.OrderItem;
import com.deluxeinn.model.Visit;
import com.deluxeinn.repo.OrderItemRepository;
import com.deluxeinn.repo.VisitRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Controller
public class ClosuresController {

    private final VisitRepository visitRepo;
    private final OrderItemRepository orderRepo;        // ← NUEVO
    private static final LocalTime CUTOVER = LocalTime.of(8, 0); // corte 08:00 AM

    public ClosuresController(VisitRepository visitRepo,
                              OrderItemRepository orderRepo) {   // ← NUEVO
        this.visitRepo = visitRepo;
        this.orderRepo = orderRepo;                               // ← NUEVO
    }

    @GetMapping("/closures")
    public String index(Model model,
                        @RequestParam(name = "period", required = false, defaultValue = "day") String period,
                        @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                        @RequestParam(name = "to",   required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        LocalDate today = LocalDate.now();
        LocalDate startDate;
        LocalDate endDateExclusive; // exclusivo para el BETWEEN (día siguiente)

        switch (period.toLowerCase()) {
            case "week" -> {
                DayOfWeek first = DayOfWeek.MONDAY;
                startDate = today.with(first);
                endDateExclusive = startDate.plusDays(7);
            }
            case "month" -> {
                startDate = today.withDayOfMonth(1);
                endDateExclusive = startDate.plusMonths(1);
            }
            case "custom" -> {
                startDate = (from != null) ? from : today;
                LocalDate toDate = (to != null) ? to : today;
                endDateExclusive = toDate.plusDays(1);
            }
            default -> { // "day"
                startDate = today;
                endDateExclusive = today.plusDays(1);
            }
        }

        // Rango con corte 08:00 -> [start@08:00, endExclusive@08:00)
        LocalDateTime start = startDate.atTime(CUTOVER);
        LocalDateTime end   = endDateExclusive.atTime(CUTOVER);

        // Visitas del rango
        List<Visit> visits = visitRepo.findByCheckInBetween(start, end);

        // Totales null-safe
        double baseTotal   = visits.stream().map(v -> v.getBaseAmount()   == null ? 0.0 : v.getBaseAmount()).reduce(0.0, Double::sum);
        double extrasTotal = visits.stream().map(v -> v.getExtrasTotal()  == null ? 0.0 : v.getExtrasTotal()).reduce(0.0, Double::sum);
        double grandTotal  = visits.stream().map(v -> v.getTotalAmount()  == null ? 0.0 : v.getTotalAmount()).reduce(0.0, Double::sum);

        // “Fecha de negocio” para agrupar (si check-in < 08:00 cuenta para el día anterior)
        Map<LocalDate, double[]> dayMap = new TreeMap<>();
        for (LocalDate d = startDate; d.isBefore(endDateExclusive); d = d.plusDays(1)) {
            dayMap.put(d, new double[]{0.0, 0.0, 0.0}); // [base, extras, total]
        }

        for (Visit v : visits) {
            LocalDateTime cin = v.getCheckIn();
            if (cin == null) continue;
            LocalDate d = cin.toLocalTime().isBefore(CUTOVER) ? cin.toLocalDate().minusDays(1) : cin.toLocalDate();

            double b = (v.getBaseAmount()  == null) ? 0.0 : v.getBaseAmount();
            double e = (v.getExtrasTotal() == null) ? 0.0 : v.getExtrasTotal();
            double t = (v.getTotalAmount() == null) ? (b + e) : v.getTotalAmount();

            double[] arr = dayMap.getOrDefault(d, new double[]{0,0,0});
            arr[0] += b; arr[1] += e; arr[2] += t;
            dayMap.put(d, arr);
        }

        // Series para Chart.js
        DateTimeFormatter labFmt = DateTimeFormatter.ofPattern("dd/MM");
        List<String> labels       = dayMap.keySet().stream().map(d -> d.format(labFmt)).toList();
        List<Double> seriesBase   = dayMap.values().stream().map(a -> a[0]).map(Double::valueOf).toList();
        List<Double> seriesExtras = dayMap.values().stream().map(a -> a[1]).map(Double::valueOf).toList();
        List<Double> seriesTotal  = dayMap.values().stream().map(a -> a[2]).map(Double::valueOf).toList();

        // Dona Rato vs Noche
        long countRato  = visits.stream().filter(v -> v.getModality() == Modality.RATO).count();
        long countNoche = visits.stream().filter(v -> v.getModality() == Modality.NOCHE).count();

        // =========================
        // Resumen de productos vendidos (cantidad y monto) para el rango
        // =========================
        List<Long> visitIds = visits.stream().map(Visit::getId).toList();
        List<Map<String,Object>> soldProducts;
        if (visitIds.isEmpty()) {
            soldProducts = List.of();
        } else {
            List<OrderItem> items = orderRepo.findByVisitIdIn(visitIds);

            // Map<productName, [qty, amount]>
            Map<String, double[]> acc = new HashMap<>();
            for (OrderItem oi : items) {
                String name = (oi.getProduct() != null && oi.getProduct().getName() != null)
                        ? oi.getProduct().getName()
                        : "Producto";
                int qty = (oi.getQuantity() == null) ? 0 : oi.getQuantity();
                double line = (oi.getLineTotal() != null) ? oi.getLineTotal()
                        : ((oi.getUnitPrice() != null) ? (oi.getUnitPrice() * qty) : 0.0);

                double[] agg = acc.getOrDefault(name, new double[]{0.0, 0.0});
                agg[0] += qty;
                agg[1] += line;
                acc.put(name, agg);
            }

            soldProducts = acc.entrySet().stream()
                    .map(e -> {
                        Map<String,Object> row = new HashMap<>();
                        row.put("name", e.getKey());
                        row.put("qty",  (int)Math.round(e.getValue()[0]));
                        row.put("amount", e.getValue()[1]);
                        return row;
                    })
                    .sorted((a,b) -> Double.compare(
                            (double)b.get("amount"),
                            (double)a.get("amount")))
                    .toList();
        }

        // Model
        // Para que los inputs muestren el rango efectivo:
        model.addAttribute("from", startDate);
        model.addAttribute("to", endDateExclusive.minusDays(1));

        model.addAttribute("period", period);
        model.addAttribute("base", baseTotal);
        model.addAttribute("extras", extrasTotal);
        model.addAttribute("total", grandTotal);

        model.addAttribute("labels", labels);
        model.addAttribute("seriesBase", seriesBase);
        model.addAttribute("seriesExtras", seriesExtras);
        model.addAttribute("seriesTotal", seriesTotal);

        model.addAttribute("countRato", countRato);
        model.addAttribute("countNoche", countNoche);

        model.addAttribute("visits", visits);

        // NUEVO: resumen de productos
        model.addAttribute("soldProducts", soldProducts);

        // Texto del rango (con corte)
        model.addAttribute("rangeText",
                (period.equalsIgnoreCase("custom") && from != null && to != null)
                        ? String.format("%s a %s", from, to)
                        : prettyRange(period, startDate, endDateExclusive.minusDays(1)));

        return "closures/index";
    }

    private String prettyRange(String period, LocalDate start, LocalDate end) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        return switch (period.toLowerCase()) {
            case "day" -> start.format(fmt);
            case "week", "month" -> start.format(fmt) + " a " + end.format(fmt);
            default -> start.format(fmt) + " a " + end.format(fmt);
        };
    }
}
