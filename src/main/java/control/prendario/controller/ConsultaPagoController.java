package control.prendario.controller;

import control.prendario.model.Pago;
import control.prendario.model.PagoMaquina;
import control.prendario.service.ConsultaPagoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Detalle de pagos")
@SecurityRequirement(name = "JWT")
public class ConsultaPagoController {
    private final ConsultaPagoService consultas;

    @Operation(summary = "Consultar un pago de vehículo con su préstamo y cliente")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Pago encontrado"),
            @ApiResponse(responseCode = "404", description = "Pago no encontrado"),
            @ApiResponse(responseCode = "400", description = "Identificador inválido")})
    @GetMapping("/pagos/{id}")
    public Pago obtenerPago(@PathVariable Long id) {
        return consultas.obtenerPago(id);
    }

    @Operation(summary = "Consultar un pago de máquina con su préstamo y cliente")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Pago encontrado"),
            @ApiResponse(responseCode = "404", description = "Pago no encontrado"),
            @ApiResponse(responseCode = "400", description = "Identificador inválido")})
    @GetMapping("/pagos-maquinas/{id}")
    public PagoMaquina obtenerPagoMaquina(@PathVariable Long id) {
        return consultas.obtenerPagoMaquina(id);
    }
}
