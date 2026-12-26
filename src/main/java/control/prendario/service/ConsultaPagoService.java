package control.prendario.service;

import control.prendario.model.Pago;
import control.prendario.model.PagoMaquina;
import control.prendario.repository.PagoMaquinaRepository;
import control.prendario.repository.PagoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Consulta el pago registrado sin ejecutar cálculos ni actualizar su préstamo. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConsultaPagoService {
    private final PagoRepository pagos;
    private final PagoMaquinaRepository pagosMaquina;

    public Pago obtenerPago(Long id) {
        validarId(id);
        return pagos.findByIdPago(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pago no encontrado"));
    }

    public PagoMaquina obtenerPagoMaquina(Long id) {
        validarId(id);
        return pagosMaquina.findByIdPagoMaquina(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pago de máquina no encontrado"));
    }

    private void validarId(Long id) {
        if (id == null || id < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El identificador del pago debe ser positivo");
        }
    }
}
