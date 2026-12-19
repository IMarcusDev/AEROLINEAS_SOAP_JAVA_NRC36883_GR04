# Base de datos CONDOR en Amazon RDS

Esta guía explica cómo crear la base de Aerolíneas Cóndor en Amazon RDS for MySQL 8.4, cómo cargar el esquema y los datos de prueba, y cómo actualizar una base que ya tiene datos. El servidor `WS_CONDOR_JAVA_SOAP` se conecta a ella desde las laptops del equipo, mientras que en local se usa MariaDB 11.4 con `docker-compose.yml`.

| Script | Para qué sirve |
|---|---|
| `nube/00_MySQL_RDS_base_y_usuario.sql` | Crea la base `CONDOR` y el usuario de la aplicación `condor_app`. |
| `Condor_MySQL.sql` | Crea las 17 tablas. **Borra las tablas si ya existen.** |
| `seed.sql` | Carga los datos de prueba, con fechas relativas al día de carga. |
| `migraciones/001_carrito_y_aviones.sql` | Actualiza una base anterior al carrito sin borrar datos. |

## 1. Crear la instancia (Amazon RDS > Create database)

| Opción | Valor |
|---|---|
| Método | Standard create |
| Motor y versión | MySQL 8.4 |
| Plantilla | Free tier (o Dev/Test) |
| Identificador | `condor-mysql` |
| Usuario maestro | `admin` |
| Clase | `db.t4g.micro` |
| Almacenamiento | 20 GB gp3, sin autoescalado |
| Disponibilidad | Single-AZ |
| Acceso público | Sí, porque los servidores corren en las laptops del equipo |
| Grupo de seguridad | Uno nuevo: `condor-mysql-sg` |
| Puerto | 3306 |
| Copias de seguridad | De 1 a 7 días |

Cuando la instancia está en estado *Available*, su **endpoint** aparece en la pestaña *Connectivity & security*, por ejemplo `condor-mysql.xxxxxxxx.us-east-1.rds.amazonaws.com`.

En *EC2 > Security Groups > condor-mysql-sg > Inbound rules* se deja **solo** la regla MySQL/Aurora en el puerto 3306 con origen *My IP*, una por cada integrante que ejecuta el servidor. La regla `0.0.0.0/0` expone la base a cualquiera, así que no se usa; si cambia la IP de una casa, se actualiza su regla.

## 2. Crear la base, el usuario y las tablas

Antes de empezar, se reemplaza `CAMBIAR_CLAVE_CONDOR` en `nube/00_MySQL_RDS_base_y_usuario.sql` por una clave segura, que se comparte con el equipo por un canal privado. Esa clave y la del usuario `admin` **nunca se suben al repositorio** ni se escriben en el código: el servidor las lee de variables de entorno (sección 5).

Los comandos se ejecutan dentro de la carpeta `03. BDD`, con el endpoint de la instancia en lugar de `<endpoint>`. MySQL Workbench sirve igual si se abren y ejecutan los archivos en el mismo orden.

```bash
mysql -h <endpoint> -P 3306 -u admin -p --ssl-mode=REQUIRED --default-character-set=utf8mb4 < nube/00_MySQL_RDS_base_y_usuario.sql
mysql -h <endpoint> -P 3306 -u admin -p --ssl-mode=REQUIRED --default-character-set=utf8mb4 CONDOR < Condor_MySQL.sql
mysql -h <endpoint> -P 3306 -u admin -p --ssl-mode=REQUIRED --default-character-set=utf8mb4 CONDOR < seed.sql
```

El usuario `condor_app` lee, inserta y actualiza en toda la base, pero solo puede borrar filas en `RETENCIONES_ASIENTO`, `CARRITO_TRAMOS` y `CARRITO_PASAJEROS`, que son las tablas temporales del carrito. Ese permiso lo da `Condor_MySQL.sql` al final, porque MySQL exige que la tabla exista antes de conceder un permiso sobre ella. Además, `condor_app` solo entra con conexión cifrada (TLS) y no puede crear ni borrar tablas.

Los vuelos del seed salen dos días después de la carga y sus regresos, uno y tres días más tarde. Antes de la defensa conviene volver a ejecutar `Condor_MySQL.sql` y `seed.sql` para que las fechas queden en el futuro, sabiendo que eso borra las compras hechas hasta entonces.

## 3. Si la base ya existía: migración 001 (carrito y aviones)

La migración actualiza una base creada con el esquema anterior al carrito sin borrar ninguna fila. Agrega los aviones A320 y E190, completa los asientos de cada vuelo según su avión, crea las tablas del carrito, de las compras y de los pasajeros, y convierte cada boleto anterior en una compra con su código de reserva (PNR) y su línea de factura. Los vuelos que ya existían quedan en el A320, de modo que pasan a tener 180 asientos. Ninguna columna se quita ni cambia de nombre, por lo que `comprarBoleto` y la web siguen funcionando.

```bash
mysql -h <endpoint> -P 3306 -u admin -p --ssl-mode=REQUIRED --default-character-set=utf8mb4 CONDOR < migraciones/001_carrito_y_aviones.sql
```

Se ejecuta con el usuario `admin` y se puede repetir sin duplicar nada. Si un servidor anterior al carrito vendió boletos después de la migración, basta con ejecutarla otra vez para que esas ventas reciban su compra. Al final muestra una tabla de conteos en la que `BOLETOS_SIN_COMPRA` y `FACTURAS_SIN_COMPRA` deben valer 0.

La migración no carga los vuelos nuevos del seed. Para tener los 20 vuelos de prueba hay que recargar la base como indica la sección 2.

## 4. Verificar

```sql
SELECT 'CIUDADES' T, COUNT(*) N FROM CIUDADES UNION ALL SELECT 'AVIONES', COUNT(*) FROM AVIONES UNION ALL
SELECT 'VUELOS', COUNT(*) FROM VUELOS UNION ALL SELECT 'ASIENTOS', COUNT(*) FROM ASIENTOS UNION ALL
SELECT 'USUARIOS', COUNT(*) FROM USUARIOS UNION ALL SELECT 'COMPRAS', COUNT(*) FROM COMPRAS UNION ALL
SELECT 'PASAJEROS', COUNT(*) FROM PASAJEROS UNION ALL SELECT 'BOLETOS', COUNT(*) FROM BOLETOS UNION ALL
SELECT 'FACTURAS', COUNT(*) FROM FACTURAS UNION ALL SELECT 'FACTURA_DETALLE', COUNT(*) FROM FACTURA_DETALLE UNION ALL
SELECT 'OFICINAS', COUNT(*) FROM OFICINAS;
```

Después de una carga nueva, el resultado esperado es CIUDADES 8, AVIONES 2, VUELOS 20, ASIENTOS 2560, USUARIOS 5, COMPRAS 1132, PASAJEROS 1134, BOLETOS 1137, FACTURAS 1132, FACTURA_DETALLE 1137 y OFICINAS 6. Los conteos son iguales en MySQL 8.4 y en MariaDB 11.4, porque los asientos ocupados se eligen con `CRC32` y no al azar.

Para comprobar el usuario de la aplicación, se entra con `condor_app` y su clave y se ejecuta `SELECT COUNT(*) FROM VUELOS`. Un `DELETE FROM BOLETOS` con ese usuario debe fallar por falta de permisos.

## 5. Datos que se pasan al equipo

| Dato | Valor |
|---|---|
| Endpoint | `<endpoint>` |
| Puerto | 3306 |
| Base | `CONDOR` |
| Usuario | `condor_app` |
| Clave | Por canal privado |

El servidor lee la conexión de tres variables de entorno, configuradas en la consola desde la que se inicia Payara:

- `CONDOR_DB_URL`: `jdbc:mysql://<endpoint>:3306/CONDOR?sslMode=REQUIRED&fallbackToSystemKeyStore=false&serverTimezone=America/Guayaquil`
- `CONDOR_DB_USER`: `condor_app`
- `CONDOR_DB_PASSWORD`: la clave de `condor_app`

La URL usa el driver MySQL Connector/J (`mysql-connector-j-9.3.0.jar` en `glassfish/domains/domain1/lib` de Payara), ya que el driver de MariaDB que se usa en local no es el indicado para MySQL 8.4. El parámetro `fallbackToSystemKeyStore=false` es obligatorio en Payara: sin él, Connector/J presenta el `keystore.p12` del dominio como certificado de cliente, MySQL rechaza la conexión y el servicio responde «Servicio no disponible, intente más tarde». `sslMode=REQUIRED` cifra la conexión; para verificar además la identidad del servidor se usa `sslMode=VERIFY_IDENTITY` y se importa el certificado de la CA de RDS en el almacén de confianza de la JVM. Si el dominio ya estaba activo, se detiene con `asadmin stop-domain` y se inicia con `asadmin start-domain` desde la consola con las variables, porque `restart-domain` conserva el entorno anterior.

RDS trabaja en UTC, mientras que el servidor calcula las fechas (compras, retenciones de asientos, vencimiento del carrito) con la hora de Ecuador y las envía a la base. Por eso ninguna consulta del servidor usa `NOW()`.

## 6. Usuarios de prueba

| Usuario | Clave | Tipo | Para qué sirve |
|---|---|---|---|
| `ana` | `Cliente123!` | Cliente | Compras CND4QX (CO112, asiento 1A) y FAM3KD (familia en CO106 y CO115, con un niño y un infante sin asiento). Tiene fecha de nacimiento para «Yo también viajo». |
| `luis` | `Cliente123!` | Cliente | Compra LMR8TZ (CO112, asiento 1C). |
| `monster` | `monster9` | Cliente | Sin compras y sin fecha de nacimiento, para probar que el cliente la pide. |
| `empleado` | `Empleado123!` | Empleado | Mantenimiento de oficinas. |
| `varios` | No se publica | Cliente | Cliente semilla que compra la ocupación de los vuelos. No inicia sesión. |

Las claves se guardan con PBKDF2-HMAC-SHA256, 210 000 iteraciones y una sal de 16 bytes. Sirven solo para pruebas y se publican aquí por eso; en una base real se crean usuarios con claves propias.

Códigos QR de prueba para «Verificar boleto»:

- `VIAJECITOS|BOLETO|d2822c8d-96ba-4edd-b674-39947ef877a0`: Ana Torres, CO112, asiento 1A.
- `VIAJECITOS|BOLETO|ea8fff77-caa4-47a4-b253-5a667c9d34ba`: Emilia Torres, infante sin asiento, CO106.

## 7. Casos que deja preparados el seed

| Caso | Datos |
|---|---|
| Varios precios el mismo día | UIO→GYE: CO101 89,00 (E190), CO102 132,50 (A320) y CO103 178,00 (A320, mayor valor). |
| Ida y regreso | GYE→UIO el mismo día (94,00 y 156,00) y tres días después (118,00 y 165,00). También UIO↔CUE, UIO↔MEC, UIO↔LOH y UIO↔OCC. |
| «Vuelo no Disponible» | GPS→GYE: no tiene vuelos, porque GYE→GPS (CO108) no tiene regreso. |
| Vuelo lleno | CO112 UIO→OCC, Embraer E190 con sus 100 asientos vendidos. |
| Zona central casi llena | CO103: las filas 8 a 20 del A320 están vendidas, salvo 9C, 14D y 19A, así que la sugerencia de asientos para un grupo se aleja de las alas. |
| Ocupación realista | El resto de vuelos tiene entre 25 y 60 % de asientos vendidos. |

## 8. Costos

La instancia se mantiene en las clases y el tamaño de la sección 1, en Single-AZ y con 20 GB. En *Billing > Budgets* conviene crear un presupuesto con alerta, por ejemplo de 5 USD. Cuando no se usa, la instancia se detiene con *Actions > Stop temporarily*, teniendo en cuenta que AWS la enciende de nuevo a los 7 días. Al terminar el semestre se elimina, y si se quieren conservar los datos se toma antes un snapshot.
