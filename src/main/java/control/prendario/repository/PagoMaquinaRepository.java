package control.prendario.repository;

import control.prendario.model.Pago;
import control.prendario.model.PagoMaquina;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface PagoMaquinaRepository extends JpaRepository<PagoMaquina, Long>, JpaSpecificationExecutor<PagoMaquina> {

    @Override
    @EntityGraph(attributePaths = {"prestamoMaquina.cliente"})
    Page<PagoMaquina> findAll(Specification<PagoMaquina> consulta, Pageable pageable);

    @EntityGraph(attributePaths = {"prestamoMaquina.cliente"})
    Optional<PagoMaquina> findByIdPagoMaquina(Long idPagoMaquina);

    List<PagoMaquina> findByPrestamoMaquinaIdPrestamoMaquinaOrderByFechaPagoDesc(Long idPrestamoMaquina);

    @Query("SELECT SUM(p.montoPagado) FROM PagoMaquina p " +
            "WHERE p.prestamoMaquina.idPrestamoMaquina = :idPrestamoMaquina " +
            "AND p.tipoPago = :tipoPago")
    BigDecimal sumMontoPagadoByPrestamoAndTipoPago(Long idPrestamoMaquina, Pago.TipoPago tipoPago);

    @Query("SELECT SUM(p.montoPagado) FROM PagoMaquina p WHERE  p.tipoPago = :tipoPago")
    BigDecimal sumMontoPagadoByTipoPago(Pago.TipoPago tipoPago);

    @Query("SELECT DISTINCT p FROM PagoMaquina p " +
            "LEFT JOIN FETCH p.prestamoMaquina pr " +
            "LEFT JOIN FETCH pr.cliente " +
            "ORDER BY p.fechaPago DESC")
    List<PagoMaquina> findAllPagosWithDetails();

    @Query("SELECT COALESCE(SUM(p.montoPagado), 0) FROM PagoMaquina p")
    BigDecimal sumTotalPagos();

}
