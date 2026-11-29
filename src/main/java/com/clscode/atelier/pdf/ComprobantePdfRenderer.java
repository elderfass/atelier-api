package com.clscode.atelier.pdf;

import com.clscode.atelier.model.ClienteFactura;
import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.model.Factura;
import com.clscode.atelier.model.ItemFactura;
import com.clscode.atelier.model.Taller;
import com.clscode.atelier.model.TipoVehiculo;
import com.clscode.atelier.model.VehiculoFactura;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Dibuja el comprobante en PDF (A4, varias páginas si hace falta). Es una clase pura: recibe el taller y la factura.
 * Nunca imprime el costo del repuesto para el taller: el PDF es para entregar al cliente.
 */
public final class ComprobantePdfRenderer {

    private static final float ANCHO_PAGINA = PDRectangle.A4.getWidth();
    private static final float ALTO_PAGINA = PDRectangle.A4.getHeight();
    private static final float MARGEN = 50f;
    private static final float DERECHA = ANCHO_PAGINA - MARGEN;
    private static final float ANCHO_UTIL = DERECHA - MARGEN;

    private static final float X_CANTIDAD = MARGEN;
    private static final float X_DESCRIPCION = MARGEN + 45f;
    private static final float ANCHO_DESCRIPCION = 255f;
    private static final float X_UNITARIO_DER = MARGEN + 400f;
    private static final float X_SUBTOTAL_DER = DERECHA;
    private static final float INTERLINEADO = 14f;

    private static final ZoneId ZONA = ZoneId.of("America/Bogota");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String SEPARADOR = "   |   ";

    private ComprobantePdfRenderer() {
    }

    public static byte[] generar(Taller taller, Factura factura) {
        try (PDDocument documento = new PDDocument()) {
            Lienzo lienzo = new Lienzo(documento);
            dibujarEncabezado(lienzo, taller, factura);
            dibujarVehiculo(lienzo, factura);
            dibujarCliente(lienzo, factura.getCliente());
            dibujarTabla(lienzo, factura);
            dibujarTotal(lienzo, factura);
            dibujarPie(lienzo, factura);
            lienzo.cerrar();

            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            documento.save(salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el PDF del comprobante.", e);
        }
    }

    // ------------------------------------------------------------------ secciones

    private static void dibujarEncabezado(Lienzo p, Taller taller, Factura factura) throws IOException {
        p.texto(taller.getNombre(), MARGEN, 16, true);
        p.bajar(18);

        List<String> datos = new ArrayList<>();
        if (taller.getNit() != null) {
            datos.add("NIT: " + taller.getNit());
        }
        if (taller.getDireccion() != null) {
            datos.add(taller.getDireccion());
        }
        if (taller.getTelefono() != null) {
            datos.add("Tel.: " + taller.getTelefono());
        }
        if (!datos.isEmpty()) {
            p.parrafo(String.join(SEPARADOR, datos), MARGEN, 9, false);
        }

        p.bajar(2);
        p.linea(MARGEN, DERECHA);
        p.bajar(18);
        p.texto("COMPROBANTE DE SERVICIO No. " + numero(factura.getNumero()), MARGEN, 13, true);
        p.bajar(16);
        p.texto("Fecha: " + fecha(factura.getGeneradaEn()), MARGEN, 10, false);
        p.bajar(14);

        if (factura.getEstado() == EstadoFactura.ANULADA) {
            p.color(0.75f, 0.1f, 0.1f);
            String anulada = "COMPROBANTE ANULADO"
                    + (factura.getAnuladaEn() != null ? " el " + fecha(factura.getAnuladaEn()) : "");
            p.texto(anulada, MARGEN, 12, true);
            p.negro();
            p.bajar(16);
        }
        p.bajar(6);
    }

    private static void dibujarVehiculo(Lienzo p, Factura factura) throws IOException {
        VehiculoFactura v = factura.getVehiculo();
        if (v == null) {
            return;
        }
        p.texto("Vehículo", MARGEN, 11, true);
        p.bajar(15);

        List<String> partes = new ArrayList<>();
        partes.add("Placa: " + v.getPlaca());
        if (v.getMarca() != null) {
            partes.add("Marca: " + v.getMarca());
        }
        if (v.getModelo() != null) {
            partes.add("Modelo: " + v.getModelo());
        }
        if (v.getTipo() != null) {
            partes.add("Tipo: " + etiqueta(v.getTipo()));
        }
        if (factura.getKilometraje() != null) {
            partes.add("Kilometraje: " + miles(factura.getKilometraje()) + " km");
        }
        p.parrafo(String.join(SEPARADOR, partes), MARGEN, 10, false);
        p.bajar(6);
    }

    private static void dibujarCliente(Lienzo p, ClienteFactura c) throws IOException {
        if (c == null) {
            return;
        }
        List<String> partes = new ArrayList<>();
        if (c.getNombre() != null) {
            partes.add("Cliente: " + c.getNombre());
        }
        if (c.getCedula() != null) {
            partes.add("Documento: " + c.getCedula());
        }
        if (c.getTelefono() != null) {
            partes.add("Tel.: " + c.getTelefono());
        }
        if (c.getDireccion() != null) {
            partes.add("Dirección: " + c.getDireccion());
        }
        if (c.getCorreo() != null) {
            partes.add("Correo: " + c.getCorreo());
        }
        if (partes.isEmpty()) {
            return;
        }
        p.texto("Datos del cliente", MARGEN, 11, true);
        p.bajar(15);
        p.parrafo(String.join(SEPARADOR, partes), MARGEN, 10, false);
        p.bajar(6);
    }

    private static void encabezadoTabla(Lienzo p) throws IOException {
        p.texto("Cant.", X_CANTIDAD, 9, true);
        p.texto("Descripción", X_DESCRIPCION, 9, true);
        p.textoDerecha("Valor unit.", X_UNITARIO_DER, 9, true);
        p.textoDerecha("Subtotal", X_SUBTOTAL_DER, 9, true);
        p.bajar(4);
        p.linea(MARGEN, DERECHA);
        p.bajar(14);
    }

    private static void dibujarTabla(Lienzo p, Factura factura) throws IOException {
        p.asegurarEspacio(60, null);
        encabezadoTabla(p);

        for (ItemFactura item : factura.getItems()) {
            String descripcion = item.getDescripcion();
            if (item.getReferencia() != null) {
                descripcion = descripcion + " (" + item.getReferencia() + ")";
            }
            List<String> lineas = p.partir(descripcion, 10, ANCHO_DESCRIPCION);
            p.asegurarEspacio(lineas.size() * INTERLINEADO + 4, () -> encabezadoTabla(p));

            p.texto(String.valueOf(item.getCantidad()), X_CANTIDAD, 10, false);
            p.textoDerecha(dinero(item.getPrecioUnitario()), X_UNITARIO_DER, 10, false);
            p.textoDerecha(dinero(item.getSubtotal()), X_SUBTOTAL_DER, 10, false);
            for (String linea : lineas) {
                p.texto(linea, X_DESCRIPCION, 10, false);
                p.bajar(INTERLINEADO);
            }
            p.bajar(4);
        }
    }

    private static void dibujarTotal(Lienzo p, Factura factura) throws IOException {
        p.asegurarEspacio(50, null);
        p.linea(MARGEN, DERECHA);
        p.bajar(18);
        p.textoDerecha("TOTAL: " + dinero(factura.getTotal()), DERECHA, 13, true);
        p.bajar(28);
    }

    private static void dibujarPie(Lienzo p, Factura factura) throws IOException {
        p.color(0.35f, 0.35f, 0.35f);
        if (factura.getGeneradaPor() != null) {
            p.parrafo("Atendido por: " + factura.getGeneradaPor(), MARGEN, 8, false);
        }
        p.parrafo("Documento interno de control del taller. No es factura electrónica ni documento equivalente "
                + "de la DIAN y no tiene validez tributaria.", MARGEN, 8, false);
        p.negro();
    }

    // ------------------------------------------------------------------ formato

    private static String dinero(long valor) {
        return "$ " + miles(valor);
    }

    /** Separador de miles con punto, sin depender de la configuración regional del servidor. */
    private static String miles(long valor) {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols(Locale.ROOT);
        simbolos.setGroupingSeparator('.');
        return new DecimalFormat("#,##0", simbolos).format(valor);
    }

    private static String numero(Long numero) {
        return numero == null ? "-" : String.format(Locale.ROOT, "%06d", numero);
    }

    private static String fecha(Instant instante) {
        return instante == null ? "-" : FECHA_HORA.format(instante.atZone(ZONA));
    }

    private static String etiqueta(TipoVehiculo tipo) {
        return switch (tipo) {
            case AUTOMOVIL -> "Automóvil";
            case CAMIONETA -> "Camioneta";
            case CAMPERO -> "Campero";
            case MOTOCICLETA -> "Motocicleta";
            case CAMION -> "Camión";
            case BUS -> "Bus";
            case OTRO -> "Otro";
        };
    }

    // ------------------------------------------------------------------ lienzo

    /** Maneja la página actual, la posición vertical y los saltos de página. */
    private static final class Lienzo {

        interface Dibujo {
            void ejecutar() throws IOException;
        }

        private final PDDocument documento;
        private final PDFont normal = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        private final PDFont negrita = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        private PDPageContentStream flujo;
        private float y;

        Lienzo(PDDocument documento) throws IOException {
            this.documento = documento;
            nuevaPagina();
        }

        void nuevaPagina() throws IOException {
            if (flujo != null) {
                flujo.close();
            }
            PDPage pagina = new PDPage(PDRectangle.A4);
            documento.addPage(pagina);
            flujo = new PDPageContentStream(documento, pagina);
            y = ALTO_PAGINA - MARGEN;
        }

        void cerrar() throws IOException {
            flujo.close();
        }

        void bajar(float distancia) {
            y -= distancia;
        }

        /** Si no cabe "alto" en la página, abre otra y (si se indica) vuelve a dibujar el encabezado de la tabla. */
        void asegurarEspacio(float alto, Dibujo encabezado) throws IOException {
            if (y - alto < MARGEN) {
                nuevaPagina();
                if (encabezado != null) {
                    encabezado.ejecutar();
                }
            }
        }

        void texto(String contenido, float x, float tamano, boolean fuerte) throws IOException {
            PDFont fuente = fuerte ? negrita : normal;
            flujo.beginText();
            flujo.setFont(fuente, tamano);
            flujo.newLineAtOffset(x, y);
            flujo.showText(seguro(fuente, contenido));
            flujo.endText();
        }

        void textoDerecha(String contenido, float xDerecha, float tamano, boolean fuerte) throws IOException {
            PDFont fuente = fuerte ? negrita : normal;
            String limpio = seguro(fuente, contenido);
            float x = xDerecha - ancho(fuente, limpio, tamano);
            flujo.beginText();
            flujo.setFont(fuente, tamano);
            flujo.newLineAtOffset(x, y);
            flujo.showText(limpio);
            flujo.endText();
        }

        /** Escribe un párrafo con saltos de línea automáticos y baja la posición. */
        void parrafo(String contenido, float x, float tamano, boolean fuerte) throws IOException {
            PDFont fuente = fuerte ? negrita : normal;
            for (String linea : partir(fuente, contenido, tamano, ANCHO_UTIL)) {
                asegurarEspacio(INTERLINEADO, null);
                texto(linea, x, tamano, fuerte);
                bajar(INTERLINEADO);
            }
        }

        List<String> partir(String contenido, float tamano, float anchoMaximo) throws IOException {
            return partir(normal, contenido, tamano, anchoMaximo);
        }

        void linea(float desdeX, float hastaX) throws IOException {
            flujo.setLineWidth(0.5f);
            flujo.setStrokingColor(0.6f, 0.6f, 0.6f);
            flujo.moveTo(desdeX, y);
            flujo.lineTo(hastaX, y);
            flujo.stroke();
        }

        void color(float r, float g, float b) throws IOException {
            flujo.setNonStrokingColor(r, g, b);
        }

        void negro() throws IOException {
            flujo.setNonStrokingColor(0f, 0f, 0f);
        }

        private static float ancho(PDFont fuente, String contenido, float tamano) throws IOException {
            return fuente.getStringWidth(contenido) / 1000f * tamano;
        }

        /**
         * Las fuentes estándar del PDF solo cubren el alfabeto occidental (incluye tildes y ñ). Cualquier otro
         * símbolo (emojis, por ejemplo) se cambia por "?" para que nunca falle la generación.
         */
        static String seguro(PDFont fuente, String contenido) {
            String compacto = contenido == null ? "" : contenido.replaceAll("\\s+", " ");
            StringBuilder resultado = new StringBuilder();
            compacto.codePoints().forEach(cp -> {
                String caracter = new String(Character.toChars(cp));
                try {
                    fuente.encode(caracter);
                    resultado.append(caracter);
                } catch (Exception e) {
                    resultado.append('?');
                }
            });
            return resultado.toString();
        }

        static List<String> partir(PDFont fuente, String contenido, float tamano, float anchoMaximo)
                throws IOException {
            List<String> lineas = new ArrayList<>();
            StringBuilder actual = new StringBuilder();
            for (String palabra : seguro(fuente, contenido).split(" ")) {
                if (palabra.isEmpty()) {
                    continue;
                }
                String candidata = actual.length() == 0 ? palabra : actual + " " + palabra;
                if (ancho(fuente, candidata, tamano) <= anchoMaximo) {
                    actual = new StringBuilder(candidata);
                    continue;
                }
                if (actual.length() > 0) {
                    lineas.add(actual.toString());
                    actual = new StringBuilder();
                }
                String resto = palabra;
                while (resto.length() > 1 && ancho(fuente, resto, tamano) > anchoMaximo) {
                    int corte = resto.length() - 1;
                    while (corte > 1 && ancho(fuente, resto.substring(0, corte), tamano) > anchoMaximo) {
                        corte--;
                    }
                    lineas.add(resto.substring(0, corte));
                    resto = resto.substring(corte);
                }
                actual = new StringBuilder(resto);
            }
            if (actual.length() > 0) {
                lineas.add(actual.toString());
            }
            if (lineas.isEmpty()) {
                lineas.add("");
            }
            return lineas;
        }
    }
}
