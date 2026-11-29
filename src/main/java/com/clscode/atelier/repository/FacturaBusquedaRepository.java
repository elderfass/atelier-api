package com.clscode.atelier.repository;

import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.model.Factura;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

/** Consultas con filtros opcionales. Siempre acotadas al taller. */
@Repository
public class FacturaBusquedaRepository {

    private final MongoTemplate mongoTemplate;

    public FacturaBusquedaRepository(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    /**
     * Historial paginado, más recientes primero. prefijoPlaca debe venir limpio (letras y números en mayúscula).
     * creadaDesde es inclusivo y creadaHasta exclusivo; cualquiera de los dos puede ser null.
     */
    public Page<Factura> buscar(String tallerId, EstadoFactura estado, String prefijoPlaca,
                                Instant creadaDesde, Instant creadaHasta, Pageable pageable) {
        Criteria criterio = Criteria.where("tallerId").is(tallerId);
        if (estado != null) {
            criterio = criterio.and("estado").is(estado);
        }
        if (prefijoPlaca != null && !prefijoPlaca.isEmpty()) {
            criterio = criterio.and("vehiculo.placa").regex("^" + prefijoPlaca);
        }
        if (creadaDesde != null && creadaHasta != null) {
            criterio = criterio.and("creadoEn").gte(creadaDesde).lt(creadaHasta);
        } else if (creadaDesde != null) {
            criterio = criterio.and("creadoEn").gte(creadaDesde);
        } else if (creadaHasta != null) {
            criterio = criterio.and("creadoEn").lt(creadaHasta);
        }

        long total = mongoTemplate.count(new Query(criterio), Factura.class);
        Query consulta = new Query(criterio)
                .with(pageable)
                .with(Sort.by(Sort.Direction.DESC, "creadoEn", "id"));
        List<Factura> contenido = mongoTemplate.find(consulta, Factura.class);
        return new PageImpl<>(contenido, pageable, total);
    }

    /** Facturas generadas o anuladas cuya fecha de generación cae en [desde, hasta). Para los resúmenes. */
    public List<Factura> generadasEntre(String tallerId, Instant desde, Instant hasta, int limite) {
        Criteria criterio = Criteria.where("tallerId").is(tallerId)
                .and("estado").in(EstadoFactura.GENERADA, EstadoFactura.ANULADA)
                .and("generadaEn").gte(desde).lt(hasta);
        return mongoTemplate.find(new Query(criterio).limit(limite), Factura.class);
    }
}
