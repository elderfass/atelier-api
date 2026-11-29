package com.clscode.atelier.service;

import com.clscode.atelier.model.Contador;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

/**
 * Entrega números consecutivos por taller con un incremento atómico de Mongo: dos facturas generadas
 * al mismo tiempo nunca reciben el mismo número. Si el guardado posterior falla puede quedar un hueco.
 */
@Service
public class ConsecutivoService {

    private final MongoTemplate mongoTemplate;

    public ConsecutivoService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public long siguienteFactura(String tallerId) {
        Contador contador = mongoTemplate.findAndModify(
                Query.query(Criteria.where("_id").is("factura:" + tallerId)),
                new Update().inc("valor", 1),
                FindAndModifyOptions.options().upsert(true).returnNew(true),
                Contador.class);
        if (contador == null) {
            throw new IllegalStateException("No se pudo obtener el consecutivo de facturas.");
        }
        return contador.getValor();
    }
}
