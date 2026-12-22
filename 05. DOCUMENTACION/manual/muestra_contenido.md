<!-- revisado y aprobado por Marcos Escobar -->
<!-- Muestra corta que usa todas las directivas; el manual real sale de contenido.md. -->
@portada titulo=MANUAL DE CONFIGURACIÓN SISTEMA AEROLÍNEAS CÓNDOR Y VIAJECITOS SA CON SOAP CON BDD EN JAVA|fecha=22/12/2026
@indice
# Introducción
Aerolíneas Cóndor expone servicios SOAP sobre la base CONDOR y Viajecitos SA los consume desde cuatro clientes.
# Objetivos
## Objetivos Específicos
- Describir la creación de la base de datos CONDOR con Docker Compose.
- **Servidor:** detallar los siete servicios SOAP en Payara.
# Desarrollo
## Base de Datos
### 02. MER
El modelo entidad-relación se generó desde el script Condor_MySQL.sql.
@mer
### 03. BDD
@lista 03. BDD/nube
Para crear la base de datos se siguen estos pasos:
1. Instalar Docker Desktop y verificar que se encuentre en ejecución.
2. Ejecutar docker compose up -d --wait desde la raíz del proyecto.
@codigo 03. BDD/docker-compose.yml
## Servidor
### Creación
1. Presionar en el botón para crear un proyecto nuevo.
@imagen ref:image3.png
2. Seleccionar la categoría «Java with Maven».
@arbol 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster WS_CONDOR_JAVA_SOAP\SRC\MAIN\JAVA\EC\EDU\MONSTER
### config
@arbol 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/modelos
@arbol 03. BDD
@codigos 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/config
### Ejecución
1. Levantar la base de datos con Docker Compose.
2. Desplegar el WAR en Payara.
# Conclusiones
Centralizar las reglas de negocio en el servidor SOAP permite que los cuatro clientes muestren los mismos mensajes.
# Referencias Bibliográficas
Docker Inc. (2025). Docker Compose overview. https://docs.docker.com/compose/
