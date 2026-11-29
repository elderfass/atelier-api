package com.clscode.atelier.service;

import java.util.Locale;

/** Utilidades de normalización de texto de entrada. */
final class Texto {

    private Texto() {
    }

    /** El usuario se guarda sin espacios y en minúsculas para que "Juan" y "juan" sean el mismo. */
    static String normalizarUsuario(String usuario) {
        return usuario.trim().toLowerCase(Locale.ROOT);
    }

    /** Recorta espacios; un texto vacío se guarda como null. */
    static String limpiar(String texto) {
        if (texto == null) {
            return null;
        }
        String t = texto.trim();
        return t.isEmpty() ? null : t;
    }

    /** Recorta y junta espacios repetidos: "  Cambio   de aceite " pasa a "Cambio de aceite". */
    static String normalizarEspacios(String texto) {
        return texto.trim().replaceAll("\\s+", " ");
    }

    /** Clave para comparar nombres sin importar mayúsculas ni espacios repetidos. */
    static String claveNombre(String texto) {
        return normalizarEspacios(texto).toLowerCase(Locale.ROOT);
    }

    /** "abc-123 " pasa a "ABC123". */
    static String normalizarPlaca(String placa) {
        return placa.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }
}
