package control.prendario.DTO;

import control.prendario.model.EstadoPrestamo;
import control.prendario.model.Movimiento;
import control.prendario.model.Pago;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Parámetros de consulta exclusivamente de lectura, sin cálculos financieros. */
@Data
public class FiltrosListado {
    private int page = 0;
    private int size = 10;
    private String termino;
    private String nombre;
    private String numeroDocumento;
    private String numeroPrestamo;
    private String nombreCliente;
    private EstadoPrestamo estado;
    private Pago.TipoPago tipoPago;
    private Pago.MetodoPago metodoPago;
    private Movimiento.TipoMovimiento tipoMovimiento;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaCreacion;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaVencimiento;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaPago;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaMovimiento;
}
