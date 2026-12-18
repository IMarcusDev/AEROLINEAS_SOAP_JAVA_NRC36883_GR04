-- revisado y aprobado por Marcos Escobar
-- Paso 0 en Amazon RDS for MySQL 8.4: crea la base CONDOR y el usuario de la aplicación.
-- Ejecútelo UNA vez, conectado con el usuario maestro de la instancia (admin). Luego ejecute
-- Condor_MySQL.sql y seed.sql (ver README_BD_NUBE.md). Se puede repetir sin error.
--
-- Antes de ejecutarlo, cambie CAMBIAR_CLAVE_CONDOR por una clave segura y compártala con el
-- equipo por un canal privado. No la suba al repositorio.

CREATE DATABASE IF NOT EXISTS CONDOR
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- Usuario de la aplicación: lee y escribe datos, pero no crea ni borra tablas.
-- SELECT ... FOR UPDATE, que usan las transacciones del servidor, necesita SELECT y UPDATE.
CREATE USER IF NOT EXISTS 'condor_app'@'%' IDENTIFIED BY 'CAMBIAR_CLAVE_CONDOR';

GRANT SELECT, INSERT, UPDATE ON CONDOR.* TO 'condor_app'@'%';

-- DELETE solo en las tablas temporales del carrito. Un GRANT de tabla exige que la tabla exista,
-- así que lo dan Condor_MySQL.sql y migraciones/001_carrito_y_aviones.sql al final.

-- Exige conexión cifrada (TLS) a este usuario.
ALTER USER 'condor_app'@'%' REQUIRE SSL;

FLUSH PRIVILEGES;
