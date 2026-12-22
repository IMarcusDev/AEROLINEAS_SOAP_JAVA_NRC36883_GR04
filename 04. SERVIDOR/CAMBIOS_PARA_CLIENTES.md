# Cambios del servidor Cóndor para los clientes

<!-- revisado y aprobado por Marcos Escobar -->

Este documento describe lo que cambia en los servicios SOAP de Cóndor con el carrito de compras de la Fase 2, para que la web, el escritorio, el cliente móvil y el de consola se ajusten sin revisar el código del servidor. Las operaciones existentes conservan su nombre, sus parámetros y el espacio de nombres `http://ws.condor.monster.edu.ec/`, y los campos nuevos de los DTO se agregan al final, por lo que un proxy generado con los WSDL anteriores sigue funcionando y simplemente ignora lo que no conoce. Para usar las operaciones o los campos nuevos hace falta volver a generar los proxies con `wsimport`.

La web de Viajecitos, compilada con sus WSDL locales actuales, se probó contra el servidor nuevo en Payara con MariaDB local: el catálogo marca CO112 como agotado y el inicio de sesión, la vista previa, la compra a crédito, la factura y «Mis compras» funcionan sin cambios.

## Cambios en operaciones existentes

| Servicio y operación | Qué cambia |
|---|---|
| `VueloWebService.buscarVuelos`, `buscarVuelosPorFecha`, `listarCatalogoVuelos`, `obtenerVueloMayorValor` | `VueloDTO` agrega `modeloAvion`, `asientosLibres` y `duracionMinutos`. Los asientos retenidos por un carrito vigente cuentan como ocupados, así que el catálogo marca AGOTADO un vuelo cuyo último asiento está retenido. |
| `VueloWebService.obtenerVueloMayorValor` | Excluye los vuelos agotados. Si todos lo están, responde «Vuelo no Disponible». |
| `VueloWebService.listarAsientos` | Ordena por fila y letra (1A, 1B, … 2A) en lugar del orden alfabético del código. `AsientoDTO` agrega `estado` (`LIBRE`, `OCUPADO` o `RETENIDO`), `fila`, `letra`, `salidaEmergencia`, `ventana` y `numeroPasajero`. `ocupado` es verdadero para OCUPADO y RETENIDO. |
| `CompraWebService.comprarBoleto` | Respeta las retenciones del carrito («Asiento ocupado»), registra la compra con un PNR de 6 caracteres en `factura.codigoReserva` y no cobra el recargo de asiento preferente, para que coincida con la vista previa de la web. Repetir la llamada con la misma clave devuelve la misma factura; la misma clave con otros datos responde «Ya se realizó en otra compra». |
| `CompraWebService.consultarFactura`, `listarMisCompras` | `FacturaDTO` agrega `codigoReserva`, `detalle` (una línea por boleto con tarifa base, descuento, recargo y subtotal) y `boletos`. Los campos anteriores (`idBoleto`, `asiento`, `pasajero`, etc.) describen el boleto principal, que es el primero con asiento. |
| `CompraWebService.consultarBoleto` | `BoletoDTO` agrega `codigoReserva`, `tipoPasajero`, `esInfante`, `acompanante`, `codigoQr`, `qrPng`, `idVuelo`, `horaLlegada`, `clase` y `grupoAbordaje`. El infante tiene boleto sin asiento. |
| `ConversionWebService.convertirMonto` | Un importe cero o negativo responde «Importe no válido»; una moneda vacía o desconocida, «Moneda no disponible»; y un fallo de Frankfurter, «No se pudo consultar la tasa de cambio». |
| `LoginWebService.login` | Un usuario vacío responde «Usuario o clave incorrectos». |
| `VueloWebService.buscarVuelosPorFecha` | Una fecha vacía responde «Ingrese la fecha en formato AAAA-MM-DD». |
| Todas | Un error no controlado responde con `estado` ERROR y «Servicio no disponible, intente más tarde», en lugar de un SOAP Fault. |

El grupo de abordaje vale 1 para la clase preferente, 2 para las compras con niños o infantes, 3 para la mitad posterior del avión y 4 para la mitad delantera.

## Operaciones nuevas

`CompraWebService.consultarCompra(token, codigoReserva)` devuelve la factura de una compra del cliente a partir de su PNR, con el detalle, los boletos y la tabla de amortización si fue a crédito. Responde «Código de reserva no válido» si el PNR no tiene el formato y «Reserva no registrada» si no existe o pertenece a otro cliente.

`CarritoWebService` (WSDL en `/WS_CONDOR_JAVA_SOAP/CarritoWebService?wsdl`) permite comprar de 1 a 4 vuelos para 1 a 9 pasajeros en una sola factura. Todas sus operaciones reciben el `token` de un cliente y devuelven `estado` y `mensaje` como el resto de servicios.

| Operación | Parámetros | Respuesta |
|---|---|---|
| `crearCarrito` | `token` | `carrito`. Si el cliente ya tiene un carrito abierto y vigente, devuelve ese con sus vuelos, pasajeros y asientos; si venció, lo marca VENCIDO y abre uno nuevo. |
| `agregarTramo` | `token`, `idCarrito`, `idVuelo` | `carrito`. El vuelo se agrega al final y debe salir después de que llegue el anterior. |
| `quitarTramo` | `token`, `idCarrito`, `idVuelo` | `carrito`. Los tramos siguientes se renumeran. |
| `registrarPasajeros` | `token`, `idCarrito`, `pasajeros` (lista de `PasajeroDTO`) | `carrito`. Reemplaza la lista completa y libera las retenciones. |
| `listarAsientosCarrito` | `token`, `idCarrito`, `idVuelo` | `mapa` (`MapaAvionDTO`): modelo, filas, letras, pasillo, alas, filas de emergencia y preferentes, recargo y asientos con estado `MIO` para los del carrito. |
| `sugerirAsientos` | `token`, `idCarrito`, `idVuelo`, `incluirPreferente` | `sugerencia` con `asignaciones`, `juntos` y `aviso`. No retiene nada. |
| `asignarAsientos` | `token`, `idCarrito`, `idVuelo`, `asignaciones` (lista de `AsignacionAsientoDTO`) | `carrito`. Retiene los asientos de ese vuelo; la primera asignación inicia los 10 minutos. |
| `extenderRetencion` | `token`, `idCarrito` | `carrito`. Extiende una sola vez hasta 10 minutos desde la hora actual. |
| `consultarCarrito` | `token`, `idCarrito` | `carrito` con `segundosRestantes`, líneas, subtotal, IVA, total y `listoParaPagar`. Si venció, `estado` es ERROR y el carrito viene con estado VENCIDO. |
| `pagarCarrito` | `token`, `idCarrito`, `formaPago`, `plazoMeses`, `monedaReferencia`, `claveIdempotencia` | `factura` (con PNR, detalle, boletos y cuotas) y `boleto` principal. |
| `cancelarCarrito` | `token`, `idCarrito` | `carrito` cancelado y asientos liberados. |

`PasajeroDTO` tiene `numero`, `nombres`, `tipoDocumento` (`CEDULA` o `PASAPORTE`), `numeroDocumento`, `fechaNacimiento` (AAAA-MM-DD), `tipoPasajero`, `acompanante` y `esTitular`. El servidor asigna el número por posición y calcula el tipo (ADULTO desde 12 años, NINO de 2 a 11 e INFANTE menor de 2) con la fecha del primer vuelo, por lo que el cliente no necesita enviarlo. Un pasajero con `esTitular` toma del cliente los datos que vengan vacíos; si el cliente no tiene fecha de nacimiento registrada, como ocurre con los que se registran por `registrarCliente`, hay que enviarla. El infante indica en `acompanante` el número del adulto con quien viaja y no lleva asiento, así que `carrito.asientosNecesarios` cuenta solo a quienes lo ocupan.

La tarifa del niño tiene un 25 % de descuento, la del infante es el 10 % y el asiento preferente suma un 30 % a la tarifa del pasajero. El IVA se calcula sobre el subtotal y el crédito sobre el total con IVA, con los mismos parámetros de `CONDOR_IVA`, `CONDOR_TASA_ANUAL` y los plazos que ya usa `comprarBoleto`.

## Flujo recomendado

El cliente crea el carrito, agrega los vuelos en orden, registra a todos los pasajeros y luego, para cada vuelo, muestra el mapa con `listarAsientosCarrito`, pide la sugerencia y la envía con `asignarAsientos`, ya sea tal como llega o con los cambios del usuario. Con `consultarCarrito` se muestra la cuenta regresiva y la vista previa del total; cuando `listoParaPagar` es verdadero, `pagarCarrito` emite la factura. La clave de idempotencia se genera una vez por intento de pago, de modo que un reintento por pérdida de conexión devuelve la misma factura en lugar de cobrar dos veces.

Si el usuario cambia el primer vuelo y eso altera el tipo de algún pasajero, el servidor borra los pasajeros y las retenciones y devuelve en `carrito.aviso` «Registre los pasajeros otra vez porque cambió la fecha del primer vuelo». Si la sugerencia no encuentra asientos contiguos, `sugerencia.aviso` explica que se propone la mejor ubicación disponible.

## Ejemplos

Registro de un adulto titular y un niño:

```xml
<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" xmlns:c="http://ws.condor.monster.edu.ec/">
  <s:Body>
    <c:registrarPasajeros>
      <token>TOKEN_DEL_CLIENTE</token>
      <idCarrito>828f09f7-1c16-4199-a289-93603f12e0c3</idCarrito>
      <pasajeros><fechaNacimiento>1990-05-10</fechaNacimiento><esTitular>true</esTitular></pasajeros>
      <pasajeros><nombres>Mateo Torres</nombres><tipoDocumento>CEDULA</tipoDocumento>
        <numeroDocumento>1750987651</numeroDocumento><fechaNacimiento>2018-03-01</fechaNacimiento></pasajeros>
    </c:registrarPasajeros>
  </s:Body>
</s:Envelope>
```

Respuesta de `sugerirAsientos` para ese carrito en CO106:

```xml
<return>
  <estado>OK</estado><mensaje>Operación realizada correctamente</mensaje>
  <sugerencia>
    <asignaciones><numeroPasajero>1</numeroPasajero><codigoAsiento>15D</codigoAsiento></asignaciones>
    <asignaciones><numeroPasajero>2</numeroPasajero><codigoAsiento>15F</codigoAsiento></asignaciones>
    <juntos>true</juntos>
  </sugerencia>
</return>
```

Asignación de esos asientos:

```xml
<c:asignarAsientos>
  <token>TOKEN_DEL_CLIENTE</token>
  <idCarrito>828f09f7-1c16-4199-a289-93603f12e0c3</idCarrito>
  <idVuelo>6</idVuelo>
  <asignaciones><numeroPasajero>1</numeroPasajero><codigoAsiento>15D</codigoAsiento></asignaciones>
  <asignaciones><numeroPasajero>2</numeroPasajero><codigoAsiento>15F</codigoAsiento></asignaciones>
</c:asignarAsientos>
```

Pago a crédito y extracto de la respuesta (ida y vuelta CO106 y CO115 para los dos pasajeros):

```xml
<c:pagarCarrito>
  <token>TOKEN_DEL_CLIENTE</token>
  <idCarrito>828f09f7-1c16-4199-a289-93603f12e0c3</idCarrito>
  <formaPago>CREDITO</formaPago><plazoMeses>3</plazoMeses>
  <monedaReferencia>USD</monedaReferencia>
  <claveIdempotencia>0b6c1f4e-2d0a-4a8e-9a51-6f3d2b7c9e10</claveIdempotencia>
</c:pagarCarrito>

<return>
  <estado>OK</estado>
  <factura>
    <numeroFactura>1141</numeroFactura><idCredito>7</idCredito><codigoReserva>8JYFJA</codigoReserva>
    <subtotal>285.25</subtotal><iva>42.79</iva><total>328.04</total><valorCuota>112.37</valorCuota>
    <detalle><linea>2</linea><pasajero>Mateo Torres</pasajero><tipoPasajero>NINO</tipoPasajero>
      <numeroVuelo>CO106</numeroVuelo><asiento>15F</asiento><tarifaBase>75.00</tarifaBase>
      <descuento>18.75</descuento><recargo>0.00</recargo><subtotal>56.25</subtotal></detalle>
    <!-- una línea por boleto, la lista de boletos y las cuotas -->
  </factura>
</return>
```

El proyecto SoapUI de `04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/pruebas` tiene una solicitud de ejemplo para cada operación y una suite que recorre este flujo completo.

## Mensajes nuevos

| Situación | Mensaje |
|---|---|
| Carrito vencido | Su reserva venció y los asientos fueron liberados |
| Carrito de otro cliente, cancelado o pagado | Carrito no disponible |
| Quinto vuelo | El carrito admite hasta 4 vuelos |
| Vuelo repetido o ausente | El vuelo ya está en el carrito / El vuelo no está en el carrito |
| Vuelos fuera de orden | Los vuelos deben estar en orden de fecha |
| Operación sin vuelos o sin pasajeros | Agregue un vuelo al carrito / Registre los pasajeros del carrito |
| Décimo pasajero | El carrito admite hasta 9 pasajeros |
| Solo niños o infantes | Debe viajar al menos un adulto |
| Infante sin adulto o dos infantes con el mismo adulto | Cada infante debe viajar con un adulto distinto |
| Documento repetido | El documento ya está en el carrito |
| Documento no válido | Tipo de documento no válido / Pasaporte no válido / Cédula no válida |
| Fecha de nacimiento vacía, futura o con otro formato | Fecha de nacimiento no válida |
| Dos titulares | Solo un pasajero puede ser el titular |
| Pasajero sin asiento al pagar | Asigne un asiento a cada pasajero |
| Asiento de otro avión | Asiento no válido para este vuelo |
| Niño o adulto con infante en la fila de emergencia | Un niño o un adulto con infante no puede ir en la salida de emergencia |
| Asiento tomado por otra compra o carrito | Asiento ocupado: 14A |
| Segunda extensión | La reserva ya fue extendida |
| Vuelo sin asientos para todos | No hay asientos suficientes en este vuelo |
| Sugerencia sin asientos contiguos (aviso) | No hay N asientos juntos; le sugerimos la mejor ubicación disponible |
| Cambio de tipo de pasajero (aviso) | Registre los pasajeros otra vez porque cambió la fecha del primer vuelo |
| PNR con otro formato o inexistente | Código de reserva no válido / Reserva no registrada |
| Clave de idempotencia vacía, de más de 64 caracteres o con caracteres distintos de letras, números, guion o guion bajo | Clave no válida |

## Observaciones para la web y el escritorio

Estas observaciones quedan para el responsable de `04. CLIWEB` y `04. CLIESC`, porque el servidor no modifica esas carpetas.

1. En el Payara local, la aplicación `web_viajecitos_soap_java` estaba desplegada desde una carpeta que ya no existe (`.../AEROLINEAS_SOAP_JAVA_NRC36883/04. CLIWEB/...`, sin `_GR04`), por lo que respondía 404. Se resuelve con `mvn package` en la carpeta actual y un nuevo `asadmin deploy --force=true` del WAR. Para la prueba se desplegó un WAR compilado desde una copia temporal, sin cambiar el repositorio.
2. La web genera sus proxies desde copias locales de los seis WSDL en `src/main/resources/wsdl`. Para usar el carrito o los campos nuevos hay que copiar de nuevo los WSDL y XSD desde el servidor desplegado y agregar `CarritoWebService.wsdl` a la configuración de `wsimport`.
3. La factura de una compra hecha con el carrito tiene varios boletos. La página de factura de la web muestra solo el boleto principal; con los proxies nuevos puede recorrer `factura.detalle` y `factura.boletos` para mostrar todos.
4. Entre la vista previa y la confirmación de la web, el asiento puede quedar retenido por un carrito. En ese caso `comprarBoleto` responde «Asiento ocupado» y la web ya muestra el mensaje en la pantalla de confirmación, así que no necesita cambios, aunque convendría volver al mapa de asientos.
5. La web muestra el código del QR y la verificación de boleto con el formato anterior, que no cambia. Puede mostrar además el PNR de `factura.codigoReserva`.

## Pago QR simulado

En una base existente, aplicar [002_pagos_qr.sql](../03.%20BDD/migraciones/002_pagos_qr.sql) antes de desplegar el WAR del servidor. El esquema de instalación nueva ya incluye la tabla.

| Operación nueva de `CarritoWebService` | Parámetros | Resultado |
|---|---|---|
| `generarPagoQr` | `token`, `idCarrito`, `monedaReferencia` | El comprador obtiene el código, la imagen PNG y el total en USD. |
| `consultarPagoQr` | `token`, `idCarrito` | El comprador obtiene el estado y recibe la factura al confirmarse el pago. |
| `leerPagoQr` | `token`, `codigo` | El celular que escanea obtiene el total y el estado. |
| `confirmarPagoQr` | `token`, `codigo` | El escáner confirma el pago simulado. Repetir la confirmación devuelve el mismo estado. |

Para probarlo, abrir **Contado → De una** en web o Android, generar el QR e iniciar sesión en Viajecitos desde otro celular. Entrar a **De una**, escanear y confirmar. La pantalla del comprador abre la factura de la reserva. En la factura, el pago queda registrado como `CONTADO` en el contrato existente.
