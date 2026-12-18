<!-- revisado y aprobado por Marcos Escobar -->
# Contrato SOAP que consume el cliente móvil Viajecitos

El cliente móvil se comunica con Aerolíneas Cóndor solo por SOAP. Este documento fija las operaciones, los parámetros y los campos de respuesta que lee el móvil, de modo que cualquier cambio en el servidor se pueda contrastar con lo que espera la aplicación. La fuente de las operaciones es `04. SERVIDOR/CAMBIOS_PARA_CLIENTES.md`.

- Namespace: `http://ws.condor.monster.edu.ec/`.
- URL base: `http://<IP>:8080/WS_CONDOR_JAVA_SOAP/`, que se define con la propiedad `servidor` de `gradle.properties` o con `-Pservidor=` al compilar. En el emulador, `10.0.2.2` apunta al equipo donde corre Payara.
- Estilo document/literal wrapped, como lo publica Metro. Los parámetros van sin namespace y cada respuesta llega dentro de `<return>`.
- Toda respuesta trae `estado` (`OK` o `ERROR`) y `mensaje`. El móvil muestra el `mensaje` de un ERROR tal como llega, porque el servidor ya usa los textos del ECUD.
- El cliente espera 15 segundos como máximo y no repite solo ninguna operación.
- Si el `mensaje` es «Sesión inválida o vencida» (o contiene «token»), el móvil borra la sesión local y pide iniciar sesión otra vez.
- Las fechas llegan en ISO 8601 (`2026-12-20` y `2026-12-20T17:00`) y los importes con punto decimal (`178.00`).

## Operaciones que usa la Fase 3

| Servicio y operación | Parámetros | Campos que lee el móvil si `estado = OK` |
|---|---|---|
| `LoginWebService.login` | `usuario`, `clave` | `token`, `usuario`, `tipo` (`CLIENTE` o `EMPLEADO`) |
| `LoginWebService.registrarCliente` | `cedula`, `nombres`, `correo`, `usuario`, `clave` | Solo `mensaje` («Cliente registrado»). Después el móvil llama a `login` con la misma clave |
| `LoginWebService.logout` | `token` | Nada; la sesión local se borra aunque el servidor no responda |
| `CiudadWebService.listarCiudades` | Ninguno | `ciudades` repetido: `codigo`, `nombre`, `provincia`, `pais`, `latitud`, `longitud` |
| `CiudadWebService.listarOficinasActivas` | Ninguno | `oficinas` repetido: `idOficina`, `nombre`, `direccion`, `ciudad`, `tipo` (`OFICINA` o `AEROPUERTO`), `horario`, `telefono`, `latitud`, `longitud` |
| `VueloWebService.buscarVuelosPorFecha` | `origen`, `destino`, `fecha` | `vuelos` repetido, ordenado por valor de mayor a menor (ver `VueloDTO`) |
| `VueloWebService.obtenerVueloMayorValor` | `origen`, `destino`, `fecha` | `vuelo`: el vuelo más caro del día que aún tiene asientos |
| `VueloWebService.listarCatalogoVuelos` | `origen`, `destino`, `fecha` (los tres pueden ir vacíos) | `vuelos` repetido con `situacion` |
| `CompraWebService.consultarBoleto` | `codigoQr` | `boleto` (ver `BoletoDTO`); el móvil no usa `qrPng` |
| `ConversionWebService.listarMonedas` | Ninguno | `monedas` repetido como texto (`<monedas>EUR</monedas>`) |
| `ConversionWebService.convertirMonto` | `token`, `importe`, `monedaDestino` | `monedaOrigen`, `monedaDestino`, `importe`, `tasa`, `convertido` |

`VueloDTO` trae `idVuelo`, `numeroVuelo`, `ciudadOrigen`, `ciudadDestino`, `horaSalida`, `horaLlegada`, `valor`, `capacidad`, `situacion`, `modeloAvion`, `asientosLibres` y `duracionMinutos`. La `situacion` solo llega en el catálogo y toma los valores `DISPONIBLE`, `AGOTADO`, `VENCIDO` o `NO_DISPONIBLE`.

`BoletoDTO` trae `idBoleto`, `pasajero`, `numeroVuelo`, `ciudadOrigen`, `ciudadDestino`, `horaSalida`, `horaLlegada`, `asiento` (vacío para un infante), `estado`, `codigoReserva`, `tipoPasajero`, `esInfante`, `acompanante`, `codigoQr`, `clase` y `grupoAbordaje`.

### Cómo usa el móvil la búsqueda

Cada tramo usa dos operaciones. `buscarVuelosPorFecha` da la lista del día y `obtenerVueloMayorValor` da el vuelo que se destaca arriba, de modo que la pantalla muestra lo que decide el servidor sobre el mayor valor. El resto de los vuelos queda en el orden del servidor, incluidos los agotados, que aparecen atenuados y no se pueden elegir. Un vuelo con menos asientos libres que pasajeros con asiento tampoco se puede elegir, con el mensaje «No hay asientos suficientes en este vuelo».

Si `buscarVuelosPorFecha` responde «Vuelo no Disponible», la pantalla muestra el estado vacío y consulta `listarCatalogoVuelos` de la misma ruta sin fecha para sugerir los días futuros con vuelos disponibles. Si `obtenerVueloMayorValor` responde «Vuelo no Disponible» porque todos están agotados, no hay vuelo destacado y la lista se muestra completa.

### Servicios fuera del servidor de Cóndor

Rutas y Oficinas consultan OSRM (`https://router.project-osrm.org/route/v1/driving/`) directamente desde el teléfono con `alternatives=3&overview=full&steps=true&geometries=geojson`, un tiempo de espera de 10 segundos y el User-Agent `Viajecitos-Movil/1.0 (ESPE NRC36883)`. El mapa descarga las teselas de OpenStreetMap con el mismo User-Agent. La ubicación del teléfono no se envía al servidor de Cóndor.

## Operaciones de la compra (Fase 4)

Todas reciben `token` y responden `carrito` salvo que se indique otra cosa.

| Operación | Parámetros además de `token` | Respuesta | Pantalla que la usa |
|---|---|---|---|
| `CarritoWebService.crearCarrito` | Ninguno | `carrito`; si hay uno abierto y vigente, devuelve ese | Resultados («Continuar») |
| `CarritoWebService.agregarTramo` | `idCarrito`, `idVuelo` | `carrito` | Resultados |
| `CarritoWebService.quitarTramo` | `idCarrito`, `idVuelo` | `carrito` | Ninguna por ahora; el repositorio la implementa |
| `CarritoWebService.registrarPasajeros` | `idCarrito`, `pasajeros` repetido (`PasajeroDTO`) | `carrito`; reemplaza la lista y libera las retenciones | Pasajeros |
| `CarritoWebService.listarAsientosCarrito` | `idCarrito`, `idVuelo` | `mapa` (`MapaAvionDTO`) | Asientos |
| `CarritoWebService.sugerirAsientos` | `idCarrito`, `idVuelo`, `incluirPreferente` | `sugerencia` con `asignaciones`, `juntos` y `aviso` | Asientos |
| `CarritoWebService.asignarAsientos` | `idCarrito`, `idVuelo`, `asignaciones` repetido (`numeroPasajero`, `codigoAsiento`) | `carrito`; la primera asignación inicia los 10 minutos | Asientos |
| `CarritoWebService.extenderRetencion` | `idCarrito` | `carrito`; se permite una sola vez | Asientos |
| `CarritoWebService.consultarCarrito` | `idCarrito` | `carrito` con `segundosRestantes` y el total | Pago e Inicio |
| `CarritoWebService.pagarCarrito` | `idCarrito`, `formaPago` (`CONTADO` o `CREDITO`), `plazoMeses`, `monedaReferencia`, `claveIdempotencia` | `factura` y `boleto` principal | Pago |
| `CarritoWebService.cancelarCarrito` | `idCarrito` | `carrito` cancelado | Inicio («Cancelar reserva») |
| `CreditoWebService.simularAmortizacion` | `importe`, `plazoMeses` (sin `token`) | `plazoMeses`, `monto`, `tasaAnual`, `valorCuota` y `cuotas` repetido | Pago |
| `CompraWebService.listarMisCompras` | Ninguno | `facturas` repetido, solo la cabecera | Mis viajes |
| `CompraWebService.consultarFactura` | `numeroFactura` | `factura` con `detalle`, `cuotas` y `boletos` | Factura, al abrirla desde Mis viajes |

`CompraWebService.consultarCompra` (por PNR) queda disponible en el servidor, pero el móvil no la usa porque Mis viajes ya conoce el número de factura.

### Cómo usa el móvil el carrito

- Al pulsar «Continuar» en Resultados, el móvil llama a `crearCarrito`. Si el servidor devuelve un carrito abierto con los mismos vuelos, lo retoma; si tiene otros, lo cancela, crea uno nuevo y agrega los vuelos elegidos, porque los pasajeros y las retenciones del carrito anterior ya no sirven.
- `registrarPasajeros` se envía al pulsar «Elegir asientos». Antes, el móvil valida la cédula, el pasaporte, las edades y los infantes con las mismas reglas del servidor, para marcar el error en el campo.
- En Asientos, el pasajero toca un chip y luego un asiento. `asignarAsientos` se envía solo cuando todos los pasajeros con asiento de ese vuelo tienen uno, porque la operación espera la lista completa. El mapa cambia antes de la respuesta y, si el servidor rechaza un asiento, vuelve al estado anterior con el mensaje del servidor y recarga el mapa.
- El reloj de la reserva se calcula con `segundosRestantes` y se vuelve a sincronizar con cada respuesta del carrito. Si una operación responde «Su reserva venció y los asientos fueron liberados» o «Carrito no disponible», el móvil vuelve a Inicio.
- La tabla de Pago se pide con `simularAmortizacion` sobre el total con IVA. Al mover el plazo, el móvil espera 250 ms sin cambios antes de llamar.

Campos que lee el móvil:

- `CarritoDTO`: `idCarrito`, `estado`, `creado`, `vence`, `ahora`, `segundosRestantes`, `extendido`, `tramos`, `pasajeros`, `titular`, `asientosNecesarios`, `lineas`, `subtotal`, `iva`, `total`, `listoParaPagar` y `aviso`.
- `TramoDTO`: `orden`, `vuelo` (un `VueloDTO`) y `asignaciones`.
- `PasajeroDTO`: `numero`, `nombres`, `tipoDocumento` (`CEDULA` o `PASAPORTE`), `numeroDocumento`, `fechaNacimiento`, `tipoPasajero`, `acompanante` (número del adulto que lleva al infante) y `esTitular`.
- `MapaAvionDTO`: `idVuelo`, `modelo`, `filas`, `letras`, `pasilloDespuesDe`, `filaAlaInicio`, `filaAlaFin`, `filasEmergencia`, `filasPreferentes`, `recargoPreferente` y `asientos`.
- `AsientoDTO`: `codigo`, `clase`, `ocupado`, `estado` (`LIBRE`, `OCUPADO`, `RETENIDO` o `MIO`), `fila`, `letra`, `salidaEmergencia`, `ventana` y `numeroPasajero`.
- `FacturaDTO`: `numeroFactura`, `codigoReserva`, `fecha`, `formaPago`, `plazoMeses`, `subtotal`, `iva`, `total`, `monedaReferencia`, `tasa`, `totalReferencia`, `valorCuota`, `cuotas`, `detalle` y `boletos`.
- `DetalleFacturaDTO`: `linea`, `numeroPasajero`, `pasajero`, `tipoPasajero`, `numeroVuelo`, `ciudadOrigen`, `ciudadDestino`, `asiento`, `clase`, `tarifaBase`, `descuento`, `recargo` y `subtotal`.
- `CuotaDTO`: `numeroCuota`, `fechaPago`, `cuota`, `interes`, `capital` y `saldo`.

El móvil genera un UUID como `claveIdempotencia` una vez por intento de pago y lo reutiliza si repite el pago tras perder la conexión, de modo que el servidor devuelve la misma factura en lugar de cobrar dos veces.

## Ejemplo de respuesta de `buscarVuelosPorFecha`

```xml
<S:Envelope xmlns:S="http://schemas.xmlsoap.org/soap/envelope/">
  <S:Body>
    <ns2:buscarVuelosPorFechaResponse xmlns:ns2="http://ws.condor.monster.edu.ec/">
      <return>
        <estado>OK</estado>
        <mensaje>Operación realizada correctamente</mensaje>
        <vuelos>
          <idVuelo>3</idVuelo>
          <numeroVuelo>CO103</numeroVuelo>
          <ciudadOrigen>UIO</ciudadOrigen>
          <ciudadDestino>GYE</ciudadDestino>
          <horaSalida>2026-12-20T17:00</horaSalida>
          <horaLlegada>2026-12-20T17:55</horaLlegada>
          <valor>178.00</valor>
          <capacidad>180</capacidad>
          <modeloAvion>Airbus A320</modeloAvion>
          <asientosLibres>89</asientosLibres>
          <duracionMinutos>55</duracionMinutos>
        </vuelos>
      </return>
    </ns2:buscarVuelosPorFechaResponse>
  </S:Body>
</S:Envelope>
```

Las pruebas de `src/main/java/ec/edu/monster/pruebas/repositorios/RepositoriosSoapTest.java` y `CarritoSoapTest.java` comprueban el armado y la lectura de cada mensaje de estas tablas con un transporte falso, sin red.
