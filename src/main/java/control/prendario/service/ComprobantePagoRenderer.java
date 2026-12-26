package control.prendario.service;

import control.prendario.DTO.DatosComprobantePago;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimplePdfExporterConfiguration;
import net.sf.jasperreports.export.type.PdfPrintScalingEnum;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Compila la plantilla una vez y genera un ticket de 80 mm con altura ajustada al contenido. */
@Component
public class ComprobantePagoRenderer {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm:ss");
    private final JasperReport plantilla;
    private final BufferedImage logo;

    public ComprobantePagoRenderer() throws JRException, IOException {
        try (InputStream fuente = new ClassPathResource("reportes/comprobante_pago.jrxml").getInputStream();
             InputStream imagen = new ClassPathResource("reportes/logo_ticket.png").getInputStream()) {
            plantilla = JasperCompileManager.compileReport(fuente);
            logo = ImageIO.read(imagen);
            if (logo == null) throw new IOException("No se pudo leer el logo del comprobante");
        }
    }

    public byte[] generarPdf(DatosComprobantePago datos) throws JRException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        JRPdfExporter exporter = new JRPdfExporter();
        exporter.setExporterInput(new SimpleExporterInput(preparar(datos)));
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(salida));
        SimplePdfExporterConfiguration configuracion = new SimplePdfExporterConfiguration();
        configuracion.setPrintScaling(PdfPrintScalingEnum.NONE);
        exporter.setConfiguration(configuracion);
        exporter.exportReport();
        return salida.toByteArray();
    }

    JasperPrint preparar(DatosComprobantePago datos) throws JRException {
        DecimalFormat moneda = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("es-CO")));
        Map<String, Object> parametros = new HashMap<>();
        parametros.put("LOGO", logo);
        parametros.put("NUMERO_PAGO", String.format(Locale.ROOT, "N.º %06d", datos.idPago()));
        parametros.put("NUMERO_PRESTAMO", String.format(Locale.ROOT, "N.º %06d", datos.idPrestamo()));
        parametros.put("CLASE_PRESTAMO", datos.clasePrestamo());
        parametros.put("FECHA_PAGO", datos.fechaPago() == null ? "Fecha no registrada" : FECHA.format(datos.fechaPago()));
        parametros.put("MONTO", "$" + moneda.format(datos.montoPagado()) + " COP");
        parametros.put("CLIENTE", texto(datos.cliente(), "Cliente no registrado"));
        parametros.put("DOCUMENTO", texto(datos.documento(), "No registrado"));
        parametros.put("GARANTIA", texto(datos.garantia(), "No registrada"));
        parametros.put("TIPO_PAGO", texto(datos.tipoPago(), "No registrado"));
        parametros.put("METODO_PAGO", texto(datos.metodoPago(), "No registrado"));
        parametros.put("OBSERVACIONES", texto(datos.observaciones(), "Sin observaciones."));
        parametros.put(JRParameter.IS_IGNORE_PAGINATION, true);
        JasperPrint impresion = JasperFillManager.fillReport(plantilla, parametros, new JREmptyDataSource(1));
        int finalContenido = impresion.getPages().stream().flatMap(pagina -> pagina.getElements().stream())
                .mapToInt(elemento -> elemento.getY() + elemento.getHeight()).max().orElse(0);
        impresion.setPageHeight(finalContenido + 10);
        return impresion;
    }

    private static String texto(String valor, String alternativo) {
        return valor == null || valor.isBlank() ? alternativo : valor.trim();
    }
}
