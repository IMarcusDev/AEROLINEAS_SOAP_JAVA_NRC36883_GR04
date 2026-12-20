# Aerolíneas Cóndor y Viajecitos SA

Proyecto integrador de Arquitectura de Software (NRC 36883, ESPE). Aerolíneas Cóndor expone servicios SOAP sobre la base `CONDOR`, y Viajecitos SA los consume desde cuatro clientes que solo se comunican con el servidor por SOAP. Marcos Escobar mantiene el servidor, la base de datos, el cliente móvil y el de consola, mientras que la web y el escritorio son de un compañero, que también trabaja en este repositorio y desarrolla aquí el escritorio.

| Carpeta | Contenido | Responsable |
|---|---|---|
| `03. BDD/` | Esquema, seed, migraciones, `docker-compose.yml` y guía de RDS | Marcos |
| `04. SERVIDOR/WS_CONDOR_JAVA_SOAP/` | Servidor SOAP (Java 17, Jakarta EE, Metro, Payara) | Marcos |
| `04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/` | Cliente Android (Java 17, Gradle, SOAP sin librerías externas) | Marcos |
| `04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/` | Cliente de consola (Java 21, Maven, SOAP sin librerías externas) | Marcos |
| `04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/` | Cliente de escritorio (Java 17, Maven, Swing, wsimport) | Compañero, **se desarrolla en este repositorio** |
| `04. CLIWEB/` | Web (JSP y Servlets) | Compañero, **se completa en este repositorio para igualar al móvil** |

Los cambios de contrato que afecten a la web se anotan en `04. SERVIDOR/CAMBIOS_PARA_CLIENTES.md`. El proyecto de referencia de solo lectura es EurekaBank SOAP Java (`PARCIAL_1/CONBDD/TG.2.1. ...`), y su `CLAUDE.md` reúne los problemas de entorno ya resueltos (drivers en `domain1/lib`, `fallbackToSystemKeyStore=false`, `stop-domain` y `start-domain` en lugar de `restart-domain`).

## Convenciones

- Código, columnas y mensajes en español. Importes con `BigDecimal` y `DECIMAL`.
- Cada método o bloque escrito o modificado lleva `// revisado y aprobado por Marcos Escobar` (en SQL, `-- revisado y aprobado por Marcos Escobar`).
- Las credenciales de RDS solo viven en variables de entorno (`CONDOR_DB_URL`, `CONDOR_DB_USER`, `CONDOR_DB_PASSWORD`); en el repositorio van como `CAMBIAR_…`.
- Las pruebas no llaman a la base real, a Frankfurter ni a OSRM.
- Git: rama `feature/carrito-movil-consola`, commits `tipo(alcance): descripción` en español, un commit por paso lógico y **sin push**.

## Base de datos

Desde la raíz, `docker compose -f "03. BDD/docker-compose.yml" up -d --wait` levanta MariaDB 11.4 en el puerto 3306 (usuario `root`, clave `root`) y, con un volumen nuevo, carga `Condor_MySQL.sql` y `seed.sql`. Los vuelos salen dos días después de la carga, así que con fechas vencidas se reinicia con `down -v`. Los usuarios de prueba, sus claves, los casos preparados y la instalación en RDS están en `03. BDD/nube/README_BD_NUBE.md`.

El modelo tiene 17 tablas. A las nueve originales se suman `AVIONES`, que define la cabina de cada vuelo, y el carrito (`CARRITOS`, `CARRITO_TRAMOS`, `CARRITO_PASAJEROS` y `RETENCIONES_ASIENTO`). La compra pagada queda en `COMPRAS` (con PNR e idempotencia), `PASAJEROS`, `BOLETOS` (uno por pasajero y tramo) y `FACTURAS` con `FACTURA_DETALLE`. `FACTURAS.ID_BOLETO` apunta al boleto principal para que la web siga leyendo la factura. Las columnas nuevas de `BOLETOS` y `FACTURAS` aceptan nulos solo para que el servidor anterior pueda seguir vendiendo mientras se despliega el nuevo.

## Fase 0: auditoría y plan (aprobada el 18/12/2026)

Marcos aprobó las recomendaciones P1 a P8:

- P1: `FACTURAS.ID_BOLETO` sigue NOT NULL y apunta al boleto principal; se agrega `ID_COMPRA`.
- P2: la idempotencia pasa a `COMPRAS`; en los boletos del carrito `CLAVE_IDEMPOTENCIA` guarda un UUID propio.
- P3: `obtenerVueloMayorValor` excluye los vuelos agotados.
- P4: `comprarBoleto` no cobra el recargo de asiento preferente, para coincidir con la vista previa de la web.
- P5: se recomienda recargar RDS con el DDL y el seed nuevos antes de la defensa; la migración 001 queda para una base con datos.
- P6: `condor_app` recibe DELETE solo sobre `RETENCIONES_ASIENTO`, `CARRITO_TRAMOS` y `CARRITO_PASAJEROS`.
- P7: se trabaja en `feature/carrito-movil-consola`, sin push.
- P8: este archivo es el `CLAUDE.md` del proyecto. El de `C:\IMarcusDev\` queda como está.

## Fase 1: base de datos (terminada el 18/12/2026)

Se reescribieron `Condor_MySQL.sql` y `seed.sql`, y se agregaron `docker-compose.yml`, `migraciones/001_carrito_y_aviones.sql` y `nube/README_BD_NUBE.md`. El script `nube/00_MySQL_RDS_base_y_usuario.sql` ahora se puede repetir y exige TLS a `condor_app`. El seed tiene 20 vuelos en A320 y E190, con una ocupación de 25 a 60 % comprada por el cliente semilla `varios`, el E190 CO112 lleno, la zona de las alas de CO103 casi llena y una compra familiar de `ana` con un infante sin asiento.

Pruebas hechas en Docker:

- Instalación desde cero en MariaDB 11.4 y en MySQL 8.4 sin errores y con los mismos conteos (20 vuelos, 2560 asientos, 1132 compras, 1137 boletos y 1132 facturas).
- Migración sobre el esquema y el seed anteriores, con una compra a crédito previa, ejecutada dos veces en MariaDB 11.4 y en MySQL 8.4. El esquema migrado coincide columna por columna y restricción por restricción con el de una instalación nueva, y los boletos, facturas y créditos anteriores se conservan con su PNR.
- Catorce restricciones probadas: asiento retenido por dos carritos, retención fuera de los tramos, dos infantes con un adulto, infante sin adulto, documento repetido, pasaporte no válido, pasajero 10, PNR con O, clave de idempotencia repetida, infante con asiento, adulto sin asiento, asiento inexistente en el E190, detalle que no cuadra y pasajero repetido en un vuelo.
- El INSERT y las consultas que usa hoy el servidor (`comprarBoleto`, `listarAsientos`, catálogo y facturas) funcionan sobre el esquema nuevo.
- `condor_app` en MySQL 8.4 borra retenciones y tramos, pero no boletos, no crea tablas y no entra sin TLS.

## Fase 2: servidor (terminada el 18/12/2026)

El servidor agrega `CarritoWebService` (11 operaciones) y `CompraWebService.consultarCompra`, corrige los mensajes de la auditoría y conserva la firma de todas las operaciones anteriores. `04. SERVIDOR/CAMBIOS_PARA_CLIENTES.md` describe para los clientes las operaciones, los campos nuevos, los ejemplos SOAP y los mensajes.

- `DBConfig` usa por omisión `jdbc:mariadb://localhost:3306/CONDOR` con `root/root`; cualquier otra URL exige `CONDOR_DB_USER` y `CONDOR_DB_PASSWORD`. El driver se elige por el prefijo de la URL y el código ya no tiene valores de RDS.
- Todas las fechas se calculan con la hora de Ecuador y se envían como parámetros. Las transacciones del carrito usan READ COMMITTED y se reintentan hasta tres veces ante un interbloqueo.
- Al asignar asientos se bloquea el carrito y luego los asientos en orden de código, se borran las retenciones vencidas y se insertan las nuevas. Un duplicado en la llave de `RETENCIONES_ASIENTO` se convierte en «Asiento ocupado: <código>».
- `CarritoController` recibe sus repositorios, la conexión y el reloj por constructor, y `CompraController` mediante `setRepositorios`, para que las pruebas usen una base en memoria.
- La sugerencia busca un bloque contiguo en una fila, luego en dos y tres filas seguidas y, si no lo hay, la mejor ubicación disponible con aviso. No pone niños ni adultos con infante en la salida de emergencia y solo usa la clase preferente si se pide o si no alcanzan los demás asientos.

Decisiones tomadas sin consulta por ser las más cercanas a una aerolínea real: un niño o un adulto con infante no puede ir en la fila de emergencia, el tipo de pasajero se calcula con la fecha del primer vuelo y un error no controlado responde con `estado` ERROR en lugar de un SOAP Fault.

Verificación:

- Pasaron 42 pruebas JUnit, entre ellas dos hilos sobre el mismo asiento con un solo ganador, el vencimiento de la retención, la idempotencia de `pagarCarrito`, la amortización sobre el total con IVA y la sugerencia en menos de 100 ms.
- En Payara con MariaDB local pasaron 49 comprobaciones de extremo a extremo: compra familiar con infante, pago simultáneo con la misma clave, 15 carreras reales por un asiento con un ganador en cada una, vencimiento con liberación de asientos y compatibilidad de `comprarBoleto`.
- El proyecto SoapUI cubre las 34 operaciones de los siete servicios y sus cuatro suites (70 pasos y 131 afirmaciones) pasaron dos veces seguidas con `testrunner`. Las suites de sesión y de carrito registran un cliente nuevo en cada corrida, por lo que se pueden repetir sin reiniciar la base.
- La web de Viajecitos, compilada desde una copia temporal sin cambios, compró a crédito y mostró la factura contra el servidor nuevo.

## Despliegue del servidor

En local, levanta la base con Docker como se indica arriba, coloca `mariadb-java-client-3.5.1.jar` en `C:\payara7\glassfish\domains\domain1\lib` y ejecuta `mvn -f "04. SERVIDOR/WS_CONDOR_JAVA_SOAP/pom.xml" clean package`. Sin variables `CONDOR_DB_*`, el servidor usa la base local. Inicia el dominio con `asadmin start-domain domain1`, despliega con `asadmin deploy --force=true --contextroot WS_CONDOR_JAVA_SOAP "04. SERVIDOR/WS_CONDOR_JAVA_SOAP/target/WS_CONDOR_JAVA_SOAP.war"` y abre `http://localhost:8080/WS_CONDOR_JAVA_SOAP/`, que enlaza los siete WSDL.

Para RDS, la base debe tener el DDL y el seed nuevos (o la migración 001) según `03. BDD/nube/README_BD_NUBE.md`. Copia `mysql-connector-j-9.3.0.jar` a la misma carpeta `lib`, importa la CA de RDS en el almacén de confianza de la JVM y, en la consola desde la que inicias Payara, define `CONDOR_DB_URL=jdbc:mysql://<endpoint>:3306/CONDOR?sslMode=VERIFY_IDENTITY&fallbackToSystemKeyStore=false&serverTimezone=America/Guayaquil`, `CONDOR_DB_USER=condor_app` y `CONDOR_DB_PASSWORD`. Payara lee las variables al arrancar, así que si el dominio ya estaba activo se detiene con `stop-domain` y se inicia con `start-domain` desde esa consola (no con `restart-domain`). Los parámetros `CONDOR_IVA`, `CONDOR_TASA_ANUAL`, `CONDOR_PLAZO_MINIMO`, `CONDOR_PLAZO_MAXIMO`, `CONDOR_DESCUENTO_NINO`, `CONDOR_TARIFA_INFANTE`, `CONDOR_RECARGO_PREFERENTE` y `CONDOR_MINUTOS_RETENCION` se configuran del mismo modo si cambian sus valores.

Para probar con SoapUI, importa `CONDOR_JAVA_SOAP-soapui-project.xml` de `src/main/java/ec/edu/monster/pruebas` y ejecuta las suites, o desde la consola `testrunner.bat -r "<ruta del proyecto>"`. Las propiedades `VueloCompra`, `VueloIda` y `VueloVuelta` usan los vuelos 9, 6 y 15 del seed.

## Fase 3: base del móvil (terminada el 18/12/2026)

El cliente Android sigue la estructura del móvil de EurekaBank: `config`, `modelos` (datos, interfaces, repositorios SOAP y lector de respuestas), `servicios`, `controlador`, `integracion` (OSRM), `utils` y `vista`. El transporte, el constructor de sobres SOAP y el manejo de errores se copiaron de la referencia sin cambios de lógica, y cada repositorio lee los campos de Cóndor por su nombre. Los controladores no dependen de Android, por lo que las pruebas los ejercitan con repositorios falsos y un reloj fijo en la hora de Ecuador. `CONTRATO_SOAP.md` del módulo describe las operaciones que usa el móvil y las del carrito que usará la Fase 4.

Las pantallas de esta fase son Inicio (buscador de solo ida o ida y regreso, origen, destino, fecha y pasajeros), Iniciar sesión y registro, Resultados (vuelo de mayor valor destacado y los demás vuelos del día), Rutas, Oficinas, Verificar boleto (cámara o código escrito) y Convertir moneda, que exige sesión. El sistema de diseño está en `vista/diseno`: `Movimiento` reúne las curvas, duraciones y entradas escalonadas y respeta la animación desactivada del sistema, `Pulsable` reduce el elemento a 0,97 al tocarlo y `Haptica` da la vibración de confirmación, rechazo y selección. Los temas claro y oscuro comparten los mismos nombres de color y los precios usan números tabulares.

Decisiones tomadas sin consulta por ser las más cercanas a la referencia o a una aerolínea real: la sesión vive solo en memoria, como en EurekaBank; tras el registro la aplicación inicia sesión sola; el origen inicial es UIO y la fecha inicial es mañana; ida y regreso usa un selector de rango de fechas; los vuelos agotados se muestran atenuados en su lugar de la lista; la barra de selección muestra el precio por persona y la tarifa real la calculará el carrito; «Cómo llegar» calcula en el teléfono la ruta por carretera con OSRM desde el GPS o un punto marcado; la conversión parte de USD con EUR elegido por omisión; y el mapa invierte sus colores en el tema oscuro.

Compilación: con el SDK de Android en `ANDROID_HOME`, ejecuta `gradlew.bat assembleDebug` desde `04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP`. Por omisión la aplicación llama a `http://10.0.2.2:8080/WS_CONDOR_JAVA_SOAP/`, que en el emulador es el equipo donde corre Payara; para un teléfono físico se compila con `-Pservidor=http://<IP del equipo>:8080/WS_CONDOR_JAVA_SOAP/`. Las pruebas se ejecutan con `gradlew.bat testDebugUnitTest`.

Verificación:

- Pasaron 40 pruebas JUnit en seis clases: validaciones del ECUD (cédula, pasaporte, tipo de pasajero, infantes y límite de nueve pasajeros), búsqueda con vuelo de mayor valor y fechas sugeridas, rutas de OSRM simuladas, sobres y lectura de cada operación SOAP con un transporte falso, sesión vencida, registro con inicio de sesión automático, formato de importes (JPY sin decimales) y cuenta regresiva. Ninguna prueba usa red.
- `lintDebug` termina sin errores; quedan avisos menores y 17 recursos que usará la Fase 4.
- En el emulador Pixel 7 con Android 16, contra Payara y MariaDB locales, el inicio cargó las ciudades por SOAP; la búsqueda UIO→GYE del 19 de diciembre mostró «Vuelo no Disponible» con las fechas 20 y 21 sugeridas; la del 20 destacó CO103 en $178,00, seguido de CO102 y CO101; y Oficinas mostró las oficinas del servidor sobre el mapa de OpenStreetMap. Esa prueba corrigió dos botones que se cortaban en Inicio y Oficinas.

## Fase 4: compra en el móvil (terminada el 18/12/2026)

El móvil completa la compra con el carrito de Cóndor. «Continuar» en Resultados crea o retoma el carrito y abre Pasajeros, que muestra una tarjeta plegable por pasajero con la etiqueta del tipo calculado, la validación de cédula y pasaporte al salir del campo, «Yo también viajo» en el primer adulto y la elección del adulto que lleva a cada infante. Asientos dibuja el fuselaje en un `Canvas` (`MapaAsientosView`), con la nariz arriba, letras, pasillo, alas, «SALIDA» en las filas de emergencia, la zona preferente con su recargo, la leyenda, chips por pasajero, una pestaña por tramo, zoom y desplazamiento. Pago muestra el desglose por pasajero y tramo, el IVA, la moneda de referencia y, a crédito, el plazo con la tabla de amortización. Factura muestra el PNR, el carrusel de pases con QR, el talón perforado y la opción de compartir el pase como imagen. Mis viajes agrupa las compras por PNR en próximas y pasadas, e Inicio suma el acceso a Mis viajes y la tarjeta «Tu reserva vence en mm:ss» con «Retomar» y «Cancelar reserva».

La lógica sigue fuera de Android: `CarritoControlador` (carrito, pasajeros, asientos, pago e idempotencia), `SeleccionAsientos` (selección optimista y su reversión), `ValidadorPasajeros` y `MisViajesControlador`. `CarritoServicio` guarda en memoria el carrito y el borrador de los pasajeros. Los repositorios SOAP de carrito, compra y crédito leen las respuestas con `LectorCompra`.

Decisiones tomadas sin consulta por ser las más cercanas a una aerolínea real o a la referencia:

- Los asientos de un vuelo se envían al servidor solo cuando cada pasajero con asiento tiene uno, porque `asignarAsientos` espera la lista completa. Por eso la retención empieza al completar el vuelo y no con el primer toque.
- Si el carrito abierto tiene otros vuelos, el móvil lo cancela y crea uno nuevo en lugar de quitar tramos. Si tiene los mismos, lo retoma.
- «Extender» aparece cuando quedan tres minutos o menos y el carrito no se extendió antes.
- El embarque del pase es 30 minutos antes de la salida, y la puerta se muestra como «—» porque Cóndor no la asigna.
- «Retomar» abre Pago si todos tienen asiento y, si no, Asientos.
- Cerrar sesión borra el carrito del teléfono, pero no lo cancela en el servidor; al volver a entrar, `crearCarrito` lo devuelve mientras siga vigente.
- El borrador de los pasajeros vive solo en memoria, igual que la sesión.
- El titular aparece en la lista de acompañantes como «Usted (<usuario>)», porque la sesión solo conoce el usuario.
- La celebración de la compra ocurre una sola vez, al llegar desde Pago, y no se muestra con la animación del sistema desactivada.

Verificación:

- Pasaron 63 pruebas JUnit en ocho clases, 23 de ellas nuevas: `CarritoSoapTest` (9) arma y lee cada mensaje del carrito con un transporte falso, y `CompraControladoresTest` (14) prueba el tipo de pasajero por edad, las reglas de infantes, la reversión de la selección optimista, la reserva vencida, la clave de idempotencia y Mis viajes. Ninguna prueba usa red.
- `lintDebug` termina con 0 errores y 68 avisos (recursos sin uso de fases anteriores, sobredibujo y textos armados en código).
- Como al Pixel 7 le faltaba espacio, se creó el AVD `viajecitos_prueba` (Android 16, API 36). Contra Payara y MariaDB locales, `ana` buscó UIO→GYE para el 20 de diciembre con un adulto, un niño y un infante, eligió CO103 y registró los pasajeros con cédula y pasaporte. El asiento ocupado 1E se rechazó con «Asiento ocupado: 1E», y la sugerencia ubicó juntos 7E y 7F e inició la cuenta de diez minutos. El desglose dio $329,30 más $49,40 de IVA, y el crédito a 6 meses, cuotas de $66,19. La compra terminó con la factura 1148 y el PNR RL3WQ6, tres pases (el del infante «En brazos») y la hoja de compartir. Mis viajes la listó junto a las anteriores, y en Inicio la tarjeta de una reserva abierta retomó el pago y canceló la reserva.
- La prueba en el emulador encontró y corrigió un cierre de la aplicación al elegir una fecha de nacimiento (dos métodos de la tarjeta se llamaban entre sí), la clase del pase sin tilde, la franja del pase con esquinas inferiores redondeadas y el chevron de las tarjetas.

## Fase 5: cliente de consola (terminada el 18/12/2026)

Viajecitos Terminal está en `04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP`, con Java 21, Maven y sin más dependencia que JUnit 5 para las pruebas. Copia del móvil las capas que no dependen de Android (`config`, `modelos`, `servicios`, `controlador`, `integracion` y `utils`), de modo que las validaciones, los mensajes y los formatos son los mismos. El transporte SOAP usa `java.net.http` con 15 s de espera, OSRM se consulta con `ClienteHttpJava` y `LectorJson` reemplaza a `org.json`. `AplicacionTerminal` arma los repositorios y crea los controladores, y recibe el transporte, las rutas, el reloj y las claves de pago para que las pruebas usen un servidor falso.

La vista sigue la consola de EurekaBank. `Terminal` lee y escribe en UTF-8 (con `chcp 65001` en Windows), oculta la clave en una consola real y repite la pregunta ante una entrada inválida, `Estilo` aplica los colores ANSI, `Tabla` y `Recuadro` dibujan los bordes Unicode con el ancho visible y `Arte` reúne la marca y el monstruo de un ojo, que aparece en el inicio, en los estados vacíos y en la compra confirmada. Las pantallas son el inicio con la reserva en curso, Iniciar sesión y registro, Buscar vuelos, Pasajeros, Asientos, Pago, Factura, Mis viajes, Verificar boleto, Rutas, Oficinas y Convertir moneda. `CompraFlujo` encadena Pasajeros, Asientos y Pago, y las pantallas del carrito muestran «Reserva vence en mm:ss» en el título. El mapa de asientos (`MapaAsientosTexto`) dibuja la nariz, las letras con el pasillo, el número de fila en el pasillo, `[ ]` libre, `[X]` ocupado, `[R]` retenido, `[1]` a `[9]` los pasajeros, `≡` en las filas del ala, `»SALIDA«` en las de emergencia y la zona preferente con su recargo. En Asientos se escribe el código del asiento, `P<n>` cambia de pasajero, `S` y `SP` piden la sugerencia sin o con la clase preferente y `E` extiende la reserva en los últimos tres minutos.

Ejecución: `mvn -f "04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/pom.xml" clean package` compila y ejecuta las pruebas, y `java -jar "04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/target/CONSOLE_VIAJECITOS_JAVA_SOAP.jar" [url] [--sin-color | --color]` abre la consola. Sin URL usa `http://localhost:8080/WS_CONDOR_JAVA_SOAP/`.

Decisiones tomadas sin consulta por ser las más cercanas a la referencia, al móvil o a una aerolínea real:

- Las capas sin Android se copian del móvil en lugar de compartir un módulo, porque cada cliente se compila y se entrega por separado, como en REF.
- Los colores se activan solo donde se ven (Windows Terminal, VS Code, ConEmu o una terminal con `TERM`). La consola clásica de Windows y la salida a un archivo van sin color, `--color` los fuerza y `--sin-color` o `NO_COLOR` los apagan.
- La consola no comprueba la red antes de enviar; un fallo de conexión se informa con el mensaje del móvil al responder la operación.
- Oficinas pide la latitud y la longitud en lugar del GPS para ordenar por distancia y calcular «Cómo llegar».
- «Retomar reserva» abre Pago si todos tienen asiento, Pasajeros si aún no se registraron y Asientos en los demás casos. Volver desde Pasajeros conserva el carrito y el borrador, como Atrás en el móvil.
- Mis viajes no muestra el número de pasajeros, porque `listarMisCompras` solo devuelve las cabeceras, y Rutas no muestra indicaciones paso a paso, porque el móvil tampoco las lee de OSRM.
- Verificar boleto muestra la clase con tilde, igual que el pase. En el móvil esa pantalla la muestra sin tilde.

Verificación:

- Pasaron 99 pruebas JUnit en 12 clases. Las 63 del móvil pasaron a JUnit 5 sin cambiar lo que comprueban, y las 36 nuevas son `PantallasTest` (21), `UtilidadesTerminalTest` (7), `LectorJsonTest` (5) y `MapaAsientosTextoTest` (3). `ServidorFalso` responde cada operación SOAP con las respuestas reales recortadas y ejecuta la consola con la entrada escrita de antemano. Ninguna prueba usa red.
- Contra Payara y MariaDB locales, `ana` buscó UIO→GYE para el 20 de diciembre con un adulto y un niño, y la consola destacó CO103 en $178,00 sobre CO102 y CO101. Registró a la titular y al niño, y la sugerencia retuvo 21B y 21A con la cuenta de diez minutos. El desglose dio $311,50 más $46,73 de IVA, y el crédito a 3 meses, cuotas de $122,71. La compra terminó con la factura 1149, el PNR TE3D3V y dos pases con embarque a las 16:30, y Mis viajes la listó con las anteriores.
- También en vivo, GPS→GYE mostró «Vuelo no Disponible», Verificar boleto validó el pase recién emitido, Rutas UIO→GYE consultó OSRM real (una ruta de 423 km y 6 h 14 min frente a 55 min en avión) y la conversión de 100 USD dio 93,37 EUR con Frankfurter real a través del servidor.
- La prueba en vivo encontró y corrigió la columna de pasajeros de Mis viajes, que mostraba 0 porque las cabeceras no traen el detalle.

## Fase 6: cierre (terminada el 18/12/2026)

La fase ejecutó todas las pruebas automáticas y una prueba de punta a punta contra Payara y MariaDB locales, sin cambios de código. RDS no se probó porque no se entregaron las variables `CONDOR_DB_*`.

| Módulo | Comando | Pruebas | Resultado |
|---|---|---|---|
| Servidor | `mvn -f "04. SERVIDOR/WS_CONDOR_JAVA_SOAP/pom.xml" test` | 42 JUnit | 42 pasan |
| Móvil | `gradlew.bat testDebugUnitTest --rerun-tasks` desde `04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP` | 63 JUnit en 8 clases | 63 pasan |
| Consola | `mvn -f "04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/pom.xml" test` | 99 JUnit en 12 clases | 99 pasan |
| SoapUI | `testrunner.bat -r` sobre `CONDOR_JAVA_SOAP-soapui-project.xml`, contra el Payara local | 4 suites, 5 casos, 70 pasos y 131 afirmaciones | 0 fallas |
| Web, desde una copia temporal | `mvn clean package` y `node --test` sobre `rutas.test.js` | 7 JUnit y 3 JavaScript | 10 pasan y se genera el WAR |
| Escritorio | — | — | En la Fase 6 la carpeta estaba vacía; se completó en la Fase 7 |

Prueba de punta a punta con la consola (entrada escrita de antemano y `--sin-color`) y con SOAP directo, sobre los vuelos del seed cargado el 18/12:

- UIO→GYE el 20/12 mostró CO103 en $178,00 como vuelo de mayor valor, seguido de CO102 en $132,50 y CO101 en $89,00.
- GYE→GPS el 21/12 mostró «Vuelo no Disponible» y sugirió el 20/12, porque el seed tiene CO108 GYE→GPS ese día. UIO→OCC el 20/12 mostró CO112 «Agotado» y, al elegirlo, «Vuelo no Disponible».
- `ana` compró ida y regreso para una familia: ella como titular, Carlos Torres como adulto con la infante Emilia en brazos y el niño Mateo. Los vuelos fueron CO103 el 20/12 y CO114 el 23/12. La sugerencia sentó juntos a los tres pasajeros con asiento (22A a 22C en la ida y 17D a 17F en el regreso), fuera de las filas de emergencia. El desglose dio $977,55 más $146,63 de IVA, es decir $1.124,18, con el 25 % de descuento del niño y el 10 % de la tarifa para la infante. La referencia fue 1.049,59 EUR con la tasa 0,93365 de Frankfurter, y el crédito a 12 meses dio 11 cuotas de $102,26 y una última de $102,32, con $103,00 de interés. La compra terminó con la factura 1152, el PNR VNA7BE y ocho pases, los de la infante con «En brazos · Carlos Torres» y todos en el grupo 2 por viajar con niños.
- Verificar boleto validó el QR de la infante y el de la titular, y un QR inexistente respondió «Boleto no registrado». Mis viajes listó VNA7BE con «Crédito 12 m».
- Dos clientes (`luis` y `monster`) pidieron por SOAP el mismo asiento de CO102 al mismo tiempo en cinco rondas (30B, 30E, 30F, 29A y 29B). En cada ronda hubo un solo ganador, y el otro recibió «Asiento ocupado: <código>».
- `luis` retuvo 30B de CO102 a las 23:19:39 con vencimiento a las 23:29:39 y se esperaron los 10 minutos reales, sin tocar la base. Tras la espera, `consultarCarrito` respondió VENCIDO con «Su reserva venció y los asientos fueron liberados», una nueva asignación devolvió el mismo mensaje y la retención de 30B ya no existía.
- Rutas GYE→UIO consultó OSRM real y dio una sola ruta de 422 km y 6 h 17 min, marcada «MÁS CORTA» y «MÁS RÁPIDA», frente a 55 min en avión.

Observación de la prueba: al iniciar sesión otra vez, Inicio no muestra la reserva que quedó abierta en el servidor; la consola la retoma, con los pasajeros ya registrados, cuando se buscan los mismos vuelos. Es el comportamiento acordado para el móvil en la Fase 4, pero en la defensa conviene cancelar la reserva antes de repetir un caso con los mismos vuelos.

## Casos manuales para la defensa

El día de la defensa se recarga la base con `docker compose -f "03. BDD/docker-compose.yml" down -v` y `up -d --wait`. En esta lista, D es el día de la carga; el seed programa los vuelos para D+2, D+3 y D+5. Rutas y la moneda de referencia necesitan internet, porque consultan OSRM y Frankfurter.

| N.º | Caso | Pasos | Resultado esperado |
|---|---|---|---|
| 1 | UIO→GYE con varios precios | Buscar UIO→GYE el D+2 con un adulto | CO103 en $178,00 destacado como mayor valor; CO102 en $132,50 y CO101 en $89,00 en la lista |
| 2 | GYE→GPS «Vuelo no Disponible» | Buscar GYE→GPS el D+3 (o GPS→GYE cualquier día) | «Vuelo no Disponible»; para GYE→GPS sugiere el D+2, y GPS→GYE no tiene fechas sugeridas |
| 3 | Familia en ida y regreso | Con `ana`, buscar UIO→GYE el D+2 y regreso el D+5 con 2 adultos, 1 niño y 1 infante; registrar los pasajeros, elegir el adulto que lleva a la infante y pedir la sugerencia en cada vuelo | Los tres pasajeros con asiento quedan juntos en una fila de la zona central, fuera de la salida de emergencia; la infante va «En brazos» con descuento del 90 % y el niño con el 25 % |
| 4 | Dos celulares por el mismo asiento | Con `ana` en un dispositivo y `luis` en otro (otro emulador, un teléfono o la consola), abrir el mismo vuelo y tocar el mismo asiento libre | El primero en enviarlo lo retiene; el segundo ve «Asiento ocupado: <código>» y su mapa vuelve atrás |
| 5 | Reserva que vence | Retener asientos y esperar 10 minutos sin pagar | La cuenta regresiva llega a 00:00, se muestra «Su reserva venció y los asientos fueron liberados» y el asiento vuelve a estar libre para otro cliente |
| 6 | Crédito a 12 meses | En Pago elegir crédito y plazo 12 | Tabla de 12 cuotas sobre el total con IVA, al 16,5 % anual, con el saldo final en 0,00; para la familia del caso 3, cuotas de $102,26 |
| 7 | Pago con referencia en EUR | En Pago elegir EUR como moneda de referencia y pagar | El resumen y la factura muestran el equivalente en EUR y la tasa del día; el cobro sigue en USD |
| 8 | Verificación del QR | Escanear el QR de un pase con la cámara del móvil o pegar su texto en Verificar boleto de la consola | «Boleto válido» con el vuelo, el asiento, la clase, el grupo y el PNR; un código inexistente da «Boleto no registrado» |
| 9 | Guayaquil → Quito por carretera | Rutas GYE→UIO | Unos 422 km y 6 h 17 min por carretera frente a 55 min en avión, con la ruta marcada «MÁS CORTA» y «MÁS RÁPIDA» |
| 10 | Vuelo lleno | Buscar UIO→OCC el D+2 | CO112 aparece «Agotado» con 0 libres, no se puede elegir y se informa «Vuelo no Disponible» |

## Fase 7: escritorio y web (20/12/2026)

Rama `feature/cliente-escritorio`, sin push.

- **Escritorio** (`04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP`, Java 17, Swing con FlatLaf, wsimport con los siete servicios en `ec.edu.monster.ws`). Reutiliza las capas sin interfaz de la consola y tiene las pantallas Inicio, sesión, búsqueda, Pasajeros, Asientos, Pago, factura, Mis viajes, Verificar boleto, Rutas, Oficinas y Convertir moneda. Se compila con `mvn -f "04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/pom.xml" clean package` y se ejecuta con `java -jar "04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/target/ESC_VIAJECITOS_JAVA_SOAP.jar" [url]`. Las pruebas corren sin monitor contra un servidor SOAP falso en 127.0.0.1. Contra Payara y MariaDB locales pasaron los casos de login, búsqueda, «Vuelo no Disponible», vuelo agotado, compra familiar a crédito en EUR (PNR RLVW9Y), «Asiento ocupado», Mis viajes, verificación, Rutas, conversión y Oficinas. El detalle está en el `README.md` del módulo.
- **Web** (`04. CLIWEB/web_viajecitos_soap_java`). Usa los WSDL actuales en un solo paquete, la lógica del carrito copiada del escritorio y `ec.edu.monster.web.AplicacionWeb`, un contenedor por sesión. Ahora igual al móvil en lo que un navegador puede hacer: ida y regreso con pasajeros, fechas sugeridas, registro con inicio de sesión automático, pasajeros, mapa de asientos con retención y «Extender», pago con desglose, factura con PNR y pases, Mis viajes por PNR, reserva abierta en Inicio, verificación completa y la duración del vuelo en Rutas. Conserva la administración de oficinas, CSRF, el catálogo completo, el PDF de la factura y `comprarBoleto`. Pruebas con `mvn -f "04. CLIWEB/web_viajecitos_soap_java/pom.xml" clean package` y `node --test`.

## Pendiente

- **Urgente, fuera del código:** `DBConfig.java` del commit inicial tiene como valores por omisión el endpoint, el usuario maestro y la clave de RDS, y el repositorio de GitHub es público. Marcos debe cambiar la clave del usuario maestro y limitar el grupo de seguridad a las IP del equipo. La Fase 2 quita esos valores del código, pero la clave sigue en el historial.
- La migración 001 no se ha ejecutado contra RDS, y el servidor nuevo no se ha probado contra RDS.
- La web desplegada en el Payara local apuntaba a una carpeta que ya no existe; el detalle está en `CAMBIOS_PARA_CLIENTES.md`.
- En el móvil faltan por probar en un dispositivo el registro, la conversión, la verificación de boleto, Rutas con OSRM real y la cámara. Las pruebas se hacen en el AVD `viajecitos_prueba`, porque el Pixel 7 no tiene espacio libre. La conversión con Frankfurter y la lógica de rutas con OSRM ya respondieron en vivo desde la consola.
- De la compra en el móvil faltan por probar en vivo, en la pantalla, el rechazo de un asiento que otro carrito tomó primero, «Extender», el vencimiento de la reserva, ida y regreso con dos pestañas, el tema oscuro y TalkBack. La carrera por un asiento y el vencimiento ya se comprobaron en la Fase 6 contra el servidor real por SOAP.
- En la consola faltan por probar en una terminal real los colores en Windows Terminal, la clave oculta y «Extender». Ida y regreso con dos vuelos ya se probó en la Fase 6 con la entrada escrita de antemano.
- En el escritorio faltan por probar en vivo «Extender», el vencimiento real de la reserva, el registro de un cliente nuevo, el uso solo con teclado y Cerrar sesión.
- La base local conserva las compras de prueba de `ana` (entre ellas RL3WQ6, TE3D3V y VNA7BE) y un carrito abierto y vencido de las suites SoapUI; se limpian con `down -v`.

## Después del cierre

No hay más fases en la guía. Antes de la defensa, Marcos cambia la clave de RDS y limita el grupo de seguridad, carga el DDL y el seed nuevos en RDS (o aplica la migración 001) según `03. BDD/nube/README_BD_NUBE.md`, y prueba el servidor contra RDS con las variables `CONDOR_DB_*`. El mismo día de la defensa recarga la base local con `down -v` para que las fechas de los casos coincidan. La documentación del curso (ERS, ECUD y manuales) se actualiza con la tabla siguiente.

## Cambios para la documentación

Lista final para que Marcos actualice el ERS y el ECUD, con los cambios de las fases 1 a 6.

| Requisito o caso | Qué cambia | Operación o tabla |
|---|---|---|
| Nuevos: Gestionar Carrito, Registrar Pasajeros, Sugerir Asientos, Retener Asientos, Pagar Carrito | Compra de 1 a 4 tramos y de 1 a 9 pasajeros, con retención de asientos por 10 minutos | `CarritoWebService` (Fase 2) |
| Fuera de alcance del ERS | Ya no se excluye la compra de varios pasajeros en una sola operación | — |
| RQF-005 Seleccionar Asiento | La clase PREFERENTE corresponde a las filas preferentes del avión (A320 filas 1 a 4, E190 filas 1 a 3), no solo a la primera fila. Los aviones tienen 180 y 100 asientos | `AVIONES`, `ASIENTOS.FILA`, `LETRA`, `SALIDA_EMERGENCIA` |
| RQF-006 Comprar Boleto | Cada compra registra un PNR de 6 caracteres; la idempotencia se controla en `COMPRAS` | `COMPRAS`, `PASAJEROS`, `BOLETOS.ID_COMPRA`, `ID_PASAJERO`, `TIPO_PASAJERO`, `TARIFA` |
| RQF-008 Generar y Consultar Factura | Una factura por compra, con una línea por boleto (tarifa base, descuento, recargo y subtotal) | `FACTURAS.ID_COMPRA`, `FACTURA_DETALLE` |
| RQF-009 Verificar Boleto | Los infantes tienen boleto sin asiento | `BOLETOS.ASIENTO` nulo solo para INFANTE |
| RQF-001 y «Yo también viajo» | El cliente puede tener fecha de nacimiento | `USUARIOS.FECHA_NACIMIENTO` |
| 9.1.5 Base de datos | 17 tablas, InnoDB y utf8mb4 (`utf8mb4_unicode_ci`); restricciones CHECK de estados, clases, tipos de pasajero, documentos y PNR | `Condor_MySQL.sql`, `migraciones/001_carrito_y_aviones.sql` |
| RNF-004 Persistencia en la nube | `condor_app` exige TLS y solo borra en las tres tablas temporales del carrito | `nube/00_MySQL_RDS_base_y_usuario.sql` |
| Parámetros | `CONDOR_DESCUENTO_NINO` 0,25, `CONDOR_TARIFA_INFANTE` 0,10, `CONDOR_RECARGO_PREFERENTE` 0,30 y `CONDOR_MINUTOS_RETENCION` 10 | Servidor (Fase 2) |
| Mensajes nuevos | «Su reserva venció y los asientos fueron liberados», «El carrito admite hasta 4 vuelos», «El carrito admite hasta 9 pasajeros», «Debe viajar al menos un adulto», «Cada infante debe viajar con un adulto distinto», «El documento ya está en el carrito», «Pasaporte no válido», «Los vuelos deben estar en orden de fecha», «Asigne un asiento a cada pasajero», «No hay N asientos juntos; le sugerimos la mejor ubicación disponible», «La reserva ya fue extendida», «Asiento ocupado: <código>», «Registre los pasajeros otra vez porque cambió la fecha del primer vuelo», «No hay asientos suficientes en este vuelo», «Un niño o un adulto con infante no puede ir en la salida de emergencia», «Carrito no disponible», «Solo un pasajero puede ser el titular», «Fecha de nacimiento no válida», «Código de reserva no válido», «Reserva no registrada», «Importe no válido», «Moneda no disponible», «No se pudo consultar la tasa de cambio» y «Servicio no disponible, intente más tarde» | Servidor (Fase 2) |
| RQF-005 Seleccionar Asiento (mapa) | `listarAsientos` ordena por fila y letra, marca como ocupados los asientos retenidos por un carrito y devuelve el estado LIBRE, OCUPADO o RETENIDO | `VueloWebService.listarAsientos` |
| Gestionar Carrito y Sugerir Asientos | Si el cliente ya tiene un carrito abierto y vigente, `crearCarrito` lo devuelve en lugar de abrir otro; el tipo de pasajero se calcula con la fecha del primer vuelo; la sugerencia no ubica niños ni adultos con infante en la salida de emergencia | `CarritoWebService` |
| Consultar vuelo de mayor valor | Excluye los vuelos agotados; si no queda ninguno responde «Vuelo no Disponible» | `VueloWebService.obtenerVueloMayorValor` |
| Nuevo: Consultar Compra por PNR | El cliente consulta su factura con el código de reserva | `CompraWebService.consultarCompra` |
| RQF-009 Verificar Boleto (abordaje) | El boleto informa el grupo de abordaje: 1 preferente, 2 compras con niños o infantes, 3 mitad posterior y 4 mitad delantera | `BoletoDTO.grupoAbordaje` |
| RQF-006 Comprar Boleto (precio) | `comprarBoleto` no cobra recargo por asiento preferente y respeta las retenciones del carrito | `CompraWebService.comprarBoleto` |
| Buscar Vuelos (móvil) | Si no hay vuelos en la fecha, el móvil muestra «Vuelo no Disponible» y sugiere las fechas futuras con vuelos disponibles en la ruta; los vuelos agotados se muestran sin poder elegirlos | `VueloWebService.listarCatalogoVuelos` |
| Consultar Rutas y Oficinas (móvil) | El móvil calcula la ruta por carretera con OSRM desde el teléfono y compara su duración con la del vuelo; la ubicación no se envía a Cóndor | OSRM |
| Datos de prueba | 20 vuelos en A320 y E190; GPS→GYE es el caso de «Vuelo no Disponible» (como en el ECUD4), y GYE→GPS da el mismo mensaje en cualquier día distinto del D+2, cuando sale CO108; CO112 UIO→OCC está lleno | `seed.sql` |
| Registrar Pasajeros (móvil) | El móvil valida la cédula y el pasaporte al salir del campo, muestra el tipo de pasajero calculado con la fecha del primer vuelo, ofrece «Yo también viajo» al primer adulto y pide el adulto que lleva a cada infante | `CarritoWebService.registrarPasajeros` |
| Seleccionar Asiento y Retener Asientos (móvil) | El cliente toca un pasajero y luego un asiento; el mapa cambia al instante y, si el servidor rechaza el asiento, vuelve atrás con el mensaje. La retención de 10 minutos empieza cuando todos los pasajeros del vuelo tienen asiento. «Extender» aparece en los últimos tres minutos | `listarAsientosCarrito`, `sugerirAsientos`, `asignarAsientos`, `extenderRetencion` |
| Pagar Carrito (móvil) | Antes de pagar se muestran el desglose por pasajero y tramo, el IVA, el equivalente en la moneda de referencia y, a crédito, la tabla de amortización del total con IVA; el pago pide confirmación | `pagarCarrito`, `CreditoWebService.simularAmortizacion` |
| Generar y Consultar Factura (móvil) | La factura muestra el PNR y un pase por pasajero y tramo con QR, embarque 30 minutos antes de la salida, puerta «—» y grupo de abordaje; el pase se puede compartir como imagen | `CompraWebService.consultarFactura`, `BoletoDTO.grupoAbordaje` |
| Nuevo: Mis viajes (móvil) | Lista las compras del cliente por PNR, separadas en próximas y pasadas, y abre la factura de cada una | `CompraWebService.listarMisCompras`, `consultarFactura` |
| Gestionar Carrito (móvil) | Inicio muestra la reserva abierta con su cuenta regresiva y permite retomarla o cancelarla; cerrar sesión no cancela el carrito en el servidor | `consultarCarrito`, `cancelarCarrito` |
| Nuevo: cliente de consola (Viajecitos Terminal) | Java 21 sin librerías externas; la URL del servidor se pasa como argumento y por omisión es el Payara local; menús numerados, tablas con bordes Unicode y colores que se apagan con `--sin-color`; ningún error cierra la aplicación | Todas las operaciones que usa el móvil |
| Buscar Vuelos y Consultar vuelo de mayor valor (consola) | El vuelo de mayor valor va en un recuadro doble y los demás en una tabla con su estado; sin vuelos, «Vuelo no Disponible» con las fechas sugeridas | `buscarVuelosPorFecha`, `obtenerVueloMayorValor`, `listarCatalogoVuelos` |
| Seleccionar Asiento y Retener Asientos (consola) | Mapa en texto con `[ ]` libre, `[X]` ocupado, `[R]` retenido, `[1]` a `[9]` pasajeros, `≡` alas y `»SALIDA«`; el asiento se elige por código y `S` o `SP` piden la sugerencia; cada pantalla del carrito muestra la cuenta regresiva | `listarAsientosCarrito`, `sugerirAsientos`, `asignarAsientos`, `extenderRetencion` |
| Pagar Carrito y Generar Factura (consola) | Desglose e IVA en tablas, crédito con la tabla de amortización y confirmación; la factura muestra el PNR espaciado y un pase en recuadro por pasajero y vuelo con el texto del código QR | `pagarCarrito`, `simularAmortizacion`, `consultarFactura` |
| Consultar Rutas y Oficinas (consola) | Tabla de alternativas por carretera con «MÁS CORTA» y «MÁS RÁPIDA» frente a la duración del vuelo; Oficinas pide latitud y longitud en lugar del GPS | OSRM, `listarOficinasActivas` |
| Mis viajes, Verificar Boleto, Convertir Moneda y Gestionar Carrito (consola) | Mis viajes separa próximos y pasados por PNR y abre la factura; Verificar boleto recibe el texto del QR sin sesión; la conversión exige sesión; Inicio muestra la reserva en curso con su cuenta regresiva y permite retomarla en el paso que falta o cancelarla | `listarMisCompras`, `consultarFactura`, `consultarBoleto`, `convertirMonto`, `consultarCarrito`, `cancelarCarrito` |
