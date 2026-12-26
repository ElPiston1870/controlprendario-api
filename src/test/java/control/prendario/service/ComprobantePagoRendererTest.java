package control.prendario.service;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import control.prendario.DTO.DatosComprobantePago;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperPrintManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.RenderedImage;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;

class ComprobantePagoRendererTest {
    private static ComprobantePagoRenderer renderer;

    @BeforeAll static void preparar() throws Exception { renderer = new ComprobantePagoRenderer(); }

    @Test void generaPdfTermicoDe80mmConLosDatosDelPago() throws Exception {
        byte[] contenido = renderer.generarPdf(ejemplo());
        assertThat(new String(contenido, 0, 5, java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        PdfReader pdf = new PdfReader(contenido);
        try {
            assertThat(pdf.getNumberOfPages()).isEqualTo(1);
            assertThat(pdf.getPageSize(1).getWidth()).isCloseTo(227f, within(0.1f));
            assertThat(pdf.getPageSize(1).getHeight()).isLessThan(600f);
            assertThat(pdf.getCatalog().getAsDict(new com.lowagie.text.pdf.PdfName("ViewerPreferences"))
                    .getAsName(new com.lowagie.text.pdf.PdfName("PrintScaling")).toString()).isEqualTo("/None");
            String texto = new PdfTextExtractor(pdf).getTextFromPage(1);
            assertThat(texto).contains("COMPROBANTE DE PAGO", "000123", "000045", "26/12/2026", "13:45:12",
                    "$150.000 COP", "María Pérez", "1.000.000.001", "Yamaha FZ", "Capital", "Efectivo", "Pago recibido en caja.");
            assertThat(texto).doesNotContain("Datos de ejemplo", "Saldo pendiente", "null");
        } finally { pdf.close(); }
    }

    @Test void conservaCentavosYReduceLaFuenteDeMontosLargos() throws Exception {
        var base = ejemplo();
        var datos = new DatosComprobantePago(base.idPago(), base.idPrestamo(), base.clasePrestamo(), base.fechaPago(),
                new BigDecimal("9999999999.99"), base.cliente(), base.documento(), base.garantia(),
                "Interés", "Transferencia", base.observaciones());
        PdfReader pdf = new PdfReader(renderer.generarPdf(datos));
        try {
            String texto = new PdfTextExtractor(pdf).getTextFromPage(1);
            assertThat(texto).contains("$9.999.999.999,99 COP", "Interés", "Transferencia");
        } finally { pdf.close(); }
    }

    @Test void observacionesLargasAmplianElTicketSinPerderElFinal() throws Exception {
        var base = ejemplo();
        String nota = "Observación extensa del pago registrado. ".repeat(100) + "FINAL-DE-OBSERVACIONES";
        var largo = new DatosComprobantePago(base.idPago(), base.idPrestamo(), base.clasePrestamo(), base.fechaPago(),
                base.montoPagado(), "María del Carmen Pérez González de la Torre", base.documento(),
                "Motocicleta · Yamaha FZ versión de garantía con descripción extensa · ABC123", base.tipoPago(), base.metodoPago(), nota);
        JasperPrint corto = renderer.preparar(base);
        JasperPrint impresion = renderer.preparar(largo);
        assertThat(impresion.getPages()).hasSize(1);
        assertThat(impresion.getPageHeight()).isGreaterThan(corto.getPageHeight());
        PdfReader pdf = new PdfReader(renderer.generarPdf(largo));
        try {
            String texto = new PdfTextExtractor(pdf).getTextFromPage(1);
            assertThat(texto.replaceAll("\\s+", "")).contains("FINAL-DE-OBSERVACIONES");
            assertThat(texto).contains("Conserve este comprobante.");
        } finally { pdf.close(); }
    }

    @Test void camposOpcionalesNoSeImprimenComoNull() throws Exception {
        var datos = new DatosComprobantePago(123L, 45L, "Pago de máquina", null, BigDecimal.ZERO,
                null, null, null, null, null, "   ");
        PdfReader pdf = new PdfReader(renderer.generarPdf(datos));
        try {
            assertThat(new PdfTextExtractor(pdf).getTextFromPage(1)).contains("Pago de máquina", "$0 COP", "Sin observaciones.")
                    .doesNotContain("null");
        } finally { pdf.close(); }
    }

    @Test void exportaEjemploParaRevisionVisual() throws Exception {
        Path directorio = Path.of("target", "comprobantes");
        Files.createDirectories(directorio);
        Files.write(directorio.resolve("comprobante_moderno_vehiculo.pdf"), renderer.generarPdf(ejemplo()));
        var imagen = JasperPrintManager.printPageToImage(renderer.preparar(ejemplo()), 0, 3f);
        ImageIO.write((RenderedImage) imagen, "png", directorio.resolve("comprobante_moderno_vehiculo.png").toFile());
    }

    private DatosComprobantePago ejemplo() {
        return new DatosComprobantePago(123L, 45L, "Pago de vehículo", LocalDateTime.of(2026, 12, 26, 13, 45, 12),
                new BigDecimal("150000"), "María Pérez", "C.C. 1.000.000.001", "Motocicleta · Yamaha FZ · ABC123",
                "Capital", "Efectivo", "Pago recibido en caja.");
    }
}
