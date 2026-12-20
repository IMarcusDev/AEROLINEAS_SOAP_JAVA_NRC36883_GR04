<!-- revisado y aprobado por Marcos Escobar -->
# Viajecitos SA de escritorio

Cliente de escritorio de Viajecitos SA para los servicios SOAP de Aerolíneas Cóndor (`WS_CONDOR_JAVA_SOAP`). Usa Java 17, Maven y Swing, con la apariencia de FlatLaf. Los proxies SOAP se generan con wsimport (`jaxws-maven-plugin`) desde los WSDL copiados en el proyecto, así que el cliente solo habla con Cóndor por SOAP. Cubre la búsqueda de vuelos, la compra con carrito (pasajeros, asientos, pago y factura), Mis viajes, Verificar boleto, Rutas, Oficinas y Convertir moneda.

## Requisitos

- JDK 17 o posterior (también se probó con JDK 25) y Maven 3.9.
- El servidor Cóndor desplegado en Payara con su base, según el `CLAUDE.md` del proyecto («Base de datos» y «Despliegue del servidor»).
- Internet solo para Rutas y Oficinas, que consultan OSRM, y para la moneda de referencia, que Cóndor obtiene de Frankfurter.

## Compilación

```
mvn -f "04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/pom.xml" clean package
```

El comando genera los proxies, compila, ejecuta las pruebas y deja `target/ESC_VIAJECITOS_JAVA_SOAP.jar`, un JAR ejecutable con Metro y FlatLaf incluidos.

wsimport lee los siete servicios desde `src/main/resources/wsdl` (un `.wsdl` y un `.xsd` por servicio) y genera todas las clases en el paquete `ec.edu.monster.ws`. Como los servicios comparten espacio de nombres y DTO, así hay un solo `VueloDTO` y un solo `FacturaDTO`. Las clases generadas quedan en `target/generated-sources` y no se versionan.

Si cambia el contrato del servidor, se regeneran los WSDL con el servidor desplegado. Para cada servicio (`Login`, `Vuelo`, `Ciudad`, `Compra`, `Credito`, `Conversion` y `Carrito`):

```
curl -o src/main/resources/wsdl/CarritoWebService.wsdl "http://localhost:8080/WS_CONDOR_JAVA_SOAP/CarritoWebService?wsdl"
curl -o src/main/resources/wsdl/CarritoWebService.xsd  "http://localhost:8080/WS_CONDOR_JAVA_SOAP/CarritoWebService?xsd=1"
```

En el `.wsdl` descargado, el `schemaLocation` del `xsd:import` se cambia por el nombre del archivo local (`CarritoWebService.xsd`). Después se ejecuta `mvn clean package`. Un servicio nuevo necesita además su `<execution>` en el `pom.xml`.

## Ejecución

```
java -jar target/ESC_VIAJECITOS_JAVA_SOAP.jar [url]
```

Sin argumento, el cliente usa `http://localhost:8080/WS_CONDOR_JAVA_SOAP/`. Para otro equipo se pasa `http://<IP>:8080/WS_CONDOR_JAVA_SOAP/`, con o sin la barra final. Las llamadas SOAP esperan 15 s y OSRM, 10 s. En NetBeans o con `mvn exec:java` la clase principal es `ec.edu.monster.Main`.

## Pruebas

```
mvn -f "04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/pom.xml" test
```

Hay 122 pruebas JUnit 5 en 12 clases, dentro de `src/main/java/ec/edu/monster/pruebas` como en la consola, y no se incluyen en el JAR. Corren sin monitor (`-Djava.awt.headless=true`) y sin red. `TransporteFalso` levanta un servidor HTTP en 127.0.0.1 que responde cada operación SOAP con respuestas reales recortadas. Las pantallas se manejan por el nombre de sus componentes, con `DialogosFalsos` en lugar de las ventanas de diálogo y un ejecutor inmediato o manual en lugar del `SwingWorker`.

| Clase | Pruebas |
|---|---|
| Controladores (`BusquedaControladorTest`, `CompraControladoresTest`, `ControladoresTest`, `RutasLogicaTest`, `ValidadorDatosTest`) | 40 |
| `LectorJsonTest` y `FormatoYCuentaTest` | 8 |
| Repositorios wsimport (`RepositoriosWsTest`, `CarritoWsTest`) | 20 |
| Pantallas (`PantallasTest`, `vista/compra/CompraPantallasTest`, `vista/accesos/AccesosTest`) | 54 |

## Arquitectura

El cliente sigue el MVC de la consola y el móvil. Las capas sin interfaz se copian de la consola, así que las validaciones, los mensajes y los formatos son los mismos.

| Paquete | Contenido |
|---|---|
| `config` | `SoapConfig`: URL por omisión, nombres de los servicios, tiempos de espera, plazos y monedas |
| `modelos/data`, `enums`, `interfaces` | Modelos y contratos de los repositorios, iguales a los de la consola |
| `modelos/repositorios` | Un `*WsRepositorio` por servicio sobre `RepositorioWs`, que pide un puerto wsimport por llamada, le asigna la URL y la espera de 15 s y convierte el DTO con `Conversor`. `SoapErrores` traduce los fallos de red a los mensajes del móvil |
| `controlador` | Reglas de cada caso de uso (búsqueda, carrito, pasajeros, asientos, pago, Mis viajes, rutas y conversión). No dependen de Swing |
| `servicios` | Estado en memoria: sesión, catálogo, búsqueda en curso, carrito y borrador de pasajeros |
| `integracion` | OSRM con `ClienteHttpJava` y `LectorJson` |
| `vista/base` | `Pantalla` (título, mensaje en rojo o verde, `ejecutar` con los controles bloqueados y manejo de la sesión vencida), `Claves`, `Navegador`, `Contexto`, `Dialogos`, `Ejecutor`, `Formulario` y `Tema` |
| `vista/pantallas` | Inicio, Iniciar sesión, Registro y Buscar vuelos |
| `vista/compra` | Pasajeros, Asientos (`MapaAsientosPanel`), Pago y la factura (`FacturaCompra`) |
| `vista/accesos` | Mis viajes, Verificar boleto, Rutas, Oficinas y Convertir moneda |
| `vista/PanelPrincipal` | Barra lateral, cabecera con la sesión y la cuenta regresiva, y las pantallas en un `CardLayout`. `Main` lo coloca en un `JFrame` |

`AplicacionEscritorio` arma los repositorios, los servicios y los controladores. Recibe la URL, el proveedor de rutas, el reloj y el generador de claves de pago para que las pruebas usen dobles.

Para agregar una pantalla:

1. Se crea una clase que herede de `vista.base.Pantalla`, devuelva en `clave()` una constante nueva de `Claves` y haga sus llamadas con `ejecutar(...)`, que bloquea los controles y muestra los errores.
2. Se registra en `vista.compra.PantallasCompra.crear` o `vista.accesos.PantallasAccesos.crear` (o en `vista.Pantallas`). Si su clave está en `PanelPrincipal.MENU`, el botón de la barra lateral se habilita solo.
3. Se navega a ella con `navegador().mostrar(clave, parámetro)`. Si `requiereSesion()` devuelve `true`, el panel pide iniciar sesión y después vuelve a la pantalla.
4. Se nombran sus controles con `setName` y se prueban como en `pruebas/vista`.

## Pantallas

- **Inicio** muestra la bienvenida y la reserva abierta con su cuenta regresiva, con «Retomar» y «Cancelar reserva».
- **Iniciar sesión y Registro** muestran «Ingrese el usuario» o «Ingrese la clave», borran la clave al fallar e inician la sesión solos tras el registro. Si la sesión vence, el cliente vuelve al login y después a la pantalla en la que estaba.
- **Buscar vuelos** permite solo ida o ida y regreso, con las ciudades como «UIO – Quito» y de 1 a 9 pasajeros. Muestra el vuelo de mayor valor en una tarjeta con «Reservar» y los demás en una tabla en la que los agotados no se pueden elegir. Sin vuelos aparece «Vuelo no Disponible» con las fechas sugeridas como botones, y «Ver ruta por carretera» abre Rutas.
- **Pasajeros** tiene una tarjeta por pasajero con el tipo calculado, «Yo también viajo» en el primer adulto, cédula o pasaporte validados al salir del campo y el adulto que lleva a cada infante.
- **Asientos** dibuja una grilla de botones con pasillo, alas, salidas y zona preferente con su recargo. Tiene una pestaña por vuelo, un campo para escribir el asiento, la sugerencia con o sin preferente y «Extender» en los últimos 3 minutos. La cuenta regresiva va en la cabecera.
- **Pago** muestra el desglose por pasajero y vuelo, el IVA, la moneda de referencia y el pago al contado o a crédito de 3 a 18 meses con la tabla de amortización. Pide confirmación y usa una clave de idempotencia. La factura se abre en una ventana aparte con el PNR, el detalle y un pase con QR por pasajero y vuelo.
- **Mis viajes** separa las compras por PNR en próximas y pasadas y abre su factura. Sin compras muestra «Aún no tiene compras».
- **Verificar boleto** recibe el texto del QR y responde «Boleto válido» o «Boleto no registrado».
- **Rutas** muestra las alternativas por carretera en una tabla con «Más corta» y «Más rápida» frente a la duración del vuelo.
- **Oficinas y Convertir moneda** van por paridad con la consola. Oficinas pide latitud y longitud en lugar del GPS.

## Decisiones

- Metro envía `<numero>0</numero>` en cada pasajero de `registrarPasajeros` porque el XSD lo exige. El servidor lo acepta y numera los pasajeros del 1 en adelante (comprobado en vivo).
- La ventana es un `PanelPrincipal` con barra lateral y `CardLayout` dentro de un `JFrame`, para probarlo sin monitor. Las pantallas no llaman a `JOptionPane`: usan `Dialogos`.
- La cuenta regresiva no vence la reserva mientras hay una operación en curso.
- Si el titular no tiene fecha de nacimiento registrada y no la escribe, el servidor responde «Fecha de nacimiento no válida» y la tarjeta explica que debe ingresarla.
- Oficinas sin coordenadas se ordena por nombre, como en el móvil.
- La fecha de nacimiento se escribe en un campo dd/mm/aaaa.
- La factura de la compra es un `JDialog` no modal.
- No se implementó «Guardar pase como imagen».
- Hay dos vistas de factura (`accesos/PanelFactura` para Mis viajes y `compra/FacturaCompra` tras el pago) que se podrían unificar.
- Lo que solo tiene sentido en un teléfono (cámara, GPS, vibración y zoom con gestos) se reemplaza por el texto del QR, las coordenadas escritas, estados visuales y la barra de desplazamiento.

## Prueba de punta a punta (20/12/2026)

Contra Payara 7 y MariaDB 11.4 en Docker en Linux (Fedora 44 con Hyprland y JDK 25), con la base cargada ese día (D+2 = 22/12 y D+5 = 25/12). Un programa externo al repositorio armó la ventana real (`AplicacionEscritorio.crear` y `PanelPrincipal` con `Ejecutor.swing()`), la manejó por el nombre de sus componentes y guardó una captura de cada paso. Además, `java -jar target/ESC_VIAJECITOS_JAVA_SOAP.jar` abrió la ventana y siguió en marcha 8 s sin errores.

| Caso | Resultado |
|---|---|
| Iniciar sesión | Sin usuario respondió «Ingrese el usuario». Con una clave errónea respondió «Usuario o clave incorrectos» en rojo, borró la clave y conservó el usuario. `ana` entró con «Bienvenido, ana» |
| UIO→GYE el 22/12 | CO103 en $178,00 destacado; CO102 en $132,50 y CO101 en $89,00 en la tabla |
| Sin vuelos y agotado | GPS→GYE mostró «Vuelo no Disponible» sin fechas sugeridas. GYE→GPS el 25/12 sugirió el 22/12. UIO→OCC mostró CO112 «Agotado» con 0 libres y no se pudo seleccionar |
| Familia de ida y regreso | `ana` como titular con «Yo también viajo», Carlos Torres con la infante Emilia en brazos y el niño Mateo, en CO103 y CO114. La sugerencia retuvo 7E, 7D y 7F en la ida y 19E, 19D y 19F en el regreso. La cabecera pasó de «Reserva vence en 10:00» a 09:56. El desglose dio $977,55 más $146,63 de IVA, es decir $1.124,18. El crédito a 12 meses dio 11 cuotas de $102,26 y una última de $102,32, con $103,00 de interés. La referencia fue 1.049,73 EUR con la tasa 0,93377. La compra terminó con la factura 1134, el PNR RLVW9Y y ocho pases, los de la infante con «En brazos · Carlos Torres» |
| Asiento ocupado | `luis` retuvo 26D de CO103 con el mapa de `ana` ya abierto. Cuando `ana` lo eligió, el cliente mostró «Asiento ocupado: 26D», devolvió la selección y marcó 26D como retenido |
| Mis viajes y Verificar boleto | RLVW9Y apareció en Próximos con «Crédito 12 m». El QR de un pase dio «Boleto válido» (CO103, 7E, ECONÓMICA, grupo 2) y un código inexistente, «Boleto no registrado» |
| Rutas, conversión y oficinas | GYE→UIO con OSRM real dio una ruta de 422 km y 6 h 17 min, marcada «Más corta · Más rápida», frente a 55 min en avión. 100 USD dieron 93,38 EUR. Oficinas listó seis oficinas ordenadas por nombre |

Queda por probar a mano el vencimiento real de la reserva, «Extender», el registro de un cliente nuevo y el uso solo con teclado. Las pruebas automáticas ya cubren esa lógica.
