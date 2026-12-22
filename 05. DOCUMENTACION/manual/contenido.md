@portada titulo=MANUAL DE CONFIGURACIÓN SISTEMA AEROLÍNEAS CÓNDOR Y VIAJECITOS SA CON SOAP CON BDD EN JAVA|fecha=22/12/2026
@indice
# Introducción
Un Web Service SOAP es una interfaz de comunicación basada en protocolos estandarizados que permite el intercambio de información estructurada entre sistemas computacionales. SOAP se fundamenta en el uso de XML para el envío de mensajes y depende de un contrato formal conocido como WSDL (Web Services Description Language), que define las operaciones, los parámetros y los tipos de datos disponibles. Por esta razón es habitual en entornos empresariales como el de las aerolíneas, donde la venta de un asiento, el cobro y la emisión de la factura deben cumplir el contrato de forma estricta y ejecutarse sin estados intermedios.
Aerolíneas Cóndor es una aerolínea que publica servicios SOAP para consultar vuelos, ciudades y oficinas, vender boletos con un carrito de compras, financiar la compra a crédito, convertir montos a otras monedas y verificar los boletos emitidos. Viajecitos SA es la agencia de viajes que consume esos servicios: sus clientes buscan vuelos de solo ida o de ida y regreso, registran de 1 a 9 pasajeros, eligen sus asientos en el mapa del avión, que quedan retenidos durante 10 minutos, y pagan al contado o a crédito para recibir una factura con un código de reserva (PNR) y un pase de abordar con código QR por pasajero y vuelo. Toda la información se guarda en la base de datos relacional CONDOR, de 17 tablas, que se ejecuta en MariaDB 11.4 con Docker para el trabajo local y en MySQL 8.4 sobre Amazon RDS para la nube.
El servidor se desarrolla en Java con la especificación JAX-WS y se despliega en Payara Server, un servidor de aplicaciones compatible con Jakarta EE. Sobre los mismos siete servicios se construyen cuatro clientes de Viajecitos SA que siguen el patrón MVC y solo se comunican con Cóndor por SOAP: una aplicación de consola, una aplicación de escritorio, una aplicación web y una aplicación móvil para Android. Este manual describe paso a paso la creación, la estructura, el código fuente y la ejecución de cada uno de ellos.
# Objetivos
## Objetivo General
Desarrollar un manual de configuración que explique la construcción del sistema Aerolíneas Cóndor y Viajecitos SA basado en una arquitectura cliente-servidor con patrón MVC, compuesto por una base de datos MariaDB o MySQL, un servidor SOAP implementado en Java y alojado en Payara Server, y clientes de consola, escritorio, web y móvil.
## Objetivos Específicos
- Describir la creación de la base de datos CONDOR a partir de los scripts del proyecto, tanto con Docker Compose en el equipo local como en Amazon RDS, incluyendo los datos de prueba y la migración de una base anterior al carrito.
- Detallar el diseño e implementación de los siete servicios SOAP con JAX-WS en Payara Server: el acceso a datos con JDBC, el control de acceso con token, el carrito con retención de asientos, el pago con clave de idempotencia y código de reserva, la amortización del crédito y la conversión de monedas con Frankfurter.
- Proporcionar guías para el desarrollo de los clientes de consola, escritorio, web y móvil, detallando cómo cada uno consume el contrato WSDL, organiza su código en modelos, vistas y controladores y calcula las rutas por carretera con OSRM.
# Marco Teórico
## Web Services SOAP y WSDL
Un Web Service SOAP (Simple Object Access Protocol) es un protocolo basado en XML diseñado para el intercambio de información estructurada en entornos de red descentralizados. Cada mensaje tiene una estructura rígida compuesta por un Envelope (sobre), un Header opcional para datos de seguridad o transaccionalidad y un Body con los datos de la solicitud o de la respuesta.
El WSDL es el contrato en XML que describe las operaciones del servicio, los formatos de datos que acepta y la dirección donde se publica. Gracias a él, clientes escritos en lenguajes distintos pueden generar automáticamente las clases necesarias para invocar el servicio, como se hace en los clientes de escritorio y web con la herramienta wsimport, o armar el sobre a mano, como se hace en los clientes de consola y móvil.
## Arquitectura SOA
La Arquitectura Orientada a Servicios (SOA) es un modelo de diseño en el que las funciones de negocio se exponen como servicios autónomos que se comunican a través de la red con un lenguaje común. Aerolíneas Cóndor publica siete servicios con 34 operaciones: LoginWebService (registro, inicio y cierre de sesión), VueloWebService (catálogo, búsqueda, vuelo de mayor valor y asientos), CiudadWebService (ciudades y oficinas), CompraWebService (compra, facturas, compras del cliente y verificación de boletos), CreditoWebService (tabla de amortización), ConversionWebService (monedas y conversión de montos) y CarritoWebService (carrito de varios vuelos y pasajeros con retención de asientos).
Con este enfoque la lógica de negocio se mantiene en un solo lugar y los clientes de consola, escritorio, web y móvil se limitan a consumir el contrato, de modo que todos aplican las mismas reglas y obtienen los mismos resultados. El propio servidor consume a su vez el servicio externo Frankfurter para obtener la tasa de cambio del día, y los clientes consultan el servicio público OSRM (Open Source Routing Machine) para comparar la ruta por carretera con la duración del vuelo.
## Patrón de Arquitectura Modelo-Vista-Controlador (MVC)
El patrón MVC divide una aplicación en tres componentes principales:
- Modelo: representa los datos y el acceso a ellos. En el servidor corresponde a las clases de datos, los DTO y los repositorios que consultan la base de datos; en los clientes, a los repositorios que llaman al servicio SOAP y a los datos de la sesión y del carrito.
- Vista: se encarga de la presentación de la información al usuario: pantallas de consola, ventanas Swing, páginas JSP o actividades de Android.
- Controlador: actúa como intermediario: recibe las acciones del usuario, valida los datos, invoca al modelo y actualiza la vista.
Este patrón mejora la separación de responsabilidades, facilitando el mantenimiento y la escalabilidad de las aplicaciones. En este proyecto los controladores de los clientes no dependen de la tecnología de la vista, por lo que la consola, el escritorio, la web y el móvil comparten las mismas validaciones, mensajes y formatos.
## Servidor Payara y JAX-WS
Payara Server es un servidor de aplicaciones derivado de GlassFish que ejecuta aplicaciones Jakarta EE. Para los servicios SOAP utiliza la especificación JAX-WS (Java API for XML Web Services), implementada por Metro: basta con anotar una clase con @WebService y sus métodos públicos para que el servidor publique el WSDL y procese los mensajes XML de forma automática. Todos los servicios de Cóndor usan el espacio de nombres http://ws.condor.monster.edu.ec/ y, ante un error no controlado, responden con estado ERROR y el mensaje «Servicio no disponible, intente más tarde» en lugar de un SOAP Fault.
## Base de datos MariaDB y JDBC
MariaDB es un sistema gestor de bases de datos relacional de código abierto, compatible con MySQL. En este proyecto se ejecuta dentro de un contenedor Docker definido con Docker Compose, lo que permite crear la base de datos, sus tablas y los datos de prueba con un solo comando; en la nube se usa MySQL 8.4 en Amazon RDS con los mismos scripts.
El servidor accede a la base de datos mediante JDBC (Java Database Connectivity) con el controlador mariadb-java-client en local o mysql-connector-j en RDS, que se elige según el prefijo de la URL. Las operaciones del carrito usan transacciones con el nivel READ COMMITTED: se desactiva el autocommit, se bloquea la fila del carrito y luego los asientos en orden de código con SELECT … FOR UPDATE y, si cualquier paso falla, se hace rollback para que ningún asiento quede retenido ni vendido a medias. Ante un interbloqueo, la transacción se reintenta hasta tres veces.
# Desarrollo
## Base de Datos
### 02. MER
El modelo entidad-relación de la base CONDOR se obtiene del script Condor_MySQL.sql y tiene 17 tablas. CIUDADES, OFICINAS, AVIONES, VUELOS y ASIENTOS describen la red de la aerolínea: cada vuelo une dos ciudades, usa un avión A320 o E190 que define su cabina y tiene un asiento por fila y letra, con las filas preferentes y las de salida de emergencia. USUARIOS guarda a los clientes y empleados con el hash de su clave.
@mer
El carrito se compone de CARRITOS, CARRITO_TRAMOS (de 1 a 4 vuelos), CARRITO_PASAJEROS (de 1 a 9 pasajeros) y RETENCIONES_ASIENTO, cuya clave impide que dos carritos retengan el mismo asiento de un vuelo. Al pagar, la compra queda en COMPRAS con su PNR y su clave de idempotencia, en PASAJEROS, en BOLETOS (uno por pasajero y vuelo) y en FACTURAS con FACTURA_DETALLE (una línea por boleto); las compras a crédito registran CREDITOS y CUOTAS_AMORTIZACION. FACTURAS.ID_BOLETO apunta al boleto principal de la compra para conservar la compatibilidad con la operación comprarBoleto.
### 03. BDD
La carpeta 03. BDD contiene el script de creación de las tablas, los datos de prueba, el archivo de Docker Compose que levanta el servidor de base de datos local, la migración para una base con datos y, en la carpeta nube, el script y la guía para Amazon RDS:
@arbol 03. BDD
El archivo docker-compose.yml crea un contenedor MariaDB 11.4 llamado condor-mariadb en el puerto 3306 con la base de datos CONDOR, la clave root que espera el servidor y la hora de Ecuador. En el primer arranque ejecuta, en orden, el script de las tablas y el de los datos de prueba:
@codigo 03. BDD/docker-compose.yml
El script Condor_MySQL.sql crea las 17 tablas con sus claves primarias y foráneas y con las restricciones CHECK de estados, clases, tipos de pasajero, documentos y PNR. Funciona igual en MariaDB 11.4 y en MySQL 8.4, borra las tablas si ya existen y, al final, concede al usuario condor_app el permiso de borrado sobre las tablas temporales del carrito:
@codigo 03. BDD/Condor_MySQL.sql
El script seed.sql carga las ciudades, los dos aviones, las oficinas, los usuarios de prueba y 20 vuelos que salen dos, tres y cinco días después de la carga, con una ocupación de 25 a 60 %, el vuelo CO112 lleno y una compra familiar con un infante sin asiento:
@codigo 03. BDD/seed.sql
La migración 001_carrito_y_aviones.sql actualiza una base creada con el esquema anterior al carrito sin borrar ninguna fila; se puede ejecutar varias veces sin duplicar datos:
@codigo 03. BDD/migraciones/001_carrito_y_aviones.sql
El script 00_MySQL_RDS_base_y_usuario.sql de la carpeta nube crea en Amazon RDS la base CONDOR con utf8mb4 y el usuario condor_app, que solo puede leer, insertar y actualizar datos y que exige una conexión cifrada (TLS):
@codigo 03. BDD/nube/00_MySQL_RDS_base_y_usuario.sql
Para crear la base de datos local se siguen estos pasos:
1. Instalar Docker y verificar que se encuentre en ejecución.
2. Abrir una terminal en la raíz del proyecto y ejecutar docker compose -f "03. BDD/docker-compose.yml" up -d --wait. En el primer arranque se crean las tablas y se cargan los datos de prueba.
3. Verificar que el contenedor condor-mariadb esté en estado healthy con docker compose -f "03. BDD/docker-compose.yml" ps.
4. Como los vuelos de prueba salen dos días después de la carga, cuando sus fechas ya pasaron se borran los datos con docker compose -f "03. BDD/docker-compose.yml" down -v y se ejecuta otra vez up -d --wait.
Para crear la base de datos en Amazon RDS se siguen estos pasos, descritos con detalle en nube/README_BD_NUBE.md:
1. Crear una instancia de Amazon RDS for MySQL 8.4 con el identificador condor-mysql, el usuario maestro admin y la clase db.t4g.micro, y permitir en su grupo de seguridad el puerto 3306 solo desde la IP de cada integrante del equipo.
2. Reemplazar CAMBIAR_CLAVE_CONDOR en nube/00_MySQL_RDS_base_y_usuario.sql por una clave segura, que no se sube al repositorio.
3. Desde la carpeta 03. BDD, ejecutar con el cliente mysql y la opción --ssl-mode=REQUIRED, en este orden, nube/00_MySQL_RDS_base_y_usuario.sql, Condor_MySQL.sql y seed.sql. Si la base ya tenía datos, se ejecuta en su lugar migraciones/001_carrito_y_aviones.sql.
4. Verificar los conteos de una carga nueva: 8 ciudades, 2 aviones, 20 vuelos, 2560 asientos, 5 usuarios, 1132 compras, 1137 boletos, 1132 facturas y 6 oficinas.
Los datos de prueba incluyen los siguientes usuarios:
- Clientes: ana / Cliente123!, con compras previas y fecha de nacimiento para «Yo también viajo»; luis / Cliente123!, con una compra en CO112; y monster / monster9, sin compras ni fecha de nacimiento.
- Empleado: empleado / Empleado123!, para el mantenimiento de oficinas.
- Cliente semilla varios, que compra la ocupación de los vuelos y no inicia sesión.
## Servidor
### Creación
El servidor corresponde al proyecto WS_CONDOR_JAVA_SOAP de la carpeta 04. SERVIDOR. Inicialmente, deberá crearse el proyecto desde NetBeans, siguiendo estos pasos:
1. Presionar en el botón para crear un proyecto nuevo. Puede accederse al menú si se utiliza el atajo de teclado Ctrl+Shift+N:
@imagen ref:image3.png
2. Seleccionar la categoría “Java with Maven”, y el tipo de proyecto “Web Application”:
@imagen ref:image19.png
3. Al solicitar el nombre del proyecto y su Group Id, se deberán escribir los términos “WS_CONDOR_JAVA_SOAP” y “ec.edu.monster”, respectivamente.
4. En la configuración del servidor, seleccionar Payara Server, la versión de Jakarta EE y Java 17, y presionar “Finish”.
Esto creará el proyecto con la ruta de paquetes inicial “ec.edu.monster”, lo cual es requerido por el docente. La estructura del proyecto debe mostrarse de esta manera:
@arbol 04. SERVIDOR/WS_CONDOR_JAVA_SOAP
En el archivo pom.xml se declaran la API de Jakarta EE, la implementación de JAX-WS (Metro) y el controlador de MySQL con alcance provided porque los aporta Payara, la librería ZXing para generar el código QR de los boletos, Parsson para leer la respuesta JSON de Frankfurter y JUnit para las pruebas, que se excluyen del WAR:
@codigo 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/pom.xml
Los controladores JDBC no se empaquetan en el WAR: el archivo mariadb-java-client-3.5.1.jar, y para RDS también mysql-connector-j-9.3.0.jar, deben copiarse en la carpeta lib del dominio de Payara (glassfish/domains/domain1/lib). Después de copiarlos, el dominio se detiene y se vuelve a iniciar con asadmin stop-domain y asadmin start-domain.
### config
La carpeta config contiene la clase que abre las conexiones con la base de datos (por omisión jdbc:mariadb://localhost:3306/CONDOR con el usuario root y la clave root, o la URL de las variables CONDOR_DB_URL, CONDOR_DB_USER y CONDOR_DB_PASSWORD), la interfaz que permite a las pruebas usar otra conexión y los parámetros de negocio: IVA, tasa anual, plazos del crédito, descuento del niño, tarifa del infante, recargo preferente y minutos de retención:
@lista 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/config
@codigos 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/config
### controladores
Los controladores concentran las reglas de negocio. CarritoController administra el carrito, los pasajeros, la sugerencia y la retención de asientos y el pago con idempotencia; CompraController y EmisionCompra registran la compra con su PNR, sus boletos y su factura; los demás atienden el inicio de sesión, los vuelos, las ciudades y oficinas, el crédito y la conversión de monedas:
@lista 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/controladores
@codigos 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/controladores
### modelos
En los modelos, tendremos la siguiente estructura de carpetas y archivos:
@arbol 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/modelos
Con respecto a los archivos en la carpeta data, que representan el carrito, sus pasajeros y retenciones, la compra por emitir y la sesión de un usuario:
@codigos 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/data
Con respecto a la carpeta dto, que contiene las respuestas que devuelven los servicios (estado, mensaje y datos):
@codigos 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/dto
Con respecto a la carpeta enums:
@codigos 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/enums
Con respecto a la carpeta interfaces, que define los contratos de los repositorios:
@codigos 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/interfaces
Con respecto a la carpeta repositorios, que implementa las consultas con JDBC:
@codigos 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/repositorios
### servicios
Los servicios reúnen la lógica de apoyo: HashService cifra las claves con PBKDF2-HMAC-SHA256, TokenService mantiene en memoria las sesiones activas, TarifaService calcula la tarifa de cada pasajero, SugerenciaService busca asientos contiguos, AmortizacionService arma la tabla del crédito, CodigoReservaService genera el PNR de 6 caracteres, CodigoQrService genera el QR del boleto, ConversionService consulta Frankfurter y Validaciones comprueba documentos, fechas y datos de entrada:
@lista 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/servicios
@codigos 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/servicios
### ws
La carpeta ws contiene los siete servicios web SOAP. Los métodos nunca lanzan excepciones al cliente: RespuestaSoap captura cualquier error y devuelve un DTO con estado ERROR y el mensaje correspondiente. Las operaciones anteriores al carrito, como comprarBoleto, conservan su nombre y sus parámetros, y CarritoWebService agrega las 11 operaciones del carrito:
@lista 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/ws
@codigos 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/java/ec/edu/monster/ws
### WEB-INF
En la carpeta src/main/webapp/WEB-INF, el archivo glassfish-web.xml fija la ruta de la aplicación en Payara (/WS_CONDOR_JAVA_SOAP) y web.xml indica la página de bienvenida:
@lista 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/webapp/WEB-INF
@codigos 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/webapp/WEB-INF
### index.html
La página de bienvenida enlaza los WSDL de los siete servicios:
@codigo 04. SERVIDOR/WS_CONDOR_JAVA_SOAP/src/main/webapp/index.html
### Ejecución
1. Levantar la base de datos con docker compose -f "03. BDD/docker-compose.yml" up -d --wait desde la raíz del proyecto.
2. Verificar que mariadb-java-client-3.5.1.jar se encuentre en la carpeta lib del dominio de Payara.
3. Compilar el WAR con mvn -f "04. SERVIDOR/WS_CONDOR_JAVA_SOAP/pom.xml" clean package, que también ejecuta las pruebas JUnit.
4. Iniciar el dominio con asadmin start-domain domain1 y desplegar con asadmin deploy --force=true --contextroot WS_CONDOR_JAVA_SOAP "04. SERVIDOR/WS_CONDOR_JAVA_SOAP/target/WS_CONDOR_JAVA_SOAP.war". También puede ejecutarse desde NetBeans con el botón “Run”.
5. Abrir http://localhost:8080/WS_CONDOR_JAVA_SOAP/, que enlaza los siete WSDL, por ejemplo http://localhost:8080/WS_CONDOR_JAVA_SOAP/CarritoWebService?wsdl.
6. Para usar Amazon RDS, copiar además mysql-connector-j-9.3.0.jar en la carpeta lib, importar la CA de RDS en el almacén de confianza de la JVM y definir, en la consola desde la que se inicia Payara, CONDOR_DB_URL=jdbc:mysql://<endpoint>:3306/CONDOR?sslMode=VERIFY_IDENTITY&fallbackToSystemKeyStore=false&serverTimezone=America/Guayaquil, CONDOR_DB_USER=condor_app y CONDOR_DB_PASSWORD. Si el dominio ya estaba activo, se detiene con asadmin stop-domain y se inicia con asadmin start-domain desde esa consola.
7. Probar las operaciones con el proyecto CONDOR_JAVA_SOAP-soapui-project.xml de la carpeta pruebas, que tiene una solicitud para cada operación y cuatro suites; desde la consola se ejecuta con testrunner -r y la ruta del proyecto. Se puede iniciar sesión con ana / Cliente123!.
## Cliente Consola
### Creación
El cliente de consola, Viajecitos Terminal, corresponde al proyecto CONSOLE_VIAJECITOS_JAVA_SOAP de la carpeta 04. CLICON. Usa Java 21 y no utiliza clases generadas ni librerías externas: arma los sobres SOAP y los envía por HTTP con la clase HttpClient de Java. Para crearlo en NetBeans:
1. Presionar en el botón para crear un proyecto nuevo (Ctrl+Shift+N):
@imagen ref:image3.png
2. Seleccionar la categoría “Java with Maven” y el tipo de proyecto “Java Application”:
@imagen ref:image10.png
3. Escribir el nombre “CONSOLE_VIAJECITOS_JAVA_SOAP” y el Group Id “ec.edu.monster”, y presionar “Finish”.
La estructura del proyecto debe mostrarse de esta manera:
@arbol 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP
En el pom.xml se indican Java 21, la clase principal y JUnit 5 para las pruebas de la carpeta pruebas, que el proyecto excluye de la compilación principal:
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/pom.xml
### config
SoapConfig reúne la URL del servidor por omisión (http://localhost:8080/WS_CONDOR_JAVA_SOAP/), el namespace del contrato, el tiempo de espera de 15 segundos, los plazos del crédito y las monedas de referencia:
@lista 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/config
@codigos 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/config
### controlador
Los controladores coordinan la búsqueda de vuelos, el inicio de sesión, el carrito, la selección optimista de asientos, Mis viajes, las rutas, las oficinas, la verificación de boletos y la conversión de monedas, y validan los datos antes de enviarlos (ValidadorDatos y ValidadorPasajeros). Son los mismos del cliente móvil, porque no dependen de la vista:
@lista 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/controlador
@codigos 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/controlador
### integracion
La carpeta integracion consulta OSRM con ClienteHttpJava y lee su respuesta JSON con LectorJson, sin librerías externas:
@lista 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/integracion
@codigos 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/integracion
### modelos
En los modelos, tendremos la siguiente estructura de carpetas y archivos:
@arbol 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos
Con respecto a la carpeta data, que contiene los vuelos, asientos, carritos, pasajeros, facturas, boletos, cuotas y rutas:
@codigos 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/data
Con respecto a la carpeta enums:
@codigos 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/enums
Con respecto a la carpeta excepciones:
@codigos 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/excepciones
Con respecto a la carpeta interfaces, que define los contratos de los repositorios:
@codigos 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/interfaces
Con respecto a la carpeta repositorios, que implementa cada operación sobre SOAP y lee los campos de Cóndor por su nombre:
@codigos 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/repositorios
Con respecto a la carpeta soap, que construye la petición, la envía y lee la respuesta:
@codigos 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/soap
### servicios
Los servicios guardan en memoria la sesión activa, el catálogo de ciudades, la búsqueda en curso y el carrito con el borrador de los pasajeros:
@lista 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/servicios
@codigos 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/servicios
### utils
Formato muestra los importes con dos decimales y la moneda, sin decimales para el yen, y las fechas y horas de los vuelos:
@lista 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/utils
@codigos 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/utils
### vista
Las vistas muestran el menú de inicio con la reserva en curso, el inicio de sesión y el registro, la búsqueda de vuelos, los pasajeros, el mapa de asientos, el pago, la factura con los pases, Mis viajes, la verificación de boletos, las rutas, las oficinas y la conversión de monedas:
@arbol 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/AsientosView.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/BusquedaView.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/CatalogoVuelosView.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/CompraFlujo.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/ConversionView.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/FacturaView.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/LoginView.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/MenuView.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/MisViajesView.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/OficinasView.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/PagoView.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/Pantalla.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/PasajerosView.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/RutasView.java
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/VerificarView.java
Con respecto a la carpeta utils, que lee y escribe en la terminal con UTF-8, aplica los colores ANSI, dibuja las tablas, los recuadros y el mapa de asientos en texto y reúne la marca y el monstruo de un ojo:
@codigos 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/utils
### AplicacionTerminal.java
La clase AplicacionTerminal arma los repositorios SOAP, los servicios en memoria y los controladores. Recibe el transporte, el proveedor de rutas, el reloj y el generador de claves de pago para que las pruebas usen un servidor falso:
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/AplicacionTerminal.java
### Main.java
La clase principal recibe opcionalmente la URL del servidor y las opciones --sin-color o --color, activa los colores solo donde se ven y muestra el menú hasta que el usuario sale:
@codigo 04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/Main.java
### Ejecución
1. Compilar el proyecto con mvn -f "04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/pom.xml" clean package (o “Clean and Build” en NetBeans), que también ejecuta las pruebas; solo las pruebas se ejecutan con mvn test.
2. Ejecutar java -jar "04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP/target/CONSOLE_VIAJECITOS_JAVA_SOAP.jar". Si el servidor está en otra computadora, se agrega su URL como argumento, por ejemplo http://192.168.1.20:8080/WS_CONDOR_JAVA_SOAP/, y los colores se apagan con --sin-color.
3. Iniciar sesión, por ejemplo con ana / Cliente123!, buscar los vuelos, registrar los pasajeros, elegir los asientos por su código o pedir la sugerencia con S, y pagar al contado o a crédito.
## Cliente Móvil
### Creación
El cliente móvil corresponde al proyecto MOV_VIAJECITOS_JAVA_SOAP de la carpeta 04. CLIMOV. Es una aplicación Android escrita en Java 17 que arma los sobres SOAP y los envía con HttpURLConnection, sin librerías SOAP externas. Para crearlo en Android Studio:
1. Seleccionar “File > New > New Project” y la plantilla “Empty Views Activity”.
2. Escribir el nombre “MOV_VIAJECITOS_JAVA_SOAP”, el lenguaje Java, el SDK mínimo API 24 (Android 7.0) y Groovy DSL como lenguaje de configuración de Gradle; presionar “Finish”.
La estructura del proyecto debe mostrarse de esta manera:
@arbol 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP
El archivo build.gradle define el SDK, Java 17, las dependencias de Material Design, de animación, del mapa de OpenStreetMap (osmdroid) y del lector de QR (ZXing), y la constante URL_SERVIDOR, que toma el valor de la propiedad servidor:
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/build.gradle
En settings.gradle se declaran los repositorios de Gradle y el nombre del proyecto:
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/settings.gradle
En gradle.properties se indica la dirección del servidor SOAP. Desde el emulador de Android, la computadora anfitriona es 10.0.2.2; en un celular físico se usa la IP del servidor en la red local:
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/gradle.properties
El AndroidManifest.xml declara los permisos de red, ubicación, cámara y vibración, la clase de aplicación, las actividades y el proveedor de archivos para compartir el pase:
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/AndroidManifest.xml
### config
SoapConfig reúne la URL del servidor, el namespace del contrato y los tiempos de espera:
@lista 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/config
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/config
### controlador
Los controladores validan los datos ingresados, coordinan la búsqueda, el carrito, la selección de asientos con su reversión, Mis viajes, las rutas y la conversión, y detectan cuando la sesión expiró para volver a la pantalla de inicio de sesión. No dependen de Android, por lo que las pruebas los ejercitan con repositorios falsos:
@lista 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/controlador
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/controlador
### integracion
La carpeta integracion calcula en el teléfono la ruta por carretera con OSRM mediante HttpURLConnection:
@lista 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/integracion
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/integracion
### modelos
En los modelos, tendremos la siguiente estructura de carpetas y archivos:
@arbol 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos
Con respecto a la carpeta data:
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/data
Con respecto a la carpeta enums:
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/enums
Con respecto a la carpeta excepciones:
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/excepciones
Con respecto a la carpeta interfaces:
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/interfaces
Con respecto a la carpeta repositorios, que implementa el inicio de sesión, los vuelos, las ciudades, el carrito, las compras, el crédito y la conversión sobre SOAP:
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/repositorios
Con respecto a la carpeta soap, que construye la petición, la envía y lee la respuesta:
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/soap
### servicios
Los servicios ejecutan las tareas fuera del hilo principal, consultan el estado de la red y guardan en memoria la sesión, el catálogo, la búsqueda y el carrito:
@lista 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/servicios
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/servicios
### utils
@lista 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/utils
Formato muestra los importes con dos decimales y la moneda, sin decimales para el yen, y las fechas y horas de los vuelos:
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/utils
### vista
Las vistas corresponden a las actividades de Inicio, Iniciar sesión, Resultados, Catálogo de vuelos, Pasajeros, Asientos, Pago, Factura, Mis viajes, Rutas, Oficinas, Verificar boleto y Convertir moneda, al mapa de asientos dibujado en un Canvas (MapaAsientosView), a las hojas de selección y a la tarjeta de la reserva en curso:
@arbol 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/AjusteBordes.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/AsientosActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/CatalogoVuelosActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/CelebracionView.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/ConversionActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/CuentaReserva.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/FacturaActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/HojaCiudades.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/HojaPasajeros.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/InicioActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/LoginActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/MapaAsientosView.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/Mapas.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/MisViajesActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/OficinasActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/PagoActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/PantallaActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/PantallaCompra.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/PasajerosActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/Perforacion.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/ResultadosActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/RutasActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/TarjetaVuelo.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/VerificarBoletoActivity.java
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/Vistas.java
Con respecto a la carpeta diseno, que reúne el sistema de diseño: las curvas y duraciones de las animaciones (Movimiento), la reducción del elemento al tocarlo (Pulsable) y la vibración de confirmación, rechazo y selección (Haptica):
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/diseno
### res
En la carpeta src/main/res se encuentran las animaciones, los diseños de las pantallas y los recursos de texto, color y tema, con los colores del tema oscuro en values-night. Los íconos y dibujos de las carpetas drawable, drawable-nodpi, mipmap y mipmap-anydpi-v26, incluidos los monstruos de la pantalla de inicio de sesión, no se transcriben:
@arbol 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/res
Con respecto a la carpeta anim:
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/res/anim
Con respecto a la carpeta interpolator:
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/res/interpolator
Con respecto a la carpeta layout:
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/res/layout
Con respecto a la carpeta values:
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/res/values
Con respecto a la carpeta values-night:
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/res/values-night
Con respecto a la carpeta xml, que indica la carpeta desde la que se comparte la imagen del pase:
@codigos 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/res/xml
### AplicacionViajecitos.java
La clase de aplicación crea al iniciar los objetos compartidos (repositorios, servicios en memoria y ejecutor de tareas) y los controladores de cada pantalla:
@codigo 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/AplicacionViajecitos.java
### Ejecución
1. Abrir la carpeta MOV_VIAJECITOS_JAVA_SOAP en Android Studio y esperar la sincronización de Gradle.
2. Configurar la propiedad servidor de gradle.properties con la dirección del servidor SOAP; por omisión es http://10.0.2.2:8080/WS_CONDOR_JAVA_SOAP/, que en el emulador corresponde al equipo donde corre Payara.
3. Ejecutar la aplicación en un emulador o en un celular con el botón “Run”, o generar el APK con gradlew.bat assembleDebug desde 04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP con el SDK de Android en ANDROID_HOME. Para un teléfono físico se compila con -Pservidor=http://<IP del equipo>:8080/WS_CONDOR_JAVA_SOAP/.
4. Las pruebas de la carpeta pruebas se ejecutan con gradlew.bat testDebugUnitTest.
5. Iniciar sesión con ana / Cliente123!, buscar UIO→GYE con la fecha de salida de los vuelos de prueba y completar la compra desde Pasajeros hasta la factura.
## Cliente Escritorio
### Creación
El cliente de escritorio corresponde al proyecto ESC_VIAJECITOS_JAVA_SOAP de la carpeta 04. CLIESC. Usa Java 17, ventanas Swing con la apariencia de FlatLaf y consume el servicio con las clases que wsimport genera a partir del WSDL. Para crearlo en NetBeans:
1. Presionar en el botón para crear un proyecto nuevo (Ctrl+Shift+N):
@imagen ref:image3.png
2. Seleccionar la categoría “Java with Maven” y el tipo de proyecto “Java Application”:
@imagen ref:image10.png
3. Escribir el nombre “ESC_VIAJECITOS_JAVA_SOAP” y el Group Id “ec.edu.monster”, y presionar “Finish”.
4. Copiar los archivos WSDL y XSD de los siete servicios en la carpeta src/main/resources/wsdl.
La estructura del proyecto debe mostrarse de esta manera:
@arbol 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP
En el pom.xml, el complemento jaxws-maven-plugin ejecuta wsimport sobre las copias locales de los siete WSDL antes de compilar y genera los DTO y los proxies en el paquete ec.edu.monster.ws; el complemento maven-shade-plugin empaqueta la aplicación con Metro y FlatLaf en un solo jar ejecutable:
@codigo 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/pom.xml
### config
SoapConfig reúne la URL del servidor por omisión, los nombres de los servicios, los tiempos de espera, los plazos del crédito y las monedas de referencia:
@lista 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/config
@codigos 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/config
### controlador
Los controladores contienen las reglas de cada caso de uso (búsqueda, inicio de sesión, carrito, pasajeros, asientos, pago, Mis viajes, rutas, oficinas, verificación y conversión). Se copian de la consola y no dependen de Swing:
@lista 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/controlador
@codigos 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/controlador
### integracion
La carpeta integracion consulta OSRM con ClienteHttpJava y lee su respuesta con LectorJson:
@lista 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/integracion
@codigos 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/integracion
### modelos
En los modelos, tendremos la siguiente estructura de carpetas y archivos:
@arbol 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos
Con respecto a la carpeta data:
@codigos 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/data
Con respecto a la carpeta enums:
@codigos 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/enums
Con respecto a la carpeta interfaces:
@codigos 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/interfaces
Con respecto a la carpeta repositorios, que tiene un repositorio por servicio sobre RepositorioWs: pide un puerto generado por wsimport en cada llamada, le asigna la URL y la espera de 15 segundos y convierte el DTO con Conversor:
@codigos 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/modelos/repositorios
### servicios
Los servicios guardan en memoria la sesión, el catálogo, la búsqueda en curso, el carrito y el borrador de los pasajeros:
@lista 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/servicios
@codigos 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/servicios
### utils
Formato muestra los importes, las fechas y las horas con el mismo formato que la consola y el móvil:
@lista 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/utils
@codigos 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/utils
### vista
Las vistas son los paneles Swing: PanelPrincipal arma la barra lateral, la cabecera con la sesión y la cuenta regresiva y las pantallas en un CardLayout, y Pantallas registra las pantallas de cada carpeta:
@arbol 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista
@codigo 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/PanelPrincipal.java
@codigo 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/Pantallas.java
Con respecto a la carpeta accesos, que contiene Mis viajes, Verificar boleto, Rutas, Oficinas, Convertir moneda y la factura de una compra anterior:
@codigos 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/accesos
Con respecto a la carpeta base, que contiene la pantalla base, la navegación, los diálogos, el ejecutor de tareas y el tema:
@codigos 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/base
Con respecto a la carpeta compra, que contiene Pasajeros, Asientos con el mapa del avión, Pago y la factura de la compra:
@codigos 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/compra
Con respecto a la carpeta pantallas, que contiene Inicio, Iniciar sesión, Registro y Buscar vuelos:
@codigos 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/vista/pantallas
### resources
La carpeta src/main/resources contiene las imágenes de los monstruos de la carpeta img y las copias locales de los WSDL y XSD de los siete servicios en la carpeta wsdl, que wsimport lee al compilar. Por ser imágenes y contratos generados por el servidor, no se transcriben:
@arbol 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/resources
### AplicacionEscritorio.java
La clase AplicacionEscritorio arma los repositorios, los servicios y los controladores. Recibe la URL, el proveedor de rutas, el reloj y el generador de claves de pago para que las pruebas usen dobles:
@codigo 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/AplicacionEscritorio.java
### Main.java
La clase principal recibe opcionalmente la URL del servidor, aplica la apariencia FlatLaf y abre la ventana “Viajecitos SA” con el PanelPrincipal:
@codigo 04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/src/main/java/ec/edu/monster/Main.java
### Ejecución
1. Compilar el proyecto con mvn -f "04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/pom.xml" clean package, que ejecuta wsimport, compila y corre las pruebas.
2. Ejecutar java -jar "04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP/target/ESC_VIAJECITOS_JAVA_SOAP.jar" o usar “Run” en NetBeans, con ec.edu.monster.Main como clase principal. Sin argumento se usa http://localhost:8080/WS_CONDOR_JAVA_SOAP/; para otro equipo se pasa http://<IP>:8080/WS_CONDOR_JAVA_SOAP/.
3. Iniciar sesión con ana / Cliente123! y realizar la búsqueda y la compra desde la barra lateral.
## Cliente Web
### Creación
El cliente web corresponde al proyecto web_viajecitos_soap_java de la carpeta 04. CLIWEB. Utiliza Servlets como controladores y páginas JSP como vistas, se despliega en Payara y consume el servicio con las clases generadas por wsimport. Para crearlo en NetBeans:
1. Presionar en el botón para crear un proyecto nuevo (Ctrl+Shift+N):
@imagen ref:image3.png
2. Seleccionar la categoría “Java with Maven”, y el tipo de proyecto “Web Application”:
@imagen ref:image19.png
3. Escribir el nombre “web_viajecitos_soap_java” y el Group Id “ec.edu.monster”.
4. Seleccionar Payara Server y Jakarta EE 10, y presionar “Finish”.
5. Copiar los archivos WSDL y XSD de los siete servicios en la carpeta src/main/resources/wsdl.
La estructura del proyecto debe mostrarse de esta manera:
@arbol 04. CLIWEB/web_viajecitos_soap_java
En el pom.xml se declaran la API de Jakarta EE, la API de JAX-WS, las librerías de prueba y el complemento que ejecuta wsimport sobre los siete WSDL:
@codigo 04. CLIWEB/web_viajecitos_soap_java/pom.xml
### config
WsConfig lee config.properties, o la variable CONDOR_SOAP_URL si está definida, y arma las direcciones de los servicios; SoapConfig reúne los nombres de los servicios y los límites que usan las capas copiadas del escritorio:
@lista 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/config
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/config
### controlador
La carpeta controlador contiene la lógica del carrito, de la búsqueda, de los pasajeros, de los asientos y de las rutas copiada del escritorio, que no depende de los Servlets:
@lista 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/controlador
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/controlador
### controladores
Cada Servlet atiende una o varias rutas (/inicio, /login, /registro, /logout, /vuelos, /carrito, /compra, /factura, /compras, /rutas, /oficinas, /verificar-boleto, /conversion y /admin-oficinas), valida el formulario, llama al controlador o al servicio y reenvía la petición a su JSP:
@lista 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/controladores
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/controladores
### filtros
AuthFilter impide entrar a la compra, al carrito, a las facturas y a Mis viajes sin un token de cliente en la sesión y deja la administración de oficinas solo al empleado; CsrfFilter valida el token anti-CSRF de los formularios:
@lista 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/filtros
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/filtros
### integracion
La carpeta integracion consulta OSRM desde el servidor web con ClienteHttpJava y lee su respuesta con LectorJson:
@lista 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/integracion
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/integracion
### modelos
En los modelos, tendremos la siguiente estructura de carpetas y archivos:
@arbol 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/modelos
Con respecto a la carpeta data:
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/modelos/data
Con respecto a la carpeta enums:
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/modelos/enums
Con respecto a la carpeta interfaces:
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/modelos/interfaces
Con respecto a la carpeta repositorios, que convierte los DTO de los proxies generados en los datos de la aplicación:
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/modelos/repositorios
Con respecto a la carpeta servicios, que crea y reutiliza los proxies de los siete servicios generados desde el WSDL:
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/modelos/servicios
### servicios
Los servicios guardan en la sesión HTTP del usuario la sesión de Cóndor, el catálogo, la búsqueda en curso y el carrito con el borrador de los pasajeros:
@lista 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/servicios
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/servicios
### utils
Formato muestra los importes, las fechas y las horas con el mismo formato que los demás clientes:
@lista 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/utils
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/utils
### web
AplicacionWeb es el contenedor de cada sesión: arma los repositorios, los servicios y los controladores y los guarda en la sesión HTTP del usuario:
@lista 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/web
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/java/ec/edu/monster/web
### resources
El archivo config.properties contiene la dirección del servidor SOAP, el IVA y los plazos del crédito. Las copias de los WSDL y XSD de la carpeta wsdl no se transcriben:
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/resources/config.properties
### vista
Las páginas JSP se guardan dentro de WEB-INF/ec/edu/monster/vista para que solo se puedan abrir a través de los Servlets; la carpeta partials contiene los fragmentos comunes:
@arbol 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/admin-oficinas.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/carrito-asientos.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/carrito-pago.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/carrito-pasajeros.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/compras.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/confirmar.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/conversion.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/factura.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/inicio.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/login.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/oficinas.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/registro.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/reserva.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/rutas.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/verificar-boleto.jsp
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/vuelos.jsp
Con respecto a la carpeta partials:
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/ec/edu/monster/vista/partials
### css
@lista 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/css
La hoja de estilos define la apariencia de las páginas. La imagen de bienvenida de la carpeta img no se transcribe:
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/css
### js
Los scripts de la carpeta js manejan la cuenta regresiva de la reserva con «Extender» y la selección en el mapa de cabina, evitan el doble envío de los formularios, leen el código QR con la cámara, dibujan el mapa con las alternativas de ruta y marcan la más corta y la más rápida:
@lista 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/js
@codigos 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/js
### WEB-INF
El archivo web.xml configura la sesión de 15 minutos con cookies HttpOnly y la página de inicio de la aplicación, y glassfish-web.xml fija la ruta /web_viajecitos_soap_java en Payara:
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/web.xml
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/WEB-INF/glassfish-web.xml
### index.jsp
La página de bienvenida reenvía la petición a la ruta /inicio:
@codigo 04. CLIWEB/web_viajecitos_soap_java/src/main/webapp/index.jsp
### Ejecución
1. Verificar que el servidor WS_CONDOR_JAVA_SOAP esté desplegado y que config.properties apunte a él, o definir la variable CONDOR_SOAP_URL antes de iniciar Payara.
2. Compilar con mvn -f "04. CLIWEB/web_viajecitos_soap_java/pom.xml" clean package, que ejecuta wsimport y las pruebas JUnit; las pruebas de JavaScript se ejecutan con node --test.
3. Desplegar el WAR con asadmin deploy --force=true "04. CLIWEB/web_viajecitos_soap_java/target/web_viajecitos_soap_java.war" o ejecutar el proyecto con “Run” en NetBeans.
4. Abrir en el navegador http://localhost:8080/web_viajecitos_soap_java/ e iniciar sesión con ana / Cliente123!, o con empleado / Empleado123! para administrar las oficinas.
# Conclusiones
Centralizar las reglas de negocio y el acceso a la base de datos en el servidor SOAP dio como resultado que los cuatro clientes calculen las mismas tarifas, apliquen las mismas validaciones y muestren los mismos mensajes, aunque cada uno use una tecnología distinta. Copiar las capas sin interfaz del móvil a la consola, el escritorio y la web reforzó esa coherencia, porque las validaciones de cédula, pasaporte y tipo de pasajero se escriben una sola vez.
Retener los asientos en una tabla cuya clave impide que dos carritos tomen el mismo asiento, dentro de transacciones que bloquean el carrito y los asientos siempre en el mismo orden, resolvió la venta simultánea: en las carreras reales por un mismo asiento hubo un solo ganador y el otro cliente recibió «Asiento ocupado». La clave de idempotencia del pago evitó cobrar dos veces cuando un cliente reintenta tras una pérdida de conexión.
Calcular todas las fechas con la hora de Ecuador en el servidor y enviarlas como parámetros evitó diferencias entre MariaDB en Docker y MySQL en Amazon RDS, que trabaja en UTC. Del mismo modo, documentar los controladores JDBC que aporta Payara y reiniciar el dominio con stop-domain y start-domain evitó los errores de despliegue que ya se conocían del proyecto anterior.
Generar los proxies con wsimport ahorró código en los clientes de escritorio y web, mientras que en la consola y en Android fue más liviano armar el sobre SOAP a mano; en ambos casos los campos nuevos se agregaron al final de los DTO para que los clientes anteriores siguieran funcionando.
# Recomendaciones
Cambiar la clave del usuario maestro de Amazon RDS y limitar su grupo de seguridad a las IP del equipo, porque la clave anterior quedó en el historial del repositorio público, y mantener las credenciales solo en las variables CONDOR_DB_URL, CONDOR_DB_USER y CONDOR_DB_PASSWORD.
Recargar la base de datos con docker compose down -v y up -d --wait, o con Condor_MySQL.sql y seed.sql en RDS, el mismo día de la defensa, para que las fechas de los vuelos de prueba queden en el futuro.
Probar el servidor contra Amazon RDS con la migración 001 o con el esquema y los datos nuevos antes de usarlo en producción.
Versionar el contrato WSDL, regenerar los proxies de los clientes de escritorio y web cuando cambie alguna operación y avisar a los cuatro clientes con CAMBIOS_PARA_CLIENTES.md.
Usar HTTPS en producción para proteger el token y las credenciales que viajan en los mensajes SOAP.
# Referencias Bibliográficas
Amazon Web Services. (2025). Amazon RDS for MySQL. https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/CHAP_MySQL.html
Docker Inc. (2025). Docker Compose overview. https://docs.docker.com/compose/
Eclipse Foundation. (2022). Jakarta XML Web Services 4.0. https://jakarta.ee/specifications/xml-web-services/4.0/
FormDev Software. (2025). FlatLaf - Flat Look and Feel. https://www.formdev.com/flatlaf/
Fowler, M. (2006). Patterns of Enterprise Application Architecture. Addison-Wesley Professional.
Frankfurter. (2025). Frankfurter: open-source currency data API. https://frankfurter.dev/
GeeksforGeeks. (2025). Difference between SOAP and WSDL. Recuperado de los archivos del proyecto.
Google. (2025). Connect to the network. Android Developers. https://developer.android.com/develop/connectivity/network-ops/connecting
Google. (2025). Create a project. Android Developers. https://developer.android.com/studio/projects/create-project
IONOS. (2020). SOAP: explicación del protocolo de red. Recuperado de los archivos del proyecto.
MariaDB Foundation. (2025). MariaDB Server documentation. https://mariadb.com/kb/en/documentation/
Oracle. (2024). JDBC basics. The Java Tutorials. https://docs.oracle.com/javase/tutorial/jdbc/basics/
Payara Services. (2026). Platform Engineering for Enterprise Java. Recuperado de los archivos del proyecto.
Project OSRM. (2025). OSRM API documentation. https://project-osrm.org/docs/v5.24.0/api/
Red Hat. (2026). ¿Qué es la arquitectura orientada a los servicios - SOA? Recuperado de los archivos del proyecto.
