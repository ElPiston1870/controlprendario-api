package control.prendario.controller;

import control.prendario.service.ComprobantePagoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.JRException;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Comprobantes de pago")
@SecurityRequirement(name = "JWT")
public class ComprobantePagoController {
    private final ComprobantePagoService comprobantes;

    @Operation(summary = "Generar el comprobante térmico de un pago de vehículo")
    @GetMapping(value = "/comprobante-pago/{idPago}", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> vehiculo(@PathVariable Long idPago) {
        try {
            return pdf(comprobantes.generarComprobanteVehiculo(idPago), "comprobante_pago_vehiculo_" + idPago + ".pdf");
        } catch (JRException error) {
            log.error("No se pudo generar el comprobante del pago de vehículo {}", idPago, error);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo generar el comprobante de pago");
        }
    }

    @Operation(summary = "Generar el comprobante térmico de un pago de máquina")
    @GetMapping(value = "/comprobante-pago-maquina/{idPago}", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> maquina(@PathVariable Long idPago) {
        try {
            return pdf(comprobantes.generarComprobanteMaquina(idPago), "comprobante_pago_maquina_" + idPago + ".pdf");
        } catch (JRException error) {
            log.error("No se pudo generar el comprobante del pago de máquina {}", idPago, error);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo generar el comprobante de pago");
        }
    }

    private ResponseEntity<byte[]> pdf(byte[] contenido, String nombre) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(nombre).build().toString())
                .body(contenido);
    }
}
