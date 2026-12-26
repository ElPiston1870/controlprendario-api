package control.prendario.controller;

import control.prendario.DTO.FiltrosListado;
import control.prendario.DTO.PaginaRespuesta;
import control.prendario.model.*;
import control.prendario.service.ConsultaListadoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Consultas paginadas", description = "Filtros combinables. page empieza en 0; size entre 1 y 100.")
public class ConsultaListadoController {
    private final ConsultaListadoService consultas;

    @Operation(summary = "Consultar una página de clientes")
    @GetMapping("/clientes/pagina")
    public PaginaRespuesta<Cliente> clientes(@ParameterObject @ModelAttribute FiltrosListado filtros) {
        return consultas.clientes(filtros);
    }

    @Operation(summary = "Consultar una página de préstamos de vehículos")
    @GetMapping("/prestamos/vehiculos/pagina")
    public PaginaRespuesta<Prestamo> prestamos(@ParameterObject @ModelAttribute FiltrosListado filtros) {
        return consultas.prestamos(filtros);
    }

    @Operation(summary = "Consultar una página de préstamos de máquinas")
    @GetMapping("/prestamos/maquinas/pagina")
    public PaginaRespuesta<PrestamoMaquina> maquinas(@ParameterObject @ModelAttribute FiltrosListado filtros) {
        return consultas.maquinas(filtros);
    }

    @Operation(summary = "Consultar una página de pagos de vehículos")
    @GetMapping("/pagos/pagina")
    public PaginaRespuesta<Pago> pagos(@ParameterObject @ModelAttribute FiltrosListado filtros) {
        return consultas.pagos(filtros);
    }

    @Operation(summary = "Consultar una página de pagos de máquinas")
    @GetMapping("/pagos/maquina/pagina")
    public PaginaRespuesta<PagoMaquina> pagosMaquina(@ParameterObject @ModelAttribute FiltrosListado filtros) {
        return consultas.pagosMaquina(filtros);
    }

    @Operation(summary = "Consultar una página de movimientos")
    @GetMapping("/movimientos/pagina")
    public PaginaRespuesta<Movimiento> movimientos(@ParameterObject @ModelAttribute FiltrosListado filtros) {
        return consultas.movimientos(filtros);
    }
}
