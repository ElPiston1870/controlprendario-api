package control.prendario.service;

import control.prendario.DTO.FiltrosListado;
import control.prendario.DTO.PaginaRespuesta;
import control.prendario.model.*;
import control.prendario.repository.*;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConsultaListadoService {
    private final ClienteRepository clientes;
    private final PrestamoRepository prestamos;
    private final PrestamoMaquinaRepository maquinas;
    private final PagoRepository pagos;
    private final PagoMaquinaRepository pagosMaquina;
    private final MovimientoRepository movimientos;

    public PaginaRespuesta<Cliente> clientes(FiltrosListado filtros) {
        Specification<Cliente> consulta = (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            textoCliente(condiciones, root, cb, filtros.getTermino(), true);
            textoCliente(condiciones, root, cb, filtros.getNombre(), false);
            contiene(condiciones, cb, root.get("numeroDocumento"), filtros.getNumeroDocumento());
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
        return PaginaRespuesta.de(clientes.findAll(consulta, pagina(filtros, "idCliente")));
    }

    public PaginaRespuesta<Prestamo> prestamos(FiltrosListado filtros) {
        return PaginaRespuesta.de(prestamos.findAll(consultaPrestamo(filtros, false),
                pagina(filtros, "idPrestamo")));
    }

    public PaginaRespuesta<PrestamoMaquina> maquinas(FiltrosListado filtros) {
        return PaginaRespuesta.de(maquinas.findAll(consultaPrestamo(filtros, true),
                pagina(filtros, "idPrestamoMaquina")));
    }

    public PaginaRespuesta<Pago> pagos(FiltrosListado filtros) {
        return PaginaRespuesta.de(pagos.findAll(consultaPago(filtros, "prestamo"),
                pagina(filtros, "idPago")));
    }

    public PaginaRespuesta<PagoMaquina> pagosMaquina(FiltrosListado filtros) {
        return PaginaRespuesta.de(pagosMaquina.findAll(consultaPago(filtros, "prestamoMaquina"),
                pagina(filtros, "idPagoMaquina")));
    }

    public PaginaRespuesta<Movimiento> movimientos(FiltrosListado filtros) {
        Specification<Movimiento> consulta = (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            igual(condiciones, cb, root.get("tipoMovimiento"), filtros.getTipoMovimiento());
            dia(condiciones, cb, root.get("fechaMovimiento"), filtros.getFechaMovimiento());
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
        return PaginaRespuesta.de(movimientos.findAll(consulta, pagina(filtros, "idMovimiento")));
    }

    private <T> Specification<T> consultaPrestamo(FiltrosListado filtros, boolean maquina) {
        return (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            var cliente = root.join("cliente", JoinType.LEFT);
            textoCliente(condiciones, cliente, cb, filtros.getNombreCliente(), true);
            contiene(condiciones, cb, cliente.get("numeroDocumento"), filtros.getNumeroDocumento());
            String id = maquina ? "idPrestamoMaquina" : "idPrestamo";
            contiene(condiciones, cb, root.get(id).as(String.class), filtros.getNumeroPrestamo());
            if (tieneTexto(filtros.getTermino())) {
                // Cada palabra debe coincidir con el cliente, número o garantía del préstamo.
                var garantia = maquina ? null : root.join("vehiculo", JoinType.LEFT);
                for (String palabra : palabras(filtros.getTermino())) {
                    List<Predicate> alternativas = new ArrayList<>();
                    alternativas.add(clienteCoincide(cliente, cb, palabra, true));
                    alternativas.add(like(cb, root.get(id).as(String.class), palabra));
                    if (maquina) {
                        alternativas.add(like(cb, root.get("tipoMaquina"), palabra));
                        alternativas.add(like(cb, root.get("marcaMaquina"), palabra));
                    } else {
                        alternativas.add(like(cb, garantia.get("placa"), palabra));
                    }
                    condiciones.add(cb.or(alternativas.toArray(Predicate[]::new)));
                }
            }
            dia(condiciones, cb, root.get("fechaPrestamo"), filtros.getFechaCreacion());
            if (maquina) {
                igual(condiciones, cb, root.get("fechaVencimiento"), filtros.getFechaVencimiento());
            } else {
                dia(condiciones, cb, root.get("fechaVencimiento"), filtros.getFechaVencimiento());
            }
            igual(condiciones, cb, root.get("estadoPrestamo"), filtros.getEstado());
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    private <T> Specification<T> consultaPago(FiltrosListado filtros, String relacion) {
        return (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (tieneTexto(filtros.getNombreCliente())) {
                textoCliente(condiciones, root.join(relacion).join("cliente", JoinType.LEFT),
                        cb, filtros.getNombreCliente(), true);
            }
            dia(condiciones, cb, root.get("fechaPago"), filtros.getFechaPago());
            igual(condiciones, cb, root.get("tipoPago"), filtros.getTipoPago());
            igual(condiciones, cb, root.get("metodoPago"), filtros.getMetodoPago());
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    private Pageable pagina(FiltrosListado filtros, String id) {
        if (filtros.getPage() < 0 || filtros.getSize() < 1 || filtros.getSize() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "page debe ser mayor o igual a 0 y size debe estar entre 1 y 100");
        }
        return PageRequest.of(filtros.getPage(), filtros.getSize(), Sort.by(Sort.Direction.DESC, id));
    }

    private static boolean tieneTexto(String texto) {
        return texto != null && !texto.isBlank();
    }

    private static String[] palabras(String texto) {
        return texto.trim().split("\\s+");
    }

    private static Predicate like(CriteriaBuilder cb, Expression<String> campo, String texto) {
        String literal = texto.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return cb.like(cb.lower(campo), "%" + literal + "%", '\\');
    }

    private static void contiene(List<Predicate> condiciones, CriteriaBuilder cb,
                                 Expression<String> campo, String texto) {
        if (tieneTexto(texto)) condiciones.add(like(cb, campo, texto));
    }

    private static Predicate clienteCoincide(From<?, ?> cliente, CriteriaBuilder cb,
                                             String palabra, boolean documento) {
        Predicate nombre = cb.or(like(cb, cliente.get("nombres"), palabra),
                like(cb, cliente.get("apellidos"), palabra));
        return documento ? cb.or(nombre, like(cb, cliente.get("numeroDocumento"), palabra)) : nombre;
    }

    private static void textoCliente(List<Predicate> condiciones, From<?, ?> cliente,
                                     CriteriaBuilder cb, String texto, boolean documento) {
        if (tieneTexto(texto)) {
            for (String palabra : palabras(texto)) {
                condiciones.add(clienteCoincide(cliente, cb, palabra, documento));
            }
        }
    }

    private static void igual(List<Predicate> condiciones, CriteriaBuilder cb,
                              Path<?> campo, Object valor) {
        if (valor != null) condiciones.add(cb.equal(campo, valor));
    }

    private static void dia(List<Predicate> condiciones, CriteriaBuilder cb,
                             Path<java.time.LocalDateTime> campo, LocalDate fecha) {
        if (fecha != null) {
            condiciones.add(cb.greaterThanOrEqualTo(campo, fecha.atStartOfDay()));
            condiciones.add(cb.lessThan(campo, fecha.plusDays(1).atStartOfDay()));
        }
    }
}
