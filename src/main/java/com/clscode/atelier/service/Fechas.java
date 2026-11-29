package com.clscode.atelier.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Las fechas de negocio (días, semanas, meses) se calculan en hora de Colombia, no en UTC. */
final class Fechas {

    static final ZoneId ZONA = ZoneId.of("America/Bogota");

    private Fechas() {
    }

    /** Primer instante del día en hora de Colombia. */
    static Instant inicioDelDia(LocalDate dia) {
        return dia.atStartOfDay(ZONA).toInstant();
    }

    static LocalDate hoy() {
        return LocalDate.now(ZONA);
    }
}
