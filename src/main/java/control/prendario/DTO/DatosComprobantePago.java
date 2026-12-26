package control.prendario.DTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Datos del pago registrado. No incluye saldos calculados ni modificaciones financieras. */
public record DatosComprobantePago(Long idPago, Long idPrestamo, String clasePrestamo,
                                    LocalDateTime fechaPago, BigDecimal montoPagado,
                                    String cliente, String documento, String garantia,
                                    String tipoPago, String metodoPago, String observaciones) { }
