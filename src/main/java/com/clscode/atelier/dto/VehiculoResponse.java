package com.clscode.atelier.dto;

import com.clscode.atelier.model.TipoVehiculo;
import com.clscode.atelier.model.Vehiculo;

import java.time.Instant;

public record VehiculoResponse(
        String id,
        String placa,
        String marca,
        String modelo,
        Integer anio,
        String color,
        Integer kilometraje,
        TipoVehiculo tipo,
        Instant creadoEn,
        Instant actualizadoEn) {

    public static VehiculoResponse de(Vehiculo v) {
        return new VehiculoResponse(v.getId(), v.getPlaca(), v.getMarca(), v.getModelo(), v.getAnio(),
                v.getColor(), v.getKilometraje(), v.getTipo(), v.getCreadoEn(), v.getActualizadoEn());
    }
}
