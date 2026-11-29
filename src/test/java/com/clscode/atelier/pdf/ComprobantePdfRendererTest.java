package com.clscode.atelier.pdf;

import com.clscode.atelier.model.ClienteFactura;
import com.clscode.atelier.model.EstadoFactura;
import com.clscode.atelier.model.Factura;
import com.clscode.atelier.model.ItemFactura;
import com.clscode.atelier.model.Taller;
import com.clscode.atelier.model.TipoItem;
import com.clscode.atelier.model.TipoVehiculo;
import com.clscode.atelier.model.VehiculoFactura;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComprobantePdfRendererTest {

    private static Taller taller() {
        Taller t = new Taller();
        t.setId("t1");
        t.setNombre("Taller El Pistón");
        t.setNit("900123456-7");
        t.setDireccion("Calle 10 # 5-20, Aguachica");
        t.setTelefono("3001234567");
        return t;
    }

    private static ItemFactura item(TipoItem tipo, String descripcion, int cantidad, long precio, Long costo) {
        ItemFactura i = new ItemFactura();
        i.setId("i-" + descripcion.hashCode());
        i.setTipo(tipo);
        i.setDescripcion(descripcion);
        i.setCantidad(cantidad);
        i.setPrecioUnitario(precio);
        i.setSubtotal(cantidad * precio);
        i.setCostoTaller(costo);
        return i;
    }

    private static Factura factura(EstadoFactura estado) {
        Factura f = new Factura();
        f.setId("f1");
        f.setTallerId("t1");
        f.setNumero(7L);
        f.setEstado(estado);
        f.setKilometraje(90_000);
        f.setGeneradaEn(Instant.parse("2026-11-26T20:30:00Z"));
        f.setGeneradaPor("carlos");
        VehiculoFactura v = new VehiculoFactura();
        v.setPlaca("ABC123");
        v.setMarca("Chevrolet");
        v.setModelo("Spark");
        v.setTipo(TipoVehiculo.AUTOMOVIL);
        f.setVehiculo(v);
        agregar(f, item(TipoItem.SERVICIO, "Alineación y balanceo", 1, 80_000L, null));
        agregar(f, item(TipoItem.REPUESTO, "Filtro de aceite", 1, 35_000L, 22_000L));
        agregar(f, item(TipoItem.ADICIONAL, "Domicilio", 1, 15_000L, null));
        return f;
    }

    private static void agregar(Factura f, ItemFactura item) {
        f.getItems().add(item);
        f.setTotal(f.getTotal() + item.getSubtotal());
    }

    private static String texto(byte[] pdf) throws IOException {
        try (PDDocument documento = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(documento);
        }
    }

    private static int paginas(byte[] pdf) throws IOException {
        try (PDDocument documento = Loader.loadPDF(pdf)) {
            return documento.getNumberOfPages();
        }
    }

    @Test
    void generaUnPdfValidoConLosDatosDelComprobante() throws IOException {
        byte[] pdf = ComprobantePdfRenderer.generar(taller(), factura(EstadoFactura.GENERADA));

        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
        String contenido = texto(pdf);
        assertTrue(contenido.contains("El Pist"));
        assertTrue(contenido.contains("900123456-7"));
        assertTrue(contenido.contains("000007"));
        assertTrue(contenido.contains("ABC123"));
        assertTrue(contenido.contains("Chevrolet"));
        assertTrue(contenido.contains("90.000"));
        assertTrue(contenido.contains("Alineaci"));
        assertTrue(contenido.contains("Filtro de aceite"));
        assertTrue(contenido.contains("Domicilio"));
        assertTrue(contenido.contains("$ 130.000"));
        assertTrue(contenido.contains("DIAN"));
    }

    @Test
    void nuncaImprimeElCostoDelRepuestoParaElTaller() throws IOException {
        String contenido = texto(ComprobantePdfRenderer.generar(taller(), factura(EstadoFactura.GENERADA)));

        assertTrue(contenido.contains("35.000"));
        assertFalse(contenido.contains("22.000"));
    }

    @Test
    void unaFacturaAnuladaSeMarcaComoAnulada() throws IOException {
        Factura f = factura(EstadoFactura.ANULADA);
        f.setAnuladaEn(Instant.parse("2026-11-27T15:00:00Z"));
        f.setMotivoAnulacion("Error en el precio del repuesto");

        String contenido = texto(ComprobantePdfRenderer.generar(taller(), f));

        assertTrue(contenido.contains("ANULADO"));
        assertFalse(contenido.contains("Error en el precio"));
    }

    @Test
    void incluyeLosDatosDelClienteCuandoExisten() throws IOException {
        Factura f = factura(EstadoFactura.GENERADA);
        ClienteFactura c = new ClienteFactura();
        c.setNombre("Ana Ruiz");
        c.setTelefono("3109998888");
        f.setCliente(c);

        String contenido = texto(ComprobantePdfRenderer.generar(taller(), f));

        assertTrue(contenido.contains("Ana Ruiz"));
        assertTrue(contenido.contains("3109998888"));
    }

    @Test
    void conMuchosItemsPasaALaSiguientePagina() throws IOException {
        Factura f = factura(EstadoFactura.GENERADA);
        for (int i = 1; i <= 100; i++) {
            agregar(f, item(TipoItem.SERVICIO, "Servicio número " + i, 1, 10_000L, null));
        }

        byte[] pdf = ComprobantePdfRenderer.generar(taller(), f);

        assertTrue(paginas(pdf) >= 2);
        assertTrue(texto(pdf).contains("Servicio número 100"));
    }

    @Test
    void unaDescripcionLargaSeParteEnVariasLineas() throws IOException {
        Factura f = factura(EstadoFactura.GENERADA);
        String larga = "Revisión completa del sistema de frenos delanteros y traseros con limpieza de pastillas "
                + "discos y calibración de líquido";
        agregar(f, item(TipoItem.SERVICIO, larga, 1, 50_000L, null));
        agregar(f, item(TipoItem.ADICIONAL, "A".repeat(100), 1, 1_000L, null));

        byte[] pdf = ComprobantePdfRenderer.generar(taller(), f);

        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
        assertTrue(texto(pdf).contains("calibraci"));
    }

    @Test
    void losSimbolosNoSoportadosNoRompenLaGeneracion() throws IOException {
        Factura f = factura(EstadoFactura.GENERADA);
        agregar(f, item(TipoItem.REPUESTO, "Aceite \uD83D\uDEE2 premium 日本", 1, 20_000L, null));

        String contenido = texto(ComprobantePdfRenderer.generar(taller(), f));

        assertTrue(contenido.contains("Aceite"));
        assertTrue(contenido.contains("premium"));
    }
}
