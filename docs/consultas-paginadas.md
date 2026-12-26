# Consultas paginadas

El frontend usa estos endpoints de lectura. El filtrado, el orden y la paginación se ejecutan en SQL mediante Spring Data JPA. No invocan los servicios de intereses, pagos ni modificaciones de préstamos.

| Ruta GET | Filtros |
| --- | --- |
| `/api/clientes/pagina` | `nombre`, `numeroDocumento`, `termino` |
| `/api/prestamos/vehiculos/pagina` | `numeroPrestamo`, `nombreCliente`, `fechaCreacion`, `fechaVencimiento`, `estado`, `termino`, `numeroDocumento` |
| `/api/prestamos/maquinas/pagina` | Los mismos filtros de préstamos |
| `/api/pagos/pagina` | `nombreCliente`, `fechaPago`, `tipoPago`, `metodoPago` |
| `/api/pagos/maquina/pagina` | Los mismos filtros de pagos |
| `/api/movimientos/pagina` | `tipoMovimiento`, `fechaMovimiento` |

Todas las rutas aceptan `page` (desde 0, por defecto 0) y `size` (entre 1 y 100, por defecto 10). El orden es por identificador descendente para evitar cambios de orden entre páginas. Una página fuera del rango devuelve contenido vacío con el total real; la interfaz vuelve a la última página existente si corresponde.

Ejemplo:

```http
GET /api/prestamos/vehiculos/pagina?page=0&size=10&nombreCliente=Ana%20Perez&estado=ACTIVO
```

```json
{
  "content": [],
  "number": 0,
  "size": 10,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

Los filtros se combinan con AND. Las búsquedas de clientes reconocen palabras de nombres y apellidos sin distinguir mayúsculas; los campos generales también buscan documentos. Los caracteres `%` y `_` se tratan como texto literal. El término general de préstamos también permite buscar su número y, según el tipo, placa o marca/tipo de máquina.

Las fechas usan `YYYY-MM-DD`. Para campos con hora se consulta desde el inicio del día inclusive hasta el inicio del siguiente día exclusive, sin conversiones de zona horaria en el navegador. Los valores de estado, tipo y método de pago conservan los enums existentes. Los parámetros inválidos devuelven HTTP 400.

Los autocompletados solicitan la primera página de hasta 10 coincidencias. Los listados permiten seguir navegando por todas las coincidencias. Las rutas anteriores se conservan por compatibilidad, pero las tablas y los buscadores activos ya no dependen de las respuestas completas.

## Validación

```powershell
.\mvnw.cmd test
```

Las pruebas usan una base H2 en memoria y repositorios reales, sin arrancar los planificadores ni conectar con la base de datos remota. Cubren el límite aplicado en SQL, conteos, filtros combinados, fechas, serialización y ausencia de escrituras durante las consultas.

Para aplicar el cambio se deben actualizar tanto el backend como el frontend, porque la interfaz consume las nuevas rutas `/pagina`. No se necesita una migración del esquema.

## Detalle de pagos

Las siguientes rutas consultan un único pago por su identificador, incluyendo su préstamo, cliente y garantía:

- `GET /api/pagos/{id}`: pagos de vehículos (`idPago`).
- `GET /api/pagos-maquinas/{id}`: pagos de máquinas (`idPagoMaquina`).

Devuelven HTTP 404 si el pago no existe y HTTP 400 si el identificador es inválido. El identificador del pago es independiente del identificador del préstamo y del de la otra tabla de pagos. Las consultas no ejecutan los servicios de registro de pagos ni de cálculo de intereses.

En el frontend, el ojo abre `/pagos/ver/{id}` o `/pagos/maquina/ver/{id}`. Tanto la tabla como el detalle incluyen un enlace independiente al préstamo relacionado. El detalle puede abrirse directamente o recargarse sin depender de datos guardados en el navegador.
