# Comprobante de pago térmico — diseño moderno

En el detalle de cada pago, **Generar comprobante** abre un PDF en una pestaña nueva, donde se puede imprimir o guardar con el visor del navegador. Está disponible para pagos de vehículos y de máquinas.

## Flujo desde un préstamo

**Agregar pago** en un préstamo de vehículo abre `/pagos/nuevo?prestamoId={id}`; en una máquina abre `/pagos/new?prestamoId={id}`. El formulario consulta ese préstamo y selecciona su información automáticamente. El contexto está en la URL, por lo que también funciona al recargar o abrir un enlace directo. Si la precarga falla, no se envía un pago sin selección y se puede buscar otro préstamo manualmente.

Al registrar el pago, se usa el identificador devuelto en la respuesta del POST (`idPago` o `idPagoMaquina`) para abrir `/pagos/ver/{id}` o `/pagos/maquina/ver/{id}`. No se consulta el último identificador global ni se usa el identificador del préstamo como si fuera el del pago. El usuario decide desde el detalle si genera el comprobante; no se imprime ni se abre un PDF automáticamente al guardar.

La precarga no establece un monto ni un tipo de pago, y conserva las validaciones existentes sobre capital e intereses pendientes. Abrir el formulario desde el listado de pagos sin `prestamoId` conserva la búsqueda manual.

## Formato e impresión

- Rollo de referencia: **80 mm**. El PDF mide 227 puntos de ancho, aproximadamente 80 mm.
- Márgenes laterales de 12 puntos; contenido útil de unos 72 mm.
- Negro sobre blanco, logo monocromático, sin fondos ni bloques de color.
- El valor recibido aparece al principio, seguido de cliente, documento, préstamo, garantía, tipo de pago, método y observaciones.
- La fecha es la del pago registrado; reimprimir no cambia su fecha ni genera un número nuevo.
- La altura se ajusta al contenido. Los textos largos se expanden sin recortarse.
- El PDF solicita impresión sin escalado. En el diálogo del visor, seleccionar la ticketera, papel de 80 mm y **tamaño real / 100 %**, sin ajuste a carta o A4.

El formato de 58 mm requiere adaptar las medidas de la plantilla; no basta con reducir toda la impresión, ya que se pierde legibilidad. El reporte no muestra ni recalcula saldos o intereses actuales.

## Backend

| Solicitud GET | Comprobante |
| --- | --- |
| `/api/reportes/comprobante-pago/{idPago}` | Pago de vehículo |
| `/api/reportes/comprobante-pago-maquina/{idPago}` | Pago de máquina |

Los identificadores son los del pago, no los del préstamo. Se usa el mismo identificador que aparece en la vista de detalle.

La respuesta es `application/pdf` con `Content-Disposition: inline` y un nombre de archivo que distingue el tipo y el identificador. HTTP 404 indica pago inexistente; HTTP 400 indica identificador inválido.

`ComprobantePagoService` consulta mediante `ConsultaPagoService` dentro de una transacción de solo lectura. `ComprobantePagoRenderer` compila `src/main/resources/reportes/comprobante_pago.jrxml` una sola vez al iniciar y reutiliza el reporte compilado. No hay que generar ni sincronizar manualmente un archivo `.jasper`. La plantilla se puede editar en Jaspersoft Studio.

El frontend usa `ReporteService.generarComprobantePago` y `ComprobantePagoButtonComponent`. Reserva la pestaña al pulsar el botón para evitar el bloqueo de ventanas emergentes, muestra el estado de carga y permite reintentar errores. Las URLs temporales se liberan después de dar tiempo al visor para cargar el documento.

## Ejemplo y comprobación

[PDF de ejemplo con datos ficticios](ejemplos/comprobante_moderno_vehiculo.pdf).

```powershell
.\mvnw.cmd test
```

Las pruebas generan PDF reales y verifican el ancho, la altura, el texto, los montos con centavos, las observaciones largas, las respuestas HTTP y la ausencia de escrituras. Los ejemplos de revisión se regeneran en `target/comprobantes/`. La base de datos de las pruebas es H2 en memoria.

Tras actualizar el código, **reiniciar el backend** para que Spring registre las rutas nuevas y compile el Jasper. Una instancia Java que estaba abierta antes de los cambios no incorpora automáticamente los controladores nuevos. No se requiere una migración de base de datos.

## Logo utilizado

El recurso final está guardado dentro del proyecto en `src/main/resources/reportes/logo_ticket.png`. Se preparó con la herramienta integrada de **imagegen**, usando el logo existente `LOGO-ELPISTON.png` como referencia. El recurso conserva fondo transparente y primer plano negro.

Prompt utilizado:

> Edit the referenced existing EL PISTON logo for direct thermal printing. Preserve exactly the existing layout, type shapes, accented text EL PISTÓN, piston silhouette, contours and proportions. Change every visible foreground part, including the blue piston and dark lettering, to pure solid black (#000000). Preserve the transparent background. The result must be a clean compact monochrome logo, without gray, shadows, gradients, textures, new words, new shapes or any other alteration. Crop tightly around the logo with a small transparent safety margin. This is a print production asset, not a mockup or a receipt.
