package com.clscode.atelier.dto;

/** PDF ya generado, con el nombre sugerido para el archivo. */
public record ComprobantePdf(byte[] contenido, String nombreArchivo) {
}
