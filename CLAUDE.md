# Aerolíneas Cóndor y Viajecitos SA

Proyecto integrador de Arquitectura de Software (NRC 36883, ESPE). Aerolíneas Cóndor expone servicios SOAP sobre la base `CONDOR`, y Viajecitos SA los consume desde cuatro clientes que solo se comunican con el servidor por SOAP. Marcos Escobar mantiene el servidor, la base de datos, el cliente móvil y el de consola, mientras que la web y el escritorio son de un compañero.

| Carpeta | Contenido | Responsable |
|---|---|---|
| `03. BDD/` | Esquema, seed, migraciones, `docker-compose.yml` y guía de RDS | Marcos |
| `04. SERVIDOR/WS_CONDOR_JAVA_SOAP/` | Servidor SOAP (Java 17, Jakarta EE, Metro, Payara) | Marcos |
| `04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/` | Cliente Android (pendiente) | Marcos |
| `04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/` | Cliente de consola (pendiente) | Marcos |
| `04. CLIWEB/`, `04. CLIESC/` | Web (JSP y Servlets) y escritorio | Compañero, **no se modifican** |

Las observaciones sobre la web o el escritorio se anotan en `04. SERVIDOR/CAMBIOS_PARA_CLIENTES.md`. El proyecto de referencia de solo lectura es EurekaBank SOAP Java (`PARCIAL_1/CONBDD/TG.2.1. ...`), y su `CLAUDE.md` reúne los problemas de entorno ya resueltos (drivers en `domain1/lib`, `fallbackToSystemKeyStore=false`, `stop-domain` y `start-domain` en lugar de `restart-domain`).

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

## Pendiente

- **Urgente, fuera del código:** `DBConfig.java` del commit inicial tiene como valores por omisión el endpoint, el usuario maestro y la clave de RDS, y el repositorio de GitHub es público. Marcos debe cambiar la clave del usuario maestro y limitar el grupo de seguridad a las IP del equipo. La Fase 2 quita esos valores del código, pero la clave sigue en el historial.
- La migración 001 no se ha ejecutado contra RDS.

## Contexto para la Fase 2 (servidor)

- `DBConfig` debe usar por omisión `jdbc:mariadb://localhost:3306/CONDOR` con `root/root` y elegir el driver por el prefijo de la URL.
- El servidor calcula todas las fechas con la hora de Ecuador y las envía como parámetros, porque RDS está en UTC.
- `listarAsientos` debe marcar como ocupados también los asientos retenidos por un carrito vigente, y ordenar por `FILA` y `LETRA`.
- Los asientos disponibles son los que no tienen boleto ni una retención vigente (`RETENCIONES_ASIENTO.VENCE` posterior a la hora actual) de otro carrito. Al asignar, se bloquean el carrito y los asientos con `FOR UPDATE` en orden de código, se borran las retenciones vencidas y se insertan las nuevas; la llave primaria de `RETENCIONES_ASIENTO` es la última defensa.
- El PNR usa el alfabeto `ABCDEFGHJKLMNPQRSTUVWXYZ23456789`; se genera al azar y se reintenta si choca con el UNIQUE.
- `comprarBoleto` debe crear `COMPRAS`, `PASAJEROS` (el titular), el boleto con `ID_COMPRA`, `ID_PASAJERO` y `TARIFA`, la factura con `ID_COMPRA` y una línea de `FACTURA_DETALLE`.
- La auditoría de la Fase 0 lista además las correcciones de mensajes, el importe cero en la conversión, el error de Frankfurter, el mayor valor sin vuelos agotados y las pruebas que faltan.

## Cambios para la documentación

Lista para que Marcos actualice el ERS y el ECUD.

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
| Mensajes nuevos | «Su reserva venció y los asientos fueron liberados», «El carrito admite hasta 4 vuelos», «El carrito admite hasta 9 pasajeros», «Debe viajar al menos un adulto», «Cada infante debe viajar con un adulto distinto», «El documento ya está en el carrito», «Pasaporte no válido», «Los vuelos deben estar en orden de fecha», «Asigne un asiento a cada pasajero», «No hay N asientos juntos; le sugerimos la mejor ubicación disponible», «La reserva ya fue extendida», «Asiento ocupado: <código>» | Servidor (Fase 2) |
| Datos de prueba | 20 vuelos en A320 y E190; GPS→GYE es el caso de «Vuelo no Disponible» (como en el ECUD4) | `seed.sql` |
