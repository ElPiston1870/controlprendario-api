package control.prendario.service;

import control.prendario.DTO.FiltrosListado;
import control.prendario.controller.ConsultaListadoController;
import control.prendario.controller.ConsultaPagoController;
import control.prendario.controller.ComprobantePagoController;
import control.prendario.model.*;
import control.prendario.repository.ClienteRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.http.converter.ByteArrayHttpMessageConverter;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DataJpaTest(showSql = false, properties = {
        "spring.datasource.url=jdbc:h2:mem:listados;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "logging.level.root=WARN", "logging.level.org.hibernate.SQL=OFF",
        "logging.level.org.hibernate.stat=OFF",
        "logging.level.org.hibernate.engine.internal.StatisticalLoggingSessionEventListener=OFF",
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "spring.jpa.properties.hibernate.session_factory.statement_inspector=control.prendario.service.ConsultaListadoServiceTest$SqlInspector"
})
@ContextConfiguration(classes = ConsultaListadoServiceTest.Config.class)
class ConsultaListadoServiceTest {
    @Configuration
    @EntityScan(basePackageClasses = Cliente.class)
    @EnableJpaRepositories(basePackageClasses = ClienteRepository.class)
    @Import({ConsultaListadoService.class, ConsultaPagoService.class, ComprobantePagoService.class, ComprobantePagoRenderer.class})
    static class Config { }

    public static class SqlInspector implements StatementInspector {
        static final List<String> sentencias = new CopyOnWriteArrayList<>();
        @Override public String inspect(String sql) { sentencias.add(sql.toLowerCase()); return sql; }
    }

    @Autowired EntityManager em;
    @Autowired ConsultaListadoService consultas;
    @Autowired ConsultaPagoService consultaPagos;
    @Autowired ComprobantePagoService comprobantes;
    private MockMvc mvc;
    private Cliente ana;
    private Prestamo prestamo;
    private PrestamoMaquina maquina;
    private Pago pagoRegistrado;
    private PagoMaquina pagoMaquinaRegistrado;
    private final LocalDate fecha = LocalDate.of(2026, 12, 20);

    @BeforeEach
    void preparar() {
        ana = cliente("Ana Maria", "Perez Gomez", "10001");
        Cliente luis = cliente("Luis", "Lopez", "20002");
        cliente("Oferta%", "Literal_", "30003");
        for (int i = 0; i < 8; i++) cliente("Otro " + i, "Apellido", "4000" + i);
        Vehicle vehiculo = new Vehicle();
        vehiculo.setPlaca("ABC123");
        em.persist(vehiculo);
        prestamo = new Prestamo();
        prestamo.setCliente(ana);
        prestamo.setVehiculo(vehiculo);
        prestamo.setMontoPrestamo(new BigDecimal("1000000"));
        prestamo.setCapitalPagado(new BigDecimal("50000"));
        prestamo.setInteresPendiente(new BigDecimal("75000"));
        em.persist(prestamo);
        prestamo.setFechaPrestamo(fecha.atTime(23, 59, 59));
        prestamo.setFechaVencimiento(fecha.plusMonths(3).atTime(15, 0));
        Prestamo otro = new Prestamo();
        otro.setCliente(luis);
        otro.setMontoPrestamo(new BigDecimal("2000000"));
        otro.setEstadoPrestamo(EstadoPrestamo.PAGADO);
        em.persist(otro);
        otro.setFechaPrestamo(fecha.plusDays(1).atStartOfDay());
        maquina = new PrestamoMaquina();
        maquina.setCliente(ana);
        maquina.setTipoMaquina("MOTOSIERRA");
        maquina.setMarcaMaquina("STIHL");
        maquina.setMontoPrestamo(new BigDecimal("500000"));
        em.persist(maquina);
        maquina.setFechaPrestamo(fecha.atTime(12, 0));
        maquina.setFechaVencimiento(fecha.plusMonths(3));
        pagoRegistrado = pago(prestamo, fecha.atTime(8, 15, 30), Pago.MetodoPago.EFECTIVO);
        pagoRegistrado.setObservaciones("Abono registrado en caja.\nReferencia: 12345");
        pago(prestamo, fecha.atTime(23, 59, 59), Pago.MetodoPago.TRANSFERENCIA);
        pago(otro, fecha.plusDays(1).atStartOfDay(), Pago.MetodoPago.TARJETA);
        PagoMaquina pagoMaquina = new PagoMaquina();
        pagoMaquina.setPrestamoMaquina(maquina);
        pagoMaquina.setMontoPagado(new BigDecimal("10000"));
        pagoMaquina.setTipoPago(Pago.TipoPago.INTERES);
        pagoMaquina.setMetodoPago(Pago.MetodoPago.EFECTIVO);
        em.persist(pagoMaquina);
        pagoMaquinaRegistrado = pagoMaquina;
        pagoMaquina.setFechaPago(fecha.atTime(18, 0));
        for (int i = 0; i < 12; i++) {
            Movimiento movimiento = new Movimiento();
            movimiento.setMonto(BigDecimal.TEN);
            movimiento.setTipoMovimiento(i % 2 == 0 ? Movimiento.TipoMovimiento.ENTRADA : Movimiento.TipoMovimiento.SALIDA);
            em.persist(movimiento);
            movimiento.setFechaMovimiento(fecha.plusDays(i % 2).atTime(12, 0));
        }
        em.flush();
        // fechaPrestamo de máquinas es updatable=false; establecer la fecha histórica solo en la fixture.
        em.createNativeQuery("update prestamos_maquinas set fecha_prestamo = :fecha where id_prestamo_maquina = :id")
                .setParameter("fecha", fecha.atTime(12, 0)).setParameter("id", maquina.getIdPrestamoMaquina())
                .executeUpdate();
        em.clear();
        SqlInspector.sentencias.clear();
        em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics().clear();
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        mvc = MockMvcBuilders.standaloneSetup(new ConsultaListadoController(consultas), new ConsultaPagoController(consultaPagos),
                        new ComprobantePagoController(comprobantes))
                .setMessageConverters(new ByteArrayHttpMessageConverter(), new MappingJackson2HttpMessageConverter(mapper)).build();
    }

    @Test void paginaEnSqlConConteoYOrdenEstable() {
        FiltrosListado filtros = new FiltrosListado();
        filtros.setSize(5);
        var primera = consultas.clientes(filtros);
        filtros.setPage(1);
        var segunda = consultas.clientes(filtros);
        assertThat(primera.content()).hasSize(5);
        assertThat(primera.totalElements()).isEqualTo(11);
        assertThat(primera.totalPages()).isEqualTo(3);
        assertThat(segunda.number()).isEqualTo(1);
        assertThat(segunda.content()).extracting(Cliente::getIdCliente)
                .doesNotContainAnyElementsOf(primera.content().stream().map(Cliente::getIdCliente).toList());
        assertThat(primera.content()).extracting(Cliente::getIdCliente).isSortedAccordingTo(java.util.Comparator.reverseOrder());
        assertThat(SqlInspector.sentencias).anyMatch(sql -> sql.contains("offset") && sql.contains("fetch first"));
        assertThat(SqlInspector.sentencias).anyMatch(sql -> sql.contains("count("));
    }

    @Test void nombreCompletoYDocumentoSeCombinan() {
        FiltrosListado filtros = new FiltrosListado();
        filtros.setNombre("  aNA   pEREZ  ");
        filtros.setNumeroDocumento("100");
        assertThat(consultas.clientes(filtros).content()).extracting(Cliente::getIdCliente).containsExactly(ana.getIdCliente());
        filtros.setNumeroDocumento("200");
        assertThat(consultas.clientes(filtros).totalElements()).isZero();
    }

    @Test void terminoGeneralBuscaNombreApellidoODocumento() {
        FiltrosListado filtros = new FiltrosListado();
        filtros.setTermino("perez ana");
        assertThat(consultas.clientes(filtros).totalElements()).isEqualTo(1);
        filtros.setTermino("20002");
        assertThat(consultas.clientes(filtros).content()).extracting(Cliente::getNombres).containsExactly("Luis");
    }

    @Test void porcentajesYGuionesBajosSeBuscanLiteralmente() {
        FiltrosListado filtros = new FiltrosListado();
        filtros.setNombre("%");
        assertThat(consultas.clientes(filtros).totalElements()).isEqualTo(1);
        filtros.setNombre("_");
        assertThat(consultas.clientes(filtros).totalElements()).isEqualTo(1);
    }

    @Test void prestamosFiltranAntesDePaginarSinCambiarImportes() {
        FiltrosListado filtros = new FiltrosListado();
        filtros.setSize(1);
        filtros.setNombreCliente("Ana Perez");
        filtros.setEstado(EstadoPrestamo.ACTIVO);
        filtros.setFechaCreacion(fecha);
        filtros.setFechaVencimiento(fecha.plusMonths(3));
        var pagina = consultas.prestamos(filtros);
        assertThat(pagina.totalElements()).isEqualTo(1);
        assertThat(pagina.content().get(0).getIdPrestamo()).isEqualTo(prestamo.getIdPrestamo());
        assertThat(pagina.content().get(0).getInteresPendiente()).isEqualByComparingTo("75000");
        assertThat(pagina.content().get(0).getCapitalPagado()).isEqualByComparingTo("50000");
        assertThat(em.getEntityManagerFactory().getPersistenceUnitUtil().isLoaded(pagina.content().get(0), "cliente")).isTrue();
    }

    @Test void prestamosBuscanPlacaNumeroYDocumento() {
        FiltrosListado filtros = new FiltrosListado();
        filtros.setTermino("abc123");
        assertThat(consultas.prestamos(filtros).totalElements()).isEqualTo(1);
        filtros.setTermino("10001");
        assertThat(consultas.prestamos(filtros).totalElements()).isEqualTo(1);
        filtros.setTermino(null);
        filtros.setNumeroPrestamo(prestamo.getIdPrestamo().toString());
        assertThat(consultas.prestamos(filtros).content()).extracting(Prestamo::getIdPrestamo).contains(prestamo.getIdPrestamo());
    }

    @Test void maquinasBuscanMarcaYFiltranFechaLocalSinHoras() {
        FiltrosListado filtros = new FiltrosListado();
        filtros.setTermino("stihl ana");
        filtros.setFechaCreacion(fecha);
        filtros.setFechaVencimiento(fecha.plusMonths(3));
        assertThat(consultas.maquinas(filtros).content()).extracting(PrestamoMaquina::getIdPrestamoMaquina).containsExactly(maquina.getIdPrestamoMaquina());
    }

    @Test void pagosCombinanClienteFechaTipoYMetodo() {
        FiltrosListado filtros = new FiltrosListado();
        filtros.setNombreCliente("Ana Perez");
        filtros.setFechaPago(fecha);
        filtros.setTipoPago(Pago.TipoPago.INTERES);
        filtros.setMetodoPago(Pago.MetodoPago.TRANSFERENCIA);
        assertThat(consultas.pagos(filtros).totalElements()).isEqualTo(1);
        filtros.setMetodoPago(null);
        assertThat(consultas.pagos(filtros).totalElements()).isEqualTo(2);
        filtros.setNombreCliente("Luis");
        assertThat(consultas.pagos(filtros).content()).isEmpty();
    }

    @Test void pagosDeMaquinasConservanDatosDelCliente() {
        FiltrosListado filtros = new FiltrosListado();
        filtros.setNombreCliente("10001");
        filtros.setFechaPago(fecha);
        filtros.setTipoPago(Pago.TipoPago.INTERES);
        filtros.setMetodoPago(Pago.MetodoPago.EFECTIVO);
        var pagina = consultas.pagosMaquina(filtros);
        assertThat(pagina.totalElements()).isEqualTo(1);
        assertThat(pagina.content().get(0).getPrestamoMaquina().getCliente().getNombres()).isEqualTo("Ana Maria");
    }

    @Test void movimientosPaginanYFiltran() {
        FiltrosListado filtros = new FiltrosListado();
        filtros.setSize(2);
        filtros.setTipoMovimiento(Movimiento.TipoMovimiento.ENTRADA);
        filtros.setFechaMovimiento(fecha);
        var pagina = consultas.movimientos(filtros);
        assertThat(pagina.totalElements()).isEqualTo(6);
        assertThat(pagina.content()).hasSize(2);
        assertThat(pagina.totalPages()).isEqualTo(3);
    }

    @Test void consultasNoEscribenNiCalculanIntereses() throws Exception {
        FiltrosListado filtros = new FiltrosListado();
        consultas.clientes(filtros); consultas.prestamos(filtros); consultas.maquinas(filtros);
        consultas.pagos(filtros); consultas.pagosMaquina(filtros); consultas.movimientos(filtros);
        consultaPagos.obtenerPago(pagoRegistrado.getIdPago());
        consultaPagos.obtenerPagoMaquina(pagoMaquinaRegistrado.getIdPagoMaquina());
        comprobantes.generarComprobanteVehiculo(pagoRegistrado.getIdPago());
        comprobantes.generarComprobanteMaquina(pagoMaquinaRegistrado.getIdPagoMaquina());
        em.flush();
        var estadisticas = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        assertThat(estadisticas.getEntityInsertCount()).isZero();
        assertThat(estadisticas.getEntityUpdateCount()).isZero();
        assertThat(estadisticas.getEntityDeleteCount()).isZero();
    }

    @Test void validaLimitesDePagina() {
        FiltrosListado filtros = new FiltrosListado();
        filtros.setPage(-1);
        assertThatThrownBy(() -> consultas.clientes(filtros)).isInstanceOf(ResponseStatusException.class);
        filtros.setPage(0); filtros.setSize(101);
        assertThatThrownBy(() -> consultas.prestamos(filtros)).isInstanceOf(ResponseStatusException.class);
        filtros.setSize(0);
        assertThatThrownBy(() -> consultas.movimientos(filtros)).isInstanceOf(ResponseStatusException.class);
    }

    @Test void contratoHttpIncluyeMetadatosYValidaParametros() throws Exception {
        mvc.perform(get("/api/clientes/pagina").param("size", "5").param("page", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.number").value(1)).andExpect(jsonPath("$.totalElements").value(11));
        mvc.perform(get("/api/prestamos/vehiculos/pagina").param("estado", "INVALIDO"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/pagos/pagina").param("fechaPago", "ayer"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/clientes/pagina").param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    @Test void serializaPagosConSuPrestamoSinConsultasExtra() throws Exception {
        mvc.perform(get("/api/pagos/pagina").param("nombreCliente", "Ana Perez"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].prestamo.cliente.nombres").value("Ana Maria"));
        mvc.perform(get("/api/pagos/maquina/pagina"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].prestamoMaquina.cliente.nombres").value("Ana Maria"));
    }

    private Cliente cliente(String nombre, String apellido, String documento) {
        Cliente cliente = new Cliente();
        cliente.setNombres(nombre); cliente.setApellidos(apellido); cliente.setNumeroDocumento(documento);
        em.persist(cliente);
        return cliente;
    }

    @Test void detalleDePagoIncluyeImporteFechaObservacionesYPrestamo() throws Exception {
        mvc.perform(get("/api/pagos/{id}", pagoRegistrado.getIdPago()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPago").value(pagoRegistrado.getIdPago()))
                .andExpect(jsonPath("$.montoPagado").value(10))
                .andExpect(jsonPath("$.tipoPago").value("INTERES"))
                .andExpect(jsonPath("$.metodoPago").value("EFECTIVO"))
                .andExpect(jsonPath("$.observaciones").value("Abono registrado en caja.\nReferencia: 12345"))
                .andExpect(jsonPath("$.prestamo.idPrestamo").value(prestamo.getIdPrestamo()))
                .andExpect(jsonPath("$.prestamo.cliente.nombres").value("Ana Maria"))
                .andExpect(jsonPath("$.prestamo.vehiculo.placa").value("ABC123"));
        assertThat(consultaPagos.obtenerPago(pagoRegistrado.getIdPago()).getFechaPago())
                .isEqualTo(fecha.atTime(8, 15, 30));
    }

    @Test void detalleDeMaquinaUsaSuPropioIdentificadorYRelacion() throws Exception {
        mvc.perform(get("/api/pagos-maquinas/{id}", pagoMaquinaRegistrado.getIdPagoMaquina()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPagoMaquina").value(pagoMaquinaRegistrado.getIdPagoMaquina()))
                .andExpect(jsonPath("$.montoPagado").value(10000))
                .andExpect(jsonPath("$.prestamoMaquina.idPrestamoMaquina").value(maquina.getIdPrestamoMaquina()))
                .andExpect(jsonPath("$.prestamoMaquina.cliente.numeroDocumento").value("10001"))
                .andExpect(jsonPath("$.prestamoMaquina.tipoMaquina").value("MOTOSIERRA"))
                .andExpect(jsonPath("$.prestamo").doesNotExist());
    }

    @Test void detallesResponden404SiNoExistenY400SiElIdEsInvalido() throws Exception {
        mvc.perform(get("/api/pagos/999999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/pagos-maquinas/999999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/pagos/0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/pagos-maquinas/-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/pagos/no-numerico")).andExpect(status().isBadRequest());
    }

    @Test void detalleCargaClienteYPrestamoEnUnaConsulta() {
        Pago pago = consultaPagos.obtenerPago(pagoRegistrado.getIdPago());
        assertThat(pago.getPrestamo().getCliente().getNombres()).isEqualTo("Ana Maria");
        assertThat(pago.getPrestamo().getVehiculo().getPlaca()).isEqualTo("ABC123");
        assertThat(SqlInspector.sentencias.stream().filter(sql -> sql.startsWith("select")).count()).isEqualTo(1);
        SqlInspector.sentencias.clear();
        PagoMaquina pagoMaquina = consultaPagos.obtenerPagoMaquina(pagoMaquinaRegistrado.getIdPagoMaquina());
        assertThat(pagoMaquina.getPrestamoMaquina().getCliente().getNumeroDocumento()).isEqualTo("10001");
        assertThat(SqlInspector.sentencias.stream().filter(sql -> sql.startsWith("select")).count()).isEqualTo(1);
    }

    @Test void comprobanteVehiculoEsPdfInlineConElIdDelPago() throws Exception {
        byte[] pdf = mvc.perform(get("/api/reportes/comprobante-pago/{id}", pagoRegistrado.getIdPago()))
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline")))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("vehiculo_" + pagoRegistrado.getIdPago())))
                .andReturn().getResponse().getContentAsByteArray();
        com.lowagie.text.pdf.PdfReader lector = new com.lowagie.text.pdf.PdfReader(pdf);
        try {
            assertThat(new com.lowagie.text.pdf.parser.PdfTextExtractor(lector).getTextFromPage(1))
                    .contains("Ana Maria Perez Gomez", "08:15:30", "$10 COP", "Interés", "Referencia: 12345");
        } finally { lector.close(); }
    }

    @Test void comprobanteMaquinaUsaSuPagoYSuGarantia() throws Exception {
        byte[] pdf = mvc.perform(get("/api/reportes/comprobante-pago-maquina/{id}", pagoMaquinaRegistrado.getIdPagoMaquina()))
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse().getContentAsByteArray();
        com.lowagie.text.pdf.PdfReader lector = new com.lowagie.text.pdf.PdfReader(pdf);
        try {
            assertThat(new com.lowagie.text.pdf.parser.PdfTextExtractor(lector).getTextFromPage(1))
                    .contains("Pago de máquina", "MOTOSIERRA", "STIHL", "$10.000 COP", "18:00:00");
        } finally { lector.close(); }
    }

    @Test void comprobantesConservan404Y400SinGenerarUnPdfVacio() throws Exception {
        mvc.perform(get("/api/reportes/comprobante-pago/999999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/reportes/comprobante-pago-maquina/999999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/reportes/comprobante-pago/0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/reportes/comprobante-pago-maquina/-1")).andExpect(status().isBadRequest());
    }

    private Pago pago(Prestamo prestamo, LocalDateTime fecha, Pago.MetodoPago metodo) {
        Pago pago = new Pago();
        pago.setPrestamo(prestamo); pago.setMontoPagado(BigDecimal.TEN);
        pago.setTipoPago(Pago.TipoPago.INTERES); pago.setMetodoPago(metodo);
        em.persist(pago); pago.setFechaPago(fecha);
        return pago;
    }
}
