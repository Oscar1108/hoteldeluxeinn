package com.deluxeinn.service;

import com.deluxeinn.model.Modality;
import com.deluxeinn.model.Visit;
import com.deluxeinn.repo.VisitRepository;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ClosureService {

    private final VisitRepository visitRepo;

    // corte a las 08:00
    private static final LocalTime CUTOVER = LocalTime.of(8, 0);

    public ClosureService(VisitRepository visitRepo) {
        this.visitRepo = visitRepo;
    }

    /** Calcular inicio/fin de rango con día de negocio (08:00) */
    private ZonedDateTime startOfBusiness(LocalDate d) {
        return d.atTime(CUTOVER).atZone(ZoneId.systemDefault());
    }
    private ZonedDateTime endOfBusiness(LocalDate d) {
        // fin exclusivo: día siguiente 08:00
        return d.plusDays(1).atTime(CUTOVER).atZone(ZoneId.systemDefault());
    }

    /** “Fecha de negocio” para agrupar: si hora < 08 se cuenta para el día anterior */
    private LocalDate businessDate(Visit v) {
        LocalDateTime ts = v.getCheckIn();
        if (ts == null) return null;
        LocalTime t = ts.toLocalTime();
        LocalDate d = ts.toLocalDate();
        return (t.isBefore(CUTOVER)) ? d.minusDays(1) : d;
    }

    public Map<String, Object> getDashboardData(LocalDate from, LocalDate to) {
        // Normalizamos: from..to (ambos inclusive por UI) -> [from@08:00, (to+1)@08:00)
        ZonedDateTime zFrom = startOfBusiness(from);
        ZonedDateTime zTo   = endOfBusiness(to);

        List<Visit> visits = visitRepo.findByCheckInBetween(
                zFrom.toLocalDateTime(), zTo.toLocalDateTime());

        // Totales
        double base   = visits.stream().map(v -> Optional.ofNullable(v.getBaseAmount()).orElse(0.0)).mapToDouble(Double::doubleValue).sum();
        double extras = visits.stream().map(v -> Optional.ofNullable(v.getExtrasTotal()).orElse(0.0)).mapToDouble(Double::doubleValue).sum();
        double total  = visits.stream().map(v -> Optional.ofNullable(v.getTotalAmount()).orElse(0.0)).mapToDouble(Double::doubleValue).sum();

        // Series por día (según “fecha de negocio”)
        Map<LocalDate, List<Visit>> byDay = visits.stream()
                .collect(Collectors.groupingBy(this::businessDate, TreeMap::new, Collectors.toList()));

        List<String> labels = new ArrayList<>();
        List<Double> seriesTotal = new ArrayList<>();
        List<Double> seriesBase  = new ArrayList<>();
        List<Double> seriesExtras= new ArrayList<>();

        // Asegurar días vacíos en el rango
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            labels.add(d.toString());
            List<Visit> dayList = byDay.getOrDefault(d, Collections.emptyList());
            double b = dayList.stream().map(v -> Optional.ofNullable(v.getBaseAmount()).orElse(0.0)).mapToDouble(Double::doubleValue).sum();
            double e = dayList.stream().map(v -> Optional.ofNullable(v.getExtrasTotal()).orElse(0.0)).mapToDouble(Double::doubleValue).sum();
            seriesBase.add(b);
            seriesExtras.add(e);
            seriesTotal.add(b + e);
        }

        // Dona por modalidad
        long nRato  = visits.stream().filter(v -> v.getModality() == Modality.RATO).count();
        long nNoche = visits.stream().filter(v -> v.getModality() == Modality.NOCHE).count();

        Map<String, Object> out = new HashMap<>();
        out.put("base", base);
        out.put("extras", extras);
        out.put("total", total);
        out.put("labels", labels);
        out.put("totalPerDay", seriesTotal);
        out.put("basePerDay", seriesBase);
        out.put("extrasPerDay", seriesExtras);
        out.put("modalities", Map.of("RATO", nRato, "NOCHE", nNoche));
        out.put("cutover", CUTOVER.toString()); // informativo
        return out;
    }
}
