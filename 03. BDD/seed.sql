-- revisado y aprobado por Marcos Escobar
-- Datos de prueba de CONDOR. Se ejecuta después de Condor_MySQL.sql, en MySQL 8.4 o MariaDB 11.4.
-- Los usuarios y sus claves están en nube/README_BD_NUBE.md.
--
-- Las fechas son relativas al día de carga (hora de Ecuador, aunque RDS trabaje en UTC):
--   @dia = carga + 2 días, @dia + 1 y @dia + 3 para los regresos.
-- Casos que deja preparados:
--   - UIO→GYE el @dia: CO101 89.00, CO102 132.50 y CO103 178.00 (mayor valor).
--   - GYE→UIO el @dia y el @dia + 3 con valores distintos, para ida y regreso.
--   - GYE→GPS sin regreso: GPS→GYE responde «Vuelo no Disponible».
--   - CO112 UIO→OCC, Embraer E190 lleno.
--   - CO103, Airbus A320 con la zona de las alas (filas 8 a 20) casi llena.
--   - El resto de vuelos con una ocupación de 25 a 60 %, comprada por el cliente semilla «varios».
--   - Compra familiar de ana (PNR FAM3KD): 2 tramos, un adulto, un niño y un infante sin asiento.

USE CONDOR;
SET NAMES utf8mb4;
START TRANSACTION;

SET @ahora := UTC_TIMESTAMP() - INTERVAL 5 HOUR;
SET @dia := DATE(@ahora) + INTERVAL 2 DAY;
SET @alfabeto := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';

INSERT INTO CIUDADES VALUES
    ('UIO','Quito','Pichincha','Ecuador',-0.180653,-78.467834),
    ('GYE','Guayaquil','Guayas','Ecuador',-2.171041,-79.922359),
    ('CUE','Cuenca','Azuay','Ecuador',-2.900128,-79.005897),
    ('MEC','Manta','Manabí','Ecuador',-0.967653,-80.708911),
    ('LOH','Loja','Loja','Ecuador',-3.993130,-79.204220),
    ('GPS','Baltra','Galápagos','Ecuador',-0.453758,-90.265914),
    ('ESM','Esmeraldas','Esmeraldas','Ecuador',0.968178,-79.651720),
    ('OCC','Coca','Orellana','Ecuador',-0.466657,-76.987185);

INSERT INTO AVIONES (ID_AVION, MODELO, FILAS, LETRAS, FILAS_PREFERENTES, FILAS_EMERGENCIA, FILA_ALA_INICIO, FILA_ALA_FIN) VALUES
    (1,'Airbus A320',30,'ABCDEF',4,'12,13',10,18),
    (2,'Embraer E190',25,'ACDF',3,'10',8,14);

-- CAPACIDAD = filas × letras del avión: A320 180, E190 100.
INSERT INTO VUELOS (ID_VUELO, NUMERO_VUELO, CIUDAD_ORIGEN, CIUDAD_DESTINO, VALOR, HORA_SALIDA, HORA_LLEGADA, CAPACIDAD, ID_AVION) VALUES
    (1,'CO101','UIO','GYE',89.00,TIMESTAMP(@dia,'07:00:00'),TIMESTAMP(@dia,'07:55:00'),100,2),
    (2,'CO102','UIO','GYE',132.50,TIMESTAMP(@dia,'12:00:00'),TIMESTAMP(@dia,'12:55:00'),180,1),
    (3,'CO103','UIO','GYE',178.00,TIMESTAMP(@dia,'17:00:00'),TIMESTAMP(@dia,'17:55:00'),180,1),
    (4,'CO104','GYE','UIO',94.00,TIMESTAMP(@dia,'08:00:00'),TIMESTAMP(@dia,'08:55:00'),100,2),
    (5,'CO105','GYE','UIO',156.00,TIMESTAMP(@dia,'15:00:00'),TIMESTAMP(@dia,'15:55:00'),180,1),
    (6,'CO106','UIO','CUE',75.00,TIMESTAMP(@dia,'09:00:00'),TIMESTAMP(@dia,'09:55:00'),100,2),
    (7,'CO107','CUE','UIO',81.00,TIMESTAMP(@dia,'18:00:00'),TIMESTAMP(@dia,'18:55:00'),100,2),
    (8,'CO108','GYE','GPS',223.00,TIMESTAMP(@dia,'10:00:00'),TIMESTAMP(@dia,'11:50:00'),180,1),
    (9,'CO109','UIO','MEC',64.00,TIMESTAMP(@dia,'12:00:00'),TIMESTAMP(@dia,'12:45:00'),100,2),
    (10,'CO110','UIO','LOH',103.00,TIMESTAMP(@dia,'14:00:00'),TIMESTAMP(@dia,'15:05:00'),100,2),
    (11,'CO111','UIO','ESM',82.00,TIMESTAMP(@dia,'16:00:00'),TIMESTAMP(@dia,'16:40:00'),100,2),
    (12,'CO112','UIO','OCC',99.00,TIMESTAMP(@dia,'18:00:00'),TIMESTAMP(@dia,'18:35:00'),100,2),
    (13,'CO113','GYE','UIO',118.00,TIMESTAMP(@dia + INTERVAL 3 DAY,'09:00:00'),TIMESTAMP(@dia + INTERVAL 3 DAY,'09:55:00'),180,1),
    (14,'CO114','GYE','UIO',165.00,TIMESTAMP(@dia + INTERVAL 3 DAY,'19:00:00'),TIMESTAMP(@dia + INTERVAL 3 DAY,'19:55:00'),180,1),
    (15,'CO115','CUE','UIO',88.00,TIMESTAMP(@dia + INTERVAL 3 DAY,'07:30:00'),TIMESTAMP(@dia + INTERVAL 3 DAY,'08:25:00'),100,2),
    (16,'CO116','MEC','UIO',69.00,TIMESTAMP(@dia + INTERVAL 3 DAY,'13:30:00'),TIMESTAMP(@dia + INTERVAL 3 DAY,'14:15:00'),100,2),
    (17,'CO117','UIO','GYE',145.00,TIMESTAMP(@dia + INTERVAL 1 DAY,'10:00:00'),TIMESTAMP(@dia + INTERVAL 1 DAY,'10:55:00'),180,1),
    (18,'CO118','GYE','CUE',72.00,TIMESTAMP(@dia,'11:00:00'),TIMESTAMP(@dia,'11:45:00'),100,2),
    (19,'CO119','LOH','UIO',108.00,TIMESTAMP(@dia + INTERVAL 3 DAY,'16:00:00'),TIMESTAMP(@dia + INTERVAL 3 DAY,'17:05:00'),100,2),
    (20,'CO120','OCC','UIO',95.00,TIMESTAMP(@dia + INTERVAL 3 DAY,'08:00:00'),TIMESTAMP(@dia + INTERVAL 3 DAY,'08:35:00'),100,2);

-- Asientos según el avión de cada vuelo, generados con un CTE recursivo de números.
INSERT INTO ASIENTOS (ID_VUELO, CODIGO_ASIENTO, CLASE, FILA, LETRA, SALIDA_EMERGENCIA)
WITH RECURSIVE NUMEROS (N) AS (
    SELECT 1 UNION ALL SELECT N + 1 FROM NUMEROS WHERE N < 60
)
SELECT v.ID_VUELO,
       CONCAT(f.N, SUBSTRING(a.LETRAS, l.N, 1)),
       IF(f.N <= a.FILAS_PREFERENTES, 'PREFERENTE', 'ECONOMICA'),
       f.N,
       SUBSTRING(a.LETRAS, l.N, 1),
       FIND_IN_SET(f.N, a.FILAS_EMERGENCIA) > 0
FROM VUELOS v
JOIN AVIONES a ON a.ID_AVION = v.ID_AVION
JOIN NUMEROS f ON f.N <= a.FILAS
JOIN NUMEROS l ON l.N <= CHAR_LENGTH(a.LETRAS);

INSERT INTO USUARIOS (ID_USUARIO, CEDULA, NOMBRES, CORREO, USUARIO, CLAVE, TIPO, FECHA_NACIMIENTO) VALUES
    (1,'1710034065','Ana Torres','ana@example.test','ana','00000000000000000000000000000000:d459225be007420d3f48617223eda89d56681c8ba59a664402cc83d7c3e22221','CLIENTE','1990-05-14'),
    (2,'0912345675','Luis Mora','luis@example.test','luis','01010101010101010101010101010101:944c96a7d75ec5a41b4ebc654e1c02d248764c8ae7e23e1fb7b51b7d97e97792','CLIENTE','1985-09-02'),
    (3,'1712345675','Elena Ruiz','elena@example.test','empleado','02020202020202020202020202020202:048c94f54a92e8c1de0cb7589461e90ec4ec7eae0f2ebca5c2551ac8560d9b15','EMPLEADO',NULL),
    (4,'1710000017','Monster','monster@example.test','monster','55786a0b044e83d6ef1cbaef6242c0d1:a47edae6b41a78eddb97d24ae2376ae55578b5c4ec03ae0c2dad3d37fe9264e2','CLIENTE',NULL),
    -- Cliente semilla: compra la ocupación de los vuelos. Su clave es aleatoria y no se publica.
    (5,'1723456784','Reservas Varias','varios@example.test','varios','14400e05dc064567d8c150a34f1f1fa2:4478191e5cdd67d88e6445f5d0e363ef60be16891993ebd121e829305bd7ee7d','CLIENTE',NULL);

-- Compras fijas para las pruebas manuales:
--   1 y 2: compras de un boleto de ana (1A) y luis (1C) en CO112 (como las hacía comprarBoleto,
--          sin recargo). El E190 no tiene asiento B.
--   3: compra familiar de ana, ida CO106 y regreso CO115, con su hijo y su bebé en brazos.
INSERT INTO COMPRAS (ID_COMPRA, CODIGO_RESERVA, ID_CLIENTE, ID_CARRITO, CLAVE_IDEMPOTENCIA, FECHA) VALUES
    (1,'CND4QX',1,NULL,'seed-1',@ahora),
    (2,'LMR8TZ',2,NULL,'seed-2',@ahora),
    (3,'FAM3KD',1,NULL,'seed-familia',@ahora);

INSERT INTO PASAJEROS (ID_PASAJERO, ID_COMPRA, NUMERO, NOMBRES, TIPO_DOCUMENTO, NUMERO_DOCUMENTO, FECHA_NACIMIENTO, TIPO_PASAJERO, ID_ACOMPANANTE) VALUES
    (1,1,1,'Ana Torres','CEDULA','1710034065','1990-05-14','ADULTO',NULL),
    (2,2,1,'Luis Mora','CEDULA','0912345675','1985-09-02','ADULTO',NULL),
    (3,3,1,'Ana Torres','CEDULA','1710034065','1990-05-14','ADULTO',NULL),
    (4,3,2,'Mateo Torres','CEDULA','1750987651',@dia - INTERVAL 8 YEAR,'NINO',NULL),
    (5,3,3,'Emilia Torres','CEDULA','1751234566',@dia - INTERVAL 10 MONTH,'INFANTE',3);

-- Tarifas: ADULTO 100 %, NINO 75 %, INFANTE 10 %; sin asientos preferentes.
INSERT INTO BOLETOS (ID_BOLETO, ID_VUELO, ID_CLIENTE, ASIENTO, CODIGO_QR, CLAVE_IDEMPOTENCIA, FECHA_COMPRA, ID_COMPRA, ID_PASAJERO, TIPO_PASAJERO, TARIFA) VALUES
    (1,12,1,'1A','VIAJECITOS|BOLETO|d2822c8d-96ba-4edd-b674-39947ef877a0','seed-1',@ahora,1,1,'ADULTO',99.00),
    (2,12,2,'1C','VIAJECITOS|BOLETO|14e803b2-9963-42bb-b6e4-431c8e015085','seed-2',@ahora,2,2,'ADULTO',99.00),
    (3,6,1,'14C','VIAJECITOS|BOLETO|fe06b4aa-beb2-4836-b753-6e88287016a5','1db2f9f9-0623-47da-8a0c-c337da650072',@ahora,3,3,'ADULTO',75.00),
    (4,6,1,'14A','VIAJECITOS|BOLETO|d86451e3-a39f-42b5-9e68-8e886a20c5b7','a67aab69-f05c-4159-b75f-5d3cc1cf9357',@ahora,3,4,'NINO',56.25),
    (5,6,1,NULL,'VIAJECITOS|BOLETO|ea8fff77-caa4-47a4-b253-5a667c9d34ba','e7d2ee6a-5d87-4893-9b68-37600ec80d4e',@ahora,3,5,'INFANTE',7.50),
    (6,15,1,'16C','VIAJECITOS|BOLETO|f5215bab-7e88-43d4-b29d-12f89493bd9b','add06d18-5271-4331-8912-28da8cde149b',@ahora,3,3,'ADULTO',88.00),
    (7,15,1,'16A','VIAJECITOS|BOLETO|2b0f1f6e-3c1a-4d55-9a8e-6f1d2c7b9e41','5c3e8a71-0d42-4f6b-8b19-7a2e4d6c1f03',@ahora,3,4,'NINO',66.00),
    (8,15,1,NULL,'VIAJECITOS|BOLETO|9e7d4c2b-1a0f-4e8d-b6c5-3f2a1e0d9c87','3a9b8c7d-6e5f-4a1b-9c2d-8e7f6a5b4c3d',@ahora,3,5,'INFANTE',8.80);

-- La compra 1 y 2 traen el mismo total que el seed anterior (99.00 + IVA 14.85).
-- Compra 3: subtotal 301.55, IVA 45.23 y total 346.78.
INSERT INTO FACTURAS (NUMERO_FACTURA, ID_BOLETO, SUBTOTAL, IVA, TOTAL, FORMA_PAGO, MONEDA_REFERENCIA, TASA, TOTAL_REFERENCIA, FECHA, ID_COMPRA) VALUES
    (1,1,99.00,14.85,113.85,'CONTADO','USD',1,113.85,@ahora,1),
    (2,2,99.00,14.85,113.85,'CONTADO','USD',1,113.85,@ahora,2),
    (3,3,301.55,45.23,346.78,'CONTADO','USD',1,346.78,@ahora,3);

INSERT INTO FACTURA_DETALLE (NUMERO_FACTURA, LINEA, ID_BOLETO, TARIFA_BASE, DESCUENTO, RECARGO, SUBTOTAL) VALUES
    (1,1,1,99.00,0.00,0.00,99.00),
    (2,1,2,99.00,0.00,0.00,99.00),
    (3,1,3,75.00,0.00,0.00,75.00),
    (3,2,4,75.00,18.75,0.00,56.25),
    (3,3,5,75.00,67.50,0.00,7.50),
    (3,4,6,88.00,0.00,0.00,88.00),
    (3,5,7,88.00,22.00,0.00,66.00),
    (3,6,8,88.00,79.20,0.00,8.80);

-- Ocupación: cada asiento elegido es una compra de contado de un adulto, hecha por «varios».
-- El porcentaje de cada vuelo está en PORCENTAJE; CRC32 elige los asientos siempre igual.
CREATE TEMPORARY TABLE OCUPACION_SEMILLA (
    N INT AUTO_INCREMENT PRIMARY KEY,
    ID_VUELO INT NOT NULL,
    CODIGO_ASIENTO VARCHAR(5) NOT NULL,
    VALOR DECIMAL(10,2) NOT NULL,
    RECARGO DECIMAL(10,2) NOT NULL,
    FECHA DATETIME NULL,
    H BIGINT NULL,
    PNR CHAR(6) NULL
);

INSERT INTO OCUPACION_SEMILLA (ID_VUELO, CODIGO_ASIENTO, VALOR, RECARGO)
SELECT a.ID_VUELO, a.CODIGO_ASIENTO, v.VALOR,
       IF(a.CLASE = 'PREFERENTE', ROUND(v.VALOR * 0.30, 2), 0)
FROM ASIENTOS a
JOIN VUELOS v ON v.ID_VUELO = a.ID_VUELO
-- Porcentaje por ID_VUELO (CO101 = 1 … CO120 = 20); CO112 queda lleno.
JOIN (SELECT 1 AS ID, 35 AS PORCENTAJE UNION ALL SELECT 2, 45 UNION ALL SELECT 3, 20 UNION ALL
      SELECT 4, 30 UNION ALL SELECT 5, 50 UNION ALL SELECT 6, 40 UNION ALL SELECT 7, 28 UNION ALL
      SELECT 8, 50 UNION ALL SELECT 9, 30 UNION ALL SELECT 10, 35 UNION ALL SELECT 11, 28 UNION ALL
      SELECT 12, 100 UNION ALL SELECT 13, 40 UNION ALL SELECT 14, 55 UNION ALL SELECT 15, 30 UNION ALL
      SELECT 16, 29 UNION ALL SELECT 17, 45 UNION ALL SELECT 18, 33 UNION ALL SELECT 19, 38 UNION ALL
      SELECT 20, 42) o
  ON o.ID = v.ID_VUELO
WHERE NOT EXISTS (SELECT 1 FROM BOLETOS b WHERE b.ID_VUELO = a.ID_VUELO AND b.ASIENTO = a.CODIGO_ASIENTO)
  -- CO103: zona de las alas (filas 8 a 20) llena salvo tres asientos sueltos.
  AND NOT (v.ID_VUELO = 3 AND a.CODIGO_ASIENTO IN ('9C','14D','19A'))
  AND (MOD(CRC32(CONCAT(v.NUMERO_VUELO, '-', a.CODIGO_ASIENTO)), 100) < o.PORCENTAJE
       OR (v.ID_VUELO = 3 AND a.FILA BETWEEN 8 AND 20))
ORDER BY a.ID_VUELO, a.FILA, a.LETRA;

-- PNR: el número de compra pasa por una biyección módulo 32^6 y se escribe en base 32 con el
-- alfabeto sin O, 0, I ni 1. Dos compras distintas nunca reciben el mismo código.
UPDATE OCUPACION_SEMILLA
SET FECHA = @ahora - INTERVAL (1 + MOD(N * 7, 20)) DAY - INTERVAL MOD(N * 13, 600) MINUTE,
    H = MOD((N + 3) * 387420489, 1073741824);

UPDATE OCUPACION_SEMILLA
SET PNR = CONCAT(SUBSTRING(@alfabeto, 1 + MOD(H DIV 33554432, 32), 1),
                 SUBSTRING(@alfabeto, 1 + MOD(H DIV 1048576, 32), 1),
                 SUBSTRING(@alfabeto, 1 + MOD(H DIV 32768, 32), 1),
                 SUBSTRING(@alfabeto, 1 + MOD(H DIV 1024, 32), 1),
                 SUBSTRING(@alfabeto, 1 + MOD(H DIV 32, 32), 1),
                 SUBSTRING(@alfabeto, 1 + MOD(H, 32), 1));

-- Las llaves siguen a las fijas: compra N + 3, pasajero N + 5, boleto y factura N + 8 y N + 3.
INSERT INTO COMPRAS (ID_COMPRA, CODIGO_RESERVA, ID_CLIENTE, ID_CARRITO, CLAVE_IDEMPOTENCIA, FECHA)
SELECT N + 3, PNR, 5, NULL, CONCAT('seed-ocupacion-', N), FECHA FROM OCUPACION_SEMILLA;

INSERT INTO PASAJEROS (ID_PASAJERO, ID_COMPRA, NUMERO, NOMBRES, TIPO_DOCUMENTO, NUMERO_DOCUMENTO, FECHA_NACIMIENTO, TIPO_PASAJERO, ID_ACOMPANANTE)
SELECT N + 5, N + 3, 1,
       CONCAT(ELT(1 + MOD(N, 16), 'María','José','Lucía','Carlos','Valeria','Andrés','Camila','Diego',
                                  'Gabriela','Javier','Sofía','Miguel','Daniela','Fernando','Paula','Ricardo'),
              ' ',
              ELT(1 + MOD(N * 7, 15), 'Andrade','Benítez','Cevallos','Delgado','Espinoza','Flores','Guerrero',
                                      'Herrera','Jaramillo','León','Molina','Naranjo','Ortiz','Paredes','Salazar')),
       'PASAPORTE', CONCAT('EC', LPAD(N, 7, '0')),
       DATE('1960-01-01') + INTERVAL MOD(CRC32(N), 13000) DAY,
       'ADULTO', NULL
FROM OCUPACION_SEMILLA;

INSERT INTO BOLETOS (ID_BOLETO, ID_VUELO, ID_CLIENTE, ASIENTO, CODIGO_QR, CLAVE_IDEMPOTENCIA, FECHA_COMPRA, ID_COMPRA, ID_PASAJERO, TIPO_PASAJERO, TARIFA)
SELECT N + 8, ID_VUELO, 5, CODIGO_ASIENTO, CONCAT('VIAJECITOS|BOLETO|', UUID()), UUID(), FECHA,
       N + 3, N + 5, 'ADULTO', VALOR + RECARGO
FROM OCUPACION_SEMILLA;

INSERT INTO FACTURAS (NUMERO_FACTURA, ID_BOLETO, SUBTOTAL, IVA, TOTAL, FORMA_PAGO, MONEDA_REFERENCIA, TASA, TOTAL_REFERENCIA, FECHA, ID_COMPRA)
SELECT N + 3, N + 8, VALOR + RECARGO, ROUND((VALOR + RECARGO) * 0.15, 2),
       VALOR + RECARGO + ROUND((VALOR + RECARGO) * 0.15, 2), 'CONTADO', 'USD', 1,
       VALOR + RECARGO + ROUND((VALOR + RECARGO) * 0.15, 2), FECHA, N + 3
FROM OCUPACION_SEMILLA;

INSERT INTO FACTURA_DETALLE (NUMERO_FACTURA, LINEA, ID_BOLETO, TARIFA_BASE, DESCUENTO, RECARGO, SUBTOTAL)
SELECT N + 3, 1, N + 8, VALOR, 0, RECARGO, VALOR + RECARGO FROM OCUPACION_SEMILLA;

DROP TEMPORARY TABLE OCUPACION_SEMILLA;

INSERT INTO OFICINAS (NOMBRE, DIRECCION, CIUDAD, TIPO, LATITUD, LONGITUD, HORARIO, TELEFONO) VALUES
    ('Viajecitos Quito','Av. Amazonas','UIO','OFICINA',-0.199887,-78.488983,'09:00 a 18:00','020000001'),
    ('Aeropuerto Mariscal Sucre','Tababela','UIO','AEROPUERTO',-0.129166,-78.357500,'24 horas','020000002'),
    ('Viajecitos Guayaquil','Av. 9 de Octubre','GYE','OFICINA',-2.189412,-79.884525,'09:00 a 18:00','040000001'),
    ('Aeropuerto José Joaquín de Olmedo','Av. de las Américas','GYE','AEROPUERTO',-2.157420,-79.883560,'24 horas','040000002'),
    ('Viajecitos Cuenca','Av. España','CUE','OFICINA',-2.895500,-78.994120,'09:00 a 18:00','070000001'),
    ('Aeropuerto Mariscal La Mar','Av. España','CUE','AEROPUERTO',-2.889470,-78.984413,'06:00 a 22:00','070000002');

COMMIT;
