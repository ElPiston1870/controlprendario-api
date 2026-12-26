package control.prendario.service;

import control.prendario.DTO.DatosComprobantePago;
import control.prendario.model.Cliente;
import control.prendario.model.Pago;
import control.prendario.model.PagoMaquina;
import control.prendario.model.Vehicle;
import lombok.RequiredArgsConstructor;
import net.sf.jasperreports.engine.JRException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ComprobantePagoService {
    private final ConsultaPagoService consultas;
    private final ComprobantePagoRenderer renderer;

    public byte[] generarComprobanteVehiculo(Long idPago) throws JRException {
        Pago pago = consultas.obtenerPago(idPago);
        var prestamo = pago.getPrestamo();
        Cliente cliente = prestamo.getCliente();
        Vehicle vehiculo = prestamo.getVehiculo();
        String garantia = vehiculo == null ? null : unir(" · ",
                vehiculo.getTipoVehiculo() == null ? null : switch (vehiculo.getTipoVehiculo()) {
                    case AUTOMOVIL -> "Automóvil";
                    case MOTOCICLETA -> "Motocicleta";
                    case CAMIONETA -> "Camioneta";
                    case CAMION -> "Camión";
                }, unir(" ", vehiculo.getMarca(), vehiculo.getLinea()), vehiculo.getPlaca());
        return renderer.generarPdf(new DatosComprobantePago(pago.getIdPago(), prestamo.getIdPrestamo(),
                "Pago de vehículo", pago.getFechaPago(), pago.getMontoPagado(), nombre(cliente), documento(cliente),
                garantia, tipoPago(pago.getTipoPago()), metodoPago(pago.getMetodoPago()), pago.getObservaciones()));
    }

    public byte[] generarComprobanteMaquina(Long idPago) throws JRException {
        PagoMaquina pago = consultas.obtenerPagoMaquina(idPago);
        var prestamo = pago.getPrestamoMaquina();
        Cliente cliente = prestamo.getCliente();
        return renderer.generarPdf(new DatosComprobantePago(pago.getIdPagoMaquina(), prestamo.getIdPrestamoMaquina(),
                "Pago de máquina", pago.getFechaPago(), pago.getMontoPagado(), nombre(cliente), documento(cliente),
                unir(" · ", prestamo.getTipoMaquina(), prestamo.getMarcaMaquina()),
                tipoPago(pago.getTipoPago()), metodoPago(pago.getMetodoPago()), pago.getObservaciones()));
    }

    private static String nombre(Cliente cliente) {
        return cliente == null ? null : unir(" ", cliente.getNombres(), cliente.getApellidos());
    }

    private static String documento(Cliente cliente) {
        if (cliente == null) return null;
        String tipo = switch (String.valueOf(cliente.getTipoDocumento())) {
            case "CEDULA" -> "C.C.";
            case "DNI" -> "DNI";
            case "PASAPORTE" -> "Pasaporte";
            default -> null;
        };
        return unir(" ", tipo, cliente.getNumeroDocumento());
    }

    private static String tipoPago(Pago.TipoPago tipo) {
        return tipo == null ? null : switch (tipo) {
            case CAPITAL -> "Capital";
            case INTERES -> "Interés";
            case MORA -> "Mora";
        };
    }

    private static String metodoPago(Pago.MetodoPago metodo) {
        return metodo == null ? null : switch (metodo) {
            case EFECTIVO -> "Efectivo";
            case TRANSFERENCIA -> "Transferencia";
            case TARJETA -> "Tarjeta";
        };
    }

    private static String unir(String separador, String... valores) {
        return Arrays.stream(valores).filter(valor -> valor != null && !valor.isBlank())
                .map(String::trim).collect(Collectors.joining(separador));
    }
}
