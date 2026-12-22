# revisado y aprobado por Marcos Escobar
"""Datos de los diagramas de secuencia de Viajecitos SA - Aerolíneas Cóndor.

Un diagrama por cada uno de los 24 casos (17 del ECUD y 7 del carrito). Las líneas de vida y
los mensajes siguen el código real del servidor (`04. SERVIDOR/WS_CONDOR_JAVA_SOAP`): el
cliente (cualquiera de los cuatro, por eso se llama «Aplicación cliente») llama a la operación
del `*WebService`, este al controlador, y el controlador a los repositorios, a los servicios y a
la base «BD CONDOR». Frankfurter lo consulta el servidor (ConversionService) y OSRM lo consulta
el cliente, como dicen el ECUD16 y CLAUDE.md.

Los flujos alternativos del ECUD van en fragmentos alt u opt con los mensajes exactos («…»).
Los mensajes se escriben en el orden en que ocurren:
- llamada: el origen llama al destino; más adelante debe haber un retorno del destino al origen.
- retorno: respuesta del destino de una llamada (ControlFlow = R en PowerDesigner).
- propio: el participante se llama a sí mismo (método privado o paso interno).
"""

from dataclasses import dataclass


@dataclass(frozen=True)
class Participante:
    nombre: str
    tipo: str  # actor u objeto
    java: str = ""  # archivo bajo src/main/java/ec/edu/monster/ (vacío si no es del servidor)


@dataclass(frozen=True)
class Mensaje:
    tipo: str  # llamada, retorno o propio
    origen: str
    destino: str
    texto: str


@dataclass(frozen=True)
class Region:
    condicion: str
    mensajes: tuple


@dataclass(frozen=True)
class Fragmento:
    tipo: str  # alt u opt
    regiones: tuple


@dataclass(frozen=True)
class Secuencia:
    caso: str
    descripcion: str
    pasos: tuple  # Mensaje o Fragmento, en orden


APP = "Aplicación cliente"
BD = "BD CONDOR"
FRANKFURTER = "Frankfurter"
OSRM = "OSRM"

PARTICIPANTES = {p.nombre: p for p in [
    Participante("Visitante", "actor"),
    Participante("Cliente", "actor"),
    Participante("Empleado", "actor"),
    Participante(APP, "objeto"),
    Participante("LoginWebService", "objeto", "ws/LoginWebService.java"),
    Participante("VueloWebService", "objeto", "ws/VueloWebService.java"),
    Participante("CiudadWebService", "objeto", "ws/CiudadWebService.java"),
    Participante("CompraWebService", "objeto", "ws/CompraWebService.java"),
    Participante("CreditoWebService", "objeto", "ws/CreditoWebService.java"),
    Participante("ConversionWebService", "objeto", "ws/ConversionWebService.java"),
    Participante("CarritoWebService", "objeto", "ws/CarritoWebService.java"),
    Participante("RespuestaSoap", "objeto", "ws/RespuestaSoap.java"),
    Participante("LoginController", "objeto", "controladores/LoginController.java"),
    Participante("VueloController", "objeto", "controladores/VueloController.java"),
    Participante("CiudadController", "objeto", "controladores/CiudadController.java"),
    Participante("CompraController", "objeto", "controladores/CompraController.java"),
    Participante("CreditoController", "objeto", "controladores/CreditoController.java"),
    Participante("ConversionController", "objeto", "controladores/ConversionController.java"),
    Participante("CarritoController", "objeto", "controladores/CarritoController.java"),
    Participante("EmisionCompra", "objeto", "controladores/EmisionCompra.java"),
    Participante("UsuarioImplRepository", "objeto", "modelos/repositorios/UsuarioImplRepository.java"),
    Participante("VueloImplRepository", "objeto", "modelos/repositorios/VueloImplRepository.java"),
    Participante("CiudadImplRepository", "objeto", "modelos/repositorios/CiudadImplRepository.java"),
    Participante("CompraImplRepository", "objeto", "modelos/repositorios/CompraImplRepository.java"),
    Participante("CreditoImplRepository", "objeto", "modelos/repositorios/CreditoImplRepository.java"),
    Participante("CarritoImplRepository", "objeto", "modelos/repositorios/CarritoImplRepository.java"),
    Participante("TokenService", "objeto", "servicios/TokenService.java"),
    Participante("HashService", "objeto", "servicios/HashService.java"),
    Participante("Validaciones", "objeto", "servicios/Validaciones.java"),
    Participante("ConversionService", "objeto", "servicios/ConversionService.java"),
    Participante("AmortizacionService", "objeto", "servicios/AmortizacionService.java"),
    Participante("SugerenciaService", "objeto", "servicios/SugerenciaService.java"),
    Participante("CodigoQrService", "objeto", "servicios/CodigoQrService.java"),
    Participante("CodigoReservaService", "objeto", "servicios/CodigoReservaService.java"),
    Participante(BD, "objeto"),
    Participante(FRANKFURTER, "objeto"),
    Participante(OSRM, "objeto"),
]}


def L(origen, destino, texto):
    return Mensaje("llamada", origen, destino, texto)


def R(origen, destino, texto):
    return Mensaje("retorno", origen, destino, texto)


def P(participante, texto):
    return Mensaje("propio", participante, participante, texto)


def reg(condicion, *mensajes):
    return Region(condicion, tuple(mensajes))


def ALT(*regiones):
    return Fragmento("alt", tuple(regiones))


def OPT(condicion, *mensajes):
    return Fragmento("opt", (reg(condicion, *mensajes),))


V, C, E = "Visitante", "Cliente", "Empleado"
LWS, VWS, CIWS, CWS = "LoginWebService", "VueloWebService", "CiudadWebService", "CompraWebService"
CRWS, COWS, CAWS = "CreditoWebService", "ConversionWebService", "CarritoWebService"
LC, VC, CIC, CC = "LoginController", "VueloController", "CiudadController", "CompraController"
CRC, COC, CAC, EC = "CreditoController", "ConversionController", "CarritoController", "EmisionCompra"
UR, VR, CIR, CR = "UsuarioImplRepository", "VueloImplRepository", "CiudadImplRepository", "CompraImplRepository"
CRR, CAR = "CreditoImplRepository", "CarritoImplRepository"
TS, HS, VAL, CS = "TokenService", "HashService", "Validaciones", "ConversionService"
AS, SS, QR, PNR = "AmortizacionService", "SugerenciaService", "CodigoQrService", "CodigoReservaService"
CLIENTE = 'validarTipo(token, "CLIENTE")'
GET_TASA = "GET https://api.frankfurter.dev/v2/rate/USD/{moneda}"


def _listar_ciudades():
    """Cadena de CiudadWebService.listarCiudades, común a Buscar Vuelos y Consultar Rutas."""
    return (
        L(APP, CIWS, "listarCiudades()"),
        L(CIWS, CIC, "listarCiudades()"),
        L(CIC, CIR, "listarCiudades()"),
        L(CIR, BD, "SELECT * FROM CIUDADES ORDER BY NOMBRE"),
        R(BD, CIR, "filas de CIUDADES"),
        R(CIR, CIC, "List<CiudadDTO>"),
        R(CIC, CIWS, "List<CiudadDTO>"),
        R(CIWS, APP, "CiudadResponseDTO(OK, ciudades con coordenadas)"),
    )


SECUENCIAS = [
    Secuencia("Registrar Cliente", "LoginWebService.registrarCliente -> LoginController.registrar.", (
        L(V, APP, "completar «Cédula», «Nombres», «Correo», «Usuario» y «Clave» y presionar «Registrarme»"),
        P(APP, "validar los campos, la cédula y que ambas claves coincidan"),
        L(APP, LWS, "registrarCliente(cedula, nombres, correo, usuario, clave)"),
        L(LWS, LC, "registrar(cedula, nombres, correo, usuario, clave)"),
        L(LC, VAL, "cedulaValida(cedula)"),
        R(VAL, LC, "true"),
        L(LC, VAL, 'texto(nombres, 120, "Nombres")'),
        R(VAL, LC, "nombres sin espacios sobrantes"),
        P(LC, "validar el correo, el usuario y la clave de 8 a 128 caracteres"),
        L(LC, HS, "hash(clave)"),
        R(HS, LC, "sal:hash PBKDF2-HMAC-SHA256"),
        L(LC, UR, "registrar(cedula, nombres, correo, usuario, claveDerivada)"),
        L(UR, BD, "INSERT INTO USUARIOS (CEDULA, NOMBRES, CORREO, USUARIO, CLAVE, TIPO) con TIPO = 'CLIENTE'"),
        R(BD, UR, "1 fila insertada"),
        R(UR, LC, "void"),
        R(LC, LWS, "void"),
        R(LWS, APP, "ResponseDTO(OK, «Cliente registrado»)"),
        R(APP, V, "mostrar el mensaje y abrir Iniciar sesión con el usuario escrito"),
        ALT(reg("datos incompletos o con formato incorrecto (lo detecta el cliente)",
                R(APP, V, "mostrar «Cédula no válida», «Correo o usuario no válido», "
                          "«Ingrese una clave de 8 a 128 caracteres» o «Las claves no coinciden»")),
            reg("la cédula, el correo o el usuario ya existe (error 1062)",
                R(BD, UR, "SQLException con el código 1062"),
                R(LC, LWS, "ErrorNegocio(«La cédula, el correo o el usuario ya existe»)"),
                R(LWS, APP, "ResponseDTO(ERROR, «La cédula, el correo o el usuario ya existe»)"),
                R(APP, V, "mostrar el mensaje y conservar el formulario"))),
    )),
    Secuencia("Iniciar Sesión", "LoginWebService.login y logout -> LoginController.login y TokenService.", (
        L(C, APP, "ingresar «Usuario» y «Clave» y presionar «Ingresar»"),
        P(APP, "validar que ambos campos tengan datos"),
        L(APP, LWS, "login(usuario, clave)"),
        L(LWS, LC, "login(usuario, clave, respuesta)"),
        L(LC, UR, "buscar(usuario)"),
        L(UR, BD, "SELECT ID_USUARIO, USUARIO, CLAVE, TIPO FROM USUARIOS WHERE USUARIO = ?"),
        R(BD, UR, "fila o vacío"),
        R(UR, LC, "Usuario o null"),
        L(LC, HS, "coincide(clave, claveGuardada o HASH_FICTICIO)"),
        R(HS, LC, "true o false"),
        L(LC, TS, "crear(usuario)"),
        P(TS, "registrar la sesión en memoria con vencimiento de 15 minutos"),
        R(TS, LC, "token (UUID)"),
        R(LC, LWS, "respuesta con token, usuario, tipo y «Sesión iniciada»"),
        R(LWS, APP, "LoginResponseDTO(OK, «Sesión iniciada», token, usuario, tipo)"),
        P(APP, "guardar el token mientras dure la sesión"),
        R(APP, C, "mostrar el menú según el tipo CLIENTE o EMPLEADO"),
        ALT(reg("el usuario no existe o la clave no coincide",
                R(LC, LWS, "ErrorNegocio(«Usuario o clave incorrectos»)"),
                R(LWS, APP, "LoginResponseDTO(ERROR, «Usuario o clave incorrectos»)"),
                R(APP, C, "mostrar el mensaje y borrar el campo de clave")),
            reg("falta el usuario o la clave",
                R(APP, C, "mostrar «Ingrese el usuario» o «Ingrese la clave» sin enviar la petición"))),
        OPT("el usuario elige «Cerrar sesión»",
            L(C, APP, "elegir «Cerrar sesión»"),
            L(APP, LWS, "logout(token)"),
            L(LWS, TS, "cerrar(token)"),
            R(TS, LWS, "void"),
            R(LWS, APP, "ResponseDTO(OK, «Sesión cerrada»)"),
            R(APP, C, "borrar la sesión y la reserva y volver a la pantalla de inicio")),
    )),
    Secuencia("Buscar Vuelos", "CiudadWebService.listarCiudades y VueloWebService.buscarVuelosPorFecha.", (
        L(V, APP, "elegir «Buscar vuelos»"),
        *_listar_ciudades(),
        R(APP, V, "mostrar «Ciudad de origen», «Ciudad de destino» y «Fecha de viaje»"),
        L(V, APP, "elegir el origen, el destino y la fecha y presionar «Buscar»"),
        P(APP, "validar que las ciudades sean distintas y que la fecha no sea pasada"),
        L(APP, VWS, "buscarVuelosPorFecha(origen, destino, fecha)"),
        L(VWS, VAL, "fechaViaje(fecha)"),
        R(VAL, VWS, "LocalDate en la zona horaria de Ecuador"),
        L(VWS, VC, "buscar(origen, destino, fecha)"),
        L(VC, VR, "buscar(origen, destino, fecha)"),
        L(VR, BD, "SELECT v.*, av.MODELO FROM VUELOS v JOIN AVIONES av ... ORDER BY v.VALOR DESC, v.HORA_SALIDA"),
        R(BD, VR, "vuelos programados del día con sus asientos libres"),
        R(VR, VC, "List<VueloDTO>"),
        R(VC, VWS, "List<VueloDTO>"),
        R(VWS, APP, "VueloResponseDTO(OK, vuelos)"),
        L(APP, VWS, "obtenerVueloMayorValor(origen, destino, fecha)"),
        R(VWS, APP, "VueloResponseDTO(OK, vuelo de mayor valor)"),
        R(APP, V, "mostrar el vuelo de mayor valor destacado y los demás vuelos con su situación"),
        ALT(reg("no hay vuelos en la fecha",
                R(VWS, APP, "VueloResponseDTO(ERROR, «Vuelo no Disponible»)"),
                R(APP, V, "mostrar «Vuelo no Disponible» y permitir cambiar la búsqueda")),
            reg("la fecha es pasada o las ciudades no son válidas",
                R(VAL, VWS, "ErrorNegocio(«La fecha de viaje no puede ser pasada»)"),
                R(VWS, APP, "VueloResponseDTO(ERROR, «La ciudad de origen y destino deben ser distintas» "
                            "o «Código de ciudad no registrado»)"))),
    )),
    Secuencia("Mostrar Vuelo de Mayor Valor", "VueloWebService.obtenerVueloMayorValor -> VueloController.mayorValor.", (
        L(V, APP, "presionar «Buscar»"),
        L(APP, VWS, "obtenerVueloMayorValor(origen, destino, fecha)"),
        L(VWS, VAL, "fechaViaje(fecha)"),
        R(VAL, VWS, "LocalDate en la zona horaria de Ecuador"),
        L(VWS, VC, "mayorValor(origen, destino, fecha)"),
        P(VC, "buscar(origen, destino, fecha)"),
        L(VC, VAL, "codigo(origen)"),
        R(VAL, VC, "código de tres letras en mayúsculas"),
        L(VC, VR, "buscar(origen, destino, fecha)"),
        L(VR, BD, "SELECT COUNT(*) FROM CIUDADES WHERE CODIGO_CIUDAD IN (?, ?)"),
        R(BD, VR, "2"),
        L(VR, BD, "SELECT v.*, av.MODELO FROM VUELOS v JOIN AVIONES av ... ORDER BY v.VALOR DESC, v.HORA_SALIDA"),
        R(BD, VR, "vuelos programados del día"),
        R(VR, VC, "List<VueloDTO> ordenada por valor"),
        P(VC, "tomar el primer vuelo con asientosLibres > 0"),
        R(VC, VWS, "VueloDTO"),
        R(VWS, APP, "VueloResponseDTO(OK, vuelo)"),
        R(APP, V, "mostrar la tarjeta destacada con el botón «Reservar»"),
        ALT(reg("no queda ningún vuelo con asientos libres",
                R(VC, VWS, "ErrorNegocio(«Vuelo no Disponible»)"),
                R(VWS, APP, "VueloResponseDTO(ERROR, «Vuelo no Disponible»)"),
                R(APP, V, "mostrar «Vuelo no Disponible» con la opción de cambiar la búsqueda")),
            reg("un código de ciudad no existe",
                R(VR, VC, "ErrorNegocio(«Código de ciudad no registrado»)"),
                R(VWS, APP, "VueloResponseDTO(ERROR, «Código de ciudad no registrado»)"))),
    )),
    Secuencia("Seleccionar Asiento", "VueloWebService.listarAsientos -> VueloController.listarAsientos.", (
        L(C, APP, "presionar «Reservar» en un vuelo disponible"),
        L(APP, VWS, "listarAsientos(idVuelo)"),
        L(VWS, VC, "listarAsientos(idVuelo)"),
        L(VC, VR, "listarAsientos(idVuelo)"),
        L(VR, BD, "SELECT ... FROM ASIENTOS a con su boleto en BOLETOS o su retención en RETENCIONES_ASIENTO"),
        R(BD, VR, "asientos por fila y letra con su clase y su estado"),
        R(VR, VC, "List<AsientoDTO>"),
        R(VC, VWS, "List<AsientoDTO>"),
        R(VWS, APP, "AsientoResponseDTO(OK, asientos)"),
        P(APP, "dibujar el avión por filas con el pasillo y la clase por color"),
        R(APP, C, "mostrar el mapa con los asientos ocupados deshabilitados"),
        L(C, APP, "tocar un asiento libre y presionar «Continuar»"),
        P(APP, "guardar el asiento en la reserva"),
        R(APP, C, "pasar a Comprar Boleto con el asiento elegido"),
        ALT(reg("el vuelo no existe o no tiene asientos",
                R(VC, VWS, "ErrorNegocio(«Vuelo no Disponible»)"),
                R(VWS, APP, "AsientoResponseDTO(ERROR, «Vuelo no Disponible»)"),
                R(APP, C, "volver a los resultados de la búsqueda")),
            reg("no eligió un asiento",
                R(APP, C, "mostrar «Seleccione un asiento disponible»"))),
    )),
    Secuencia("Comprar Boleto", "CompraWebService.comprarBoleto -> CompraController.comprar y EmisionCompra.emitir.", (
        L(C, APP, "elegir la forma de pago y la moneda de referencia y presionar «Comprar»"),
        P(APP, "generar la clave de idempotencia (UUID)"),
        L(APP, CWS, "comprarBoleto(token, idVuelo, asiento, formaPago, plazoMeses, monedaReferencia, "
                    "claveIdempotencia)"),
        P(CWS, "leerFormaPago(formaPago)"),
        L(CWS, CC, "comprar(token, idVuelo, asiento, formaPago, plazo, moneda, clave)"),
        L(CC, TS, CLIENTE),
        R(TS, CC, "Sesion(idUsuario, usuario, tipo)"),
        L(CC, CS, "tasa(moneda)"),
        L(CS, FRANKFURTER, GET_TASA),
        R(FRANKFURTER, CS, "JSON con el campo rate"),
        R(CS, CC, "tasa"),
        P(CC, "comprarEnTransaccion(solicitud, tasa)"),
        L(CC, CR, "bloquearVueloYAsiento(conexion, idVuelo, asiento, ahora)"),
        L(CR, BD, "SELECT ... FROM VUELOS WHERE ID_VUELO = ? AND ESTADO = 'PROGRAMADO' FOR UPDATE"),
        R(BD, CR, "vuelo y asiento bloqueados"),
        R(CR, CC, "valor del vuelo"),
        L(CC, EC, "emitir(conexion, compras, creditos, cliente, null, clave, true, pasajeros, boletos, formaPago, "
                  "plazo, moneda, tasa, ahora)"),
        L(EC, CR, "guardarBoleto(conexion, cliente, idCompra, idPasajero, tipoPasajero, boleto, qr, clave, fecha)"),
        L(CR, BD, "INSERT INTO BOLETOS (ID_VUELO, ID_CLIENTE, ASIENTO, CODIGO_QR, CLAVE_IDEMPOTENCIA, ...)"),
        R(BD, CR, "ID_BOLETO"),
        R(CR, EC, "idBoleto"),
        R(EC, CC, "número de factura (COMPRAS, PASAJEROS, BOLETOS, FACTURAS y FACTURA_DETALLE guardados)"),
        R(CC, CWS, "FacturaDTO con el código QR en PNG"),
        R(CWS, APP, "CompraResponseDTO(OK, factura)"),
        R(APP, C, "borrar la reserva y mostrar la factura"),
        ALT(reg("otra persona compró el asiento",
                R(CR, CC, "ErrorNegocio(«Asiento ocupado»)"),
                R(CWS, APP, "CompraResponseDTO(ERROR, «Asiento ocupado»)"),
                R(APP, C, "volver al mapa de asientos actualizado")),
            reg("Frankfurter no responde",
                R(CS, CC, "ErrorNegocio(«No se pudo consultar la tasa de cambio»)"),
                R(CWS, APP, "CompraResponseDTO(ERROR, «No se pudo consultar la tasa de cambio»)"))),
    )),
    Secuencia("Generar Tabla de Amortización",
              "CreditoWebService.simularAmortizacion y consultarAmortizacion -> CreditoController.", (
        L(C, APP, "elegir «Crédito» y un plazo de 3 a 18 meses"),
        L(APP, CRWS, "simularAmortizacion(importe, plazoMeses)"),
        L(CRWS, CRC, "simular(importe, plazo, fecha)"),
        P(CRC, "validarPlazo(plazo)"),
        L(CRC, AS, "calcular(monto, meses, tasaAnual, fecha)"),
        P(AS, "cuota fija C = M · i / (1 - (1 + i)^-n) con i = 16,5 % / 12"),
        P(AS, "interés, capital y saldo de cada mes; la última cuota deja el saldo en 0,00"),
        R(AS, CRC, "CreditoResponseDTO(monto, tasaAnual, plazoMeses, valorCuota, cuotas)"),
        R(CRC, CRWS, "CreditoResponseDTO"),
        P(CRWS, "copiar(origen, destino)"),
        R(CRWS, APP, "CreditoResponseDTO(OK, cuotas)"),
        R(APP, C, "mostrar la tabla con los totales de cuota, interés y capital"),
        OPT("el cliente consulta el crédito de una compra",
            L(C, APP, "abrir el crédito de una compra"),
            L(APP, CRWS, "consultarAmortizacion(token, idCredito)"),
            L(CRWS, CRC, "consultar(token, idCredito)"),
            L(CRC, TS, CLIENTE),
            R(TS, CRC, "Sesion(idUsuario, usuario, tipo)"),
            L(CRC, CRR, "consultar(idCredito, idCliente)"),
            L(CRR, BD, "SELECT ... FROM CREDITOS c ... y sus CUOTAS_AMORTIZACION"),
            R(BD, CRR, "crédito y cuotas"),
            R(CRR, CRC, "CreditoResponseDTO"),
            R(CRC, CRWS, "CreditoResponseDTO"),
            R(CRWS, APP, "CreditoResponseDTO(OK, cuotas guardadas)"),
            R(APP, C, "mostrar la tabla guardada")),
        ALT(reg("el plazo está fuera de rango",
                R(CRC, CRWS, "ErrorNegocio(«El plazo debe ser de 3 a 18 meses»)"),
                R(CRWS, APP, "CreditoResponseDTO(ERROR, «El plazo debe ser de 3 a 18 meses»)")),
            reg("el importe es nulo, cero o negativo",
                R(CRC, CRWS, "ErrorNegocio(«Importe no válido»)")),
            reg("el crédito es de otro cliente o no existe",
                R(CRR, CRC, "ErrorNegocio(«Crédito no disponible»)"))),
    )),
    Secuencia("Generar y Consultar Factura", "CompraWebService.consultarFactura -> CompraController.consultarFactura.", (
        L(C, APP, "elegir una compra en «Mis compras»"),
        L(APP, CWS, "consultarFactura(token, numeroFactura)"),
        L(CWS, CC, "consultarFactura(token, numero)"),
        L(CC, TS, CLIENTE),
        R(TS, CC, "Sesion(idUsuario, usuario, tipo)"),
        L(CC, EC, "consultar(conexiones, compras, creditos, cliente, numero)"),
        L(EC, CR, "consultarFactura(conexion, cliente, numero)"),
        L(CR, BD, "SELECT ... FROM FACTURAS f JOIN BOLETOS ... JOIN COMPRAS ... y su FACTURA_DETALLE"),
        R(BD, CR, "factura, detalle y boletos"),
        R(CR, EC, "FacturaDTO"),
        OPT("la compra es a crédito",
            L(EC, CRR, "listarCuotas(conexion, idCredito)"),
            L(CRR, BD, "SELECT * FROM CUOTAS_AMORTIZACION WHERE ID_CREDITO = ? ORDER BY NUMERO_CUOTA"),
            R(BD, CRR, "cuotas"),
            R(CRR, EC, "List<CuotaDTO>")),
        R(EC, CC, "FacturaDTO"),
        L(CC, EC, "conQr(factura)"),
        L(EC, QR, "generarPng(codigoQr)"),
        R(QR, EC, "imagen PNG del código QR"),
        R(EC, CC, "FacturaDTO con qrPng"),
        R(CC, CWS, "FacturaDTO"),
        R(CWS, APP, "CompraResponseDTO(OK, factura)"),
        R(APP, C, "mostrar la factura con el código QR y, si es crédito, la tabla de amortización"),
        ALT(reg("la factura no existe o es de otro cliente",
                R(CR, EC, "ErrorNegocio(«Factura no disponible»)"),
                R(CWS, APP, "CompraResponseDTO(ERROR, «Factura no disponible»)")),
            reg("el token venció",
                R(TS, CC, "ErrorNegocio(«Sesión inválida o vencida»)"),
                R(CWS, APP, "CompraResponseDTO(ERROR, «Sesión inválida o vencida»)"),
                R(APP, C, "pedir iniciar sesión otra vez"))),
    )),
    Secuencia("Verificar Boleto", "CompraWebService.consultarBoleto (sin token) -> CompraController.consultarBoleto.", (
        L(V, APP, "apuntar la cámara al código QR o escribir el código y presionar «Verificar»"),
        P(APP, "leer el texto del código QR"),
        L(APP, CWS, "consultarBoleto(codigoQr)"),
        L(CWS, CC, "consultarBoleto(qr)"),
        L(CC, QR, "validar(qr)"),
        R(QR, CC, "código con el formato VIAJECITOS|BOLETO|<UUID>"),
        L(CC, CR, "consultarBoleto(conexion, codigo)"),
        L(CR, BD, "SELECT ... FROM BOLETOS b JOIN VUELOS ... JOIN PASAJEROS ... WHERE b.CODIGO_QR = ?"),
        R(BD, CR, "boleto con su vuelo y su pasajero"),
        R(CR, CC, "BoletoDTO"),
        R(CC, CWS, "BoletoDTO"),
        R(CWS, APP, "CompraResponseDTO(OK, boleto)"),
        R(APP, V, "mostrar «Boleto válido» con el pasajero, el vuelo, el asiento y el estado"),
        ALT(reg("no hay código",
                R(APP, V, "mostrar «Ingrese el código QR del boleto»")),
            reg("el texto no tiene el formato VIAJECITOS|BOLETO|<UUID>",
                R(QR, CC, "ErrorNegocio(«Código QR no válido»)"),
                R(CWS, APP, "CompraResponseDTO(ERROR, «Código QR no válido»)")),
            reg("no hay un boleto con ese código",
                R(CR, CC, "ErrorNegocio(«Boleto no registrado»)"),
                R(CWS, APP, "CompraResponseDTO(ERROR, «Boleto no registrado»)"),
                R(APP, V, "mostrar el mensaje en rojo"))),
    )),
    Secuencia("Consultar Rutas entre Ciudades", "CiudadWebService.listarCiudades y OSRM desde el cliente.", (
        L(V, APP, "elegir «Rutas entre ciudades»"),
        *_listar_ciudades(),
        R(APP, V, "mostrar las listas «Desde» y «Hasta»"),
        L(V, APP, "elegir las dos ciudades y presionar «Calcular ruta»"),
        P(APP, "validar que las ciudades sean distintas"),
        L(APP, OSRM, "GET https://router.project-osrm.org/route/v1/driving/{lon1},{lat1};{lon2},{lat2}"
                     "?alternatives=3"),
        R(OSRM, APP, "código Ok y hasta tres rutas con distancia, duración y geometría"),
        P(APP, "convertir a kilómetros y a horas y minutos y marcar «Más corta» y «Más rápida»"),
        R(APP, V, "mostrar la tabla de alternativas y el mapa frente a la duración del vuelo"),
        ALT(reg("las ciudades son iguales o falta elegir una",
                R(APP, V, "mostrar «Seleccione dos ciudades distintas»")),
            reg("OSRM no responde en 10 segundos o no encuentra rutas",
                R(OSRM, APP, "error o tiempo agotado"),
                R(APP, V, "mostrar «No se pudo calcular la ruta» con los marcadores y la línea del vuelo"))),
    )),
    Secuencia("Localizar Oficinas y Aeropuertos",
              "CiudadWebService.listarOficinasActivas (sin token) y OSRM desde el cliente.", (
        L(V, APP, "elegir «Oficinas»"),
        L(APP, CIWS, "listarOficinasActivas()"),
        L(CIWS, CIC, "listarOficinas(null, true)"),
        L(CIC, CIR, "listarOficinas(soloActivas)"),
        L(CIR, BD, "SELECT * FROM OFICINAS WHERE ESTADO = 'ACTIVA' ORDER BY NOMBRE"),
        R(BD, CIR, "oficinas y aeropuertos activos"),
        R(CIR, CIC, "List<OficinaDTO>"),
        R(CIC, CIWS, "List<OficinaDTO>"),
        R(CIWS, APP, "CiudadResponseDTO(OK, oficinas)"),
        R(APP, V, "mostrar el mapa con un marcador por oficina y la lista"),
        OPT("el usuario presiona «Usar mi ubicación»",
            L(V, APP, "presionar «Usar mi ubicación» o marcar un punto en el mapa"),
            P(APP, "obtener la posición y ordenar las oficinas por distancia en línea recta"),
            R(APP, V, "mostrar la lista de la más cercana a la más lejana")),
        OPT("el usuario elige una oficina y presiona «Cómo llegar»",
            L(V, APP, "presionar «Cómo llegar»"),
            L(APP, OSRM, "GET https://router.project-osrm.org/route/v1/driving/{lon1},{lat1};{lon2},{lat2}"),
            R(OSRM, APP, "ruta con distancia y duración"),
            R(APP, V, "dibujar la ruta y mostrar su distancia y su duración")),
        ALT(reg("no hay oficinas activas",
                R(APP, V, "mostrar «No hay oficinas disponibles»")),
            reg("OSRM no responde",
                R(OSRM, APP, "error o tiempo agotado"),
                R(APP, V, "mostrar «No se pudo calcular la ruta» y mantener la oficina en el mapa"))),
    )),
    Secuencia("Gestionar Oficinas",
              "CiudadWebService.listarOficinas y registrarOficina; actualizarOficina (guardar con nueva = false) "
              "y cambiarEstadoOficina (cambiarEstado) siguen la misma cadena.", (
        L(E, APP, "elegir «Administrar oficinas»"),
        L(APP, CIWS, "listarOficinas(token)"),
        L(CIWS, CIC, "listarOficinas(token, false)"),
        L(CIC, TS, 'validarTipo(token, "EMPLEADO")'),
        R(TS, CIC, "Sesion(idUsuario, usuario, tipo)"),
        L(CIC, CIR, "listarOficinas(soloActivas)"),
        L(CIR, BD, "SELECT * FROM OFICINAS ORDER BY NOMBRE"),
        R(BD, CIR, "oficinas activas e inactivas"),
        R(CIR, CIC, "List<OficinaDTO>"),
        R(CIC, CIWS, "List<OficinaDTO>"),
        R(CIWS, APP, "CiudadResponseDTO(OK, oficinas)"),
        R(APP, E, "mostrar la tabla con «Nueva», «Editar» y «Activar» o «Desactivar»"),
        OPT("el empleado registra una oficina nueva",
            L(E, APP, "presionar «Nueva», completar los datos y presionar «Guardar»"),
            L(APP, CIWS, "registrarOficina(token, oficina)"),
            L(CIWS, CIC, "guardar(token, oficina, true)"),
            L(CIC, TS, 'validarTipo(token, "EMPLEADO")'),
            R(TS, CIC, "Sesion(idUsuario, usuario, tipo)"),
            P(CIC, "validar el nombre, la ciudad, el tipo OFICINA o AEROPUERTO y las coordenadas"),
            L(CIC, CIR, "guardar(oficina)"),
            L(CIR, BD, "INSERT INTO OFICINAS (NOMBRE, DIRECCION, CIUDAD, TIPO, LATITUD, LONGITUD, HORARIO, TELEFONO)"),
            R(BD, CIR, "ID_OFICINA"),
            R(CIR, CIC, "OficinaDTO"),
            R(CIC, CIWS, "OficinaDTO"),
            R(CIWS, APP, "CiudadResponseDTO(OK, oficina)"),
            R(APP, E, "mostrar el mensaje y actualizar la tabla")),
        ALT(reg("el token es de un cliente",
                R(TS, CIC, "ErrorNegocio(«No tiene permiso para esta operación»)"),
                R(CIWS, APP, "CiudadResponseDTO(ERROR, «No tiene permiso para esta operación»)")),
            reg("el tipo o las coordenadas no son válidos",
                R(CIC, CIWS, "ErrorNegocio(«Tipo de oficina no válido» o «Coordenadas no válidas»)"))),
    )),
    Secuencia("Convertir Moneda", "ConversionWebService.listarMonedas y convertirMonto -> ConversionController.", (
        L(C, APP, "elegir «Convertir moneda»"),
        L(APP, COWS, "listarMonedas()"),
        R(COWS, APP, "ConversionResponseDTO(OK, monedas)"),
        R(APP, C, "mostrar «Importe en USD» y «Moneda destino»"),
        L(C, APP, "escribir el importe, elegir la moneda y presionar «Convertir»"),
        P(APP, "validar que el importe sea mayor que cero"),
        L(APP, COWS, "convertirMonto(token, importe, monedaDestino)"),
        L(COWS, COC, "convertir(token, importe, destino, respuesta)"),
        L(COC, TS, "validar(token)"),
        R(TS, COC, "Sesion(idUsuario, usuario, tipo)"),
        L(COC, CS, "moneda(destino)"),
        R(CS, COC, "código de la moneda en mayúsculas"),
        L(COC, CS, "tasa(moneda)"),
        P(CS, "buscar una tasa vigente en la caché"),
        L(CS, FRANKFURTER, GET_TASA),
        R(FRANKFURTER, CS, "JSON con el campo rate"),
        P(CS, "leerTasa(cuerpo)"),
        R(CS, COC, "tasa"),
        L(COC, CS, "convertir(importe, tasa, moneda)"),
        R(CS, COC, "importe convertido (sin decimales en JPY)"),
        R(COC, COWS, "respuesta con la tasa y el importe convertido"),
        R(COWS, APP, "ConversionResponseDTO(OK, tasa, convertido)"),
        R(APP, C, "mostrar «<importe> USD = <convertido> <moneda>» y la tasa"),
        ALT(reg("el importe no es válido",
                R(COC, COWS, "ErrorNegocio(«Importe no válido»)"),
                R(COWS, APP, "ConversionResponseDTO(ERROR, «Importe no válido»)")),
            reg("Frankfurter no responde y no hay tasa en caché",
                R(CS, COC, "ErrorNegocio(«No se pudo consultar la tasa de cambio»)"),
                R(COWS, APP, "ConversionResponseDTO(ERROR, «No se pudo consultar la tasa de cambio»)"))),
    )),
    Secuencia("Validar Token", "TokenService.validarTipo, con CompraWebService.listarMisCompras como ejemplo.", (
        L(C, APP, "elegir «Mis compras»"),
        L(APP, CWS, "listarMisCompras(token)"),
        L(CWS, CC, "listarCompras(token)"),
        L(CC, TS, CLIENTE),
        P(TS, "validar(token)"),
        P(TS, "buscar el token en SESIONES y comprobar que su vencimiento sea posterior a ahora"),
        P(TS, "renovar el vencimiento a ahora + 15 minutos"),
        P(TS, "comprobar que el tipo de la sesión sea CLIENTE"),
        R(TS, CC, "Sesion(idUsuario, usuario, tipo, vencimiento)"),
        L(CC, CR, "listarCompras(conexion, cliente)"),
        L(CR, BD, "SELECT ... FROM FACTURAS f ... ORDER BY f.NUMERO_FACTURA DESC (del idUsuario de la sesión)"),
        R(BD, CR, "facturas del cliente"),
        R(CR, CC, "List<FacturaDTO>"),
        R(CC, CWS, "List<FacturaDTO>"),
        R(CWS, APP, "CompraResponseDTO(OK, facturas)"),
        R(APP, C, "mostrar las compras"),
        ALT(reg("el token es nulo, no existe o venció",
                R(TS, CC, "ErrorNegocio(«Sesión inválida o vencida»)"),
                R(CWS, APP, "CompraResponseDTO(ERROR, «Sesión inválida o vencida»)"),
                R(APP, C, "borrar la sesión y mostrar el inicio de sesión, conservando la reserva")),
            reg("el tipo no coincide (token de un empleado)",
                R(TS, CC, "ErrorNegocio(«No tiene permiso para esta operación»)"),
                R(CWS, APP, "CompraResponseDTO(ERROR, «No tiene permiso para esta operación»)"))),
    )),
    Secuencia("Consultar Tipo de Cambio", "ConversionService.tasa, llamado desde ConversionController.convertir.", (
        L(C, APP, "presionar «Convertir»"),
        L(APP, COWS, "convertirMonto(token, importe, monedaDestino)"),
        L(COWS, COC, "convertir(token, importe, destino, respuesta)"),
        L(COC, CS, "moneda(destino)"),
        R(CS, COC, "moneda de la lista USD, EUR, GBP, JPY, CAD, MXN, BRL, CHF, CNY o RUB"),
        L(COC, CS, "tasa(moneda)"),
        ALT(reg("la moneda es USD",
                R(CS, COC, "tasa 1 sin consultar el servicio")),
            reg("hay una tasa vigente en la caché",
                R(CS, COC, "tasa guardada en la caché")),
            reg("no hay una tasa vigente",
                L(CS, FRANKFURTER, GET_TASA + " (espera de 5 segundos)"),
                R(FRANKFURTER, CS, "JSON con el campo rate"),
                P(CS, "leerTasa(cuerpo)"),
                P(CS, "guardar la tasa en la caché por 60 minutos"),
                R(CS, COC, "tasa con 10 decimales"))),
        L(COC, CS, "convertir(importe, tasa, moneda)"),
        R(CS, COC, "importe convertido"),
        R(COC, COWS, "respuesta con la tasa"),
        R(COWS, APP, "ConversionResponseDTO(OK, tasa, convertido)"),
        R(APP, C, "mostrar el importe convertido y la tasa"),
        ALT(reg("Frankfurter no responde en 5 segundos o responde con un código distinto de 200",
                R(FRANKFURTER, CS, "error o tiempo agotado"),
                R(CS, COC, "ErrorNegocio(«No se pudo consultar la tasa de cambio»)")),
            reg("la tasa es cero, negativa o desproporcionada",
                R(CS, COC, "ErrorNegocio(«Tasa de cambio no válida»)")),
            reg("la moneda no está en la lista",
                R(CS, COC, "ErrorNegocio(«Moneda no disponible»)"),
                R(COWS, APP, "ConversionResponseDTO(ERROR, «Moneda no disponible»)"))),
    )),
    Secuencia("Calcular Ruta por Carretera", "Lo hace el cliente con OSRM; la ubicación no se envía a Cóndor.", (
        L(V, APP, "presionar «Calcular ruta» o «Cómo llegar»"),
        P(APP, "validar latitud entre -90 y 90 y longitud entre -180 y 180"),
        L(APP, OSRM, "GET https://router.project-osrm.org/route/v1/driving/{lon1},{lat1};{lon2},{lat2}"
                     "?alternatives=3&geometries=geojson&overview=full"),
        R(OSRM, APP, "código Ok y hasta tres rutas (distancia en metros, duración en segundos y geometría)"),
        P(APP, "convertir la distancia a kilómetros y la duración a horas y minutos"),
        P(APP, "marcar «Más corta» y «Más rápida»"),
        R(APP, V, "entregar las alternativas a la pantalla que las pidió"),
        ALT(reg("un punto no es válido",
                R(APP, V, "mostrar «Ingrese coordenadas válidas» sin consultar")),
            reg("OSRM no responde en 10 segundos o devuelve un error",
                R(OSRM, APP, "error o tiempo agotado"),
                R(APP, V, "mostrar «No se pudo calcular la ruta»"))),
    )),
    Secuencia("Generar Respuesta Estructurada", "RespuestaSoap.ejecutar, con LoginWebService.login como ejemplo.", (
        L(C, APP, "presionar «Ingresar»"),
        L(APP, LWS, "login(usuario, clave)"),
        L(LWS, "RespuestaSoap", "ejecutar(new LoginResponseDTO(), operacion)"),
        P("RespuestaSoap", "respuesta con estado OK y «Operación realizada correctamente»"),
        L("RespuestaSoap", LC, "login(usuario, clave, respuesta)"),
        R(LC, "RespuestaSoap", "respuesta con token, usuario, tipo y «Sesión iniciada»"),
        R("RespuestaSoap", LWS, "LoginResponseDTO(OK)"),
        R(LWS, APP, "mensaje SOAP con LoginResponseDTO(estado, mensaje, datos)"),
        P(APP, "revisar el estado de la respuesta"),
        R(APP, C, "usar los datos porque el estado es OK"),
        ALT(reg("error de negocio",
                R(LC, "RespuestaSoap", "ErrorNegocio(«Usuario o clave incorrectos»)"),
                P("RespuestaSoap", "estado ERROR con el mensaje del error"),
                R("RespuestaSoap", LWS, "LoginResponseDTO(ERROR, «Usuario o clave incorrectos»)"),
                R(LWS, APP, "LoginResponseDTO(ERROR, «Usuario o clave incorrectos»)"),
                R(APP, C, "mostrar el mensaje tal cual")),
            reg("error inesperado (base de datos, red o programación)",
                R(LC, "RespuestaSoap", "SQLException u otro Throwable"),
                P("RespuestaSoap", "registrar el detalle en el log del servidor (Level.WARNING)"),
                R("RespuestaSoap", LWS, "LoginResponseDTO(ERROR, «Servicio no disponible, intente más tarde»)"),
                R(LWS, APP, "LoginResponseDTO(ERROR, «Servicio no disponible, intente más tarde»)"),
                R(APP, C, "mostrar el mensaje sin detalles internos"))),
    )),
    Secuencia("Gestionar Carrito",
              "CarritoWebService.crearCarrito y agregarTramo -> CarritoController.crear y agregarTramo; "
              "quitarTramo, consultarCarrito y cancelarCarrito siguen la misma cadena.", (
        L(C, APP, "elegir los vuelos y presionar «Continuar»"),
        L(APP, CAWS, "crearCarrito(token)"),
        L(CAWS, CAC, "crear(token)"),
        L(CAC, TS, CLIENTE),
        R(TS, CAC, "Sesion(idUsuario, usuario, tipo)"),
        L(CAC, CR, "bloquearCliente(conexion, cliente)"),
        R(CR, CAC, "cliente bloqueado (FOR UPDATE)"),
        L(CAC, CAR, "listarAbiertos(conexion, cliente)"),
        L(CAR, BD, "SELECT ID_CARRITO FROM CARRITOS WHERE ID_CLIENTE = ? AND ESTADO = 'ABIERTO'"),
        R(BD, CAR, "carritos abiertos"),
        R(CAR, CAC, "List<String>"),
        ALT(reg("no tiene un carrito abierto vigente",
                L(CAC, CAR, "crear(conexion, carrito)"),
                L(CAR, BD, "INSERT INTO CARRITOS (ID_CARRITO, ID_CLIENTE, ESTADO, CREADO, VENCE, EXTENDIDO)"),
                R(BD, CAR, "1 fila insertada"),
                R(CAR, CAC, "void")),
            reg("ya tiene un carrito abierto vigente",
                P(CAC, "armar(conexion, vigente, ahora)"))),
        R(CAC, CAWS, "CarritoDTO"),
        R(CAWS, APP, "CarritoResponseDTO(OK, carrito)"),
        L(APP, CAWS, "agregarTramo(token, idCarrito, idVuelo)"),
        L(CAWS, CAC, "agregarTramo(token, idCarrito, idVuelo)"),
        P(CAC, "abierto(conexion, cliente, id, ahora)"),
        L(CAC, CAR, "agregarTramo(conexion, idCarrito, orden, idVuelo)"),
        L(CAR, BD, "INSERT INTO CARRITO_TRAMOS (ID_CARRITO, ORDEN, ID_VUELO)"),
        R(BD, CAR, "1 fila insertada"),
        R(CAR, CAC, "void"),
        R(CAC, CAWS, "CarritoDTO con el tramo"),
        R(CAWS, APP, "CarritoResponseDTO(OK, carrito)"),
        R(APP, C, "abrir Pasajeros"),
        ALT(reg("el carrito ya tiene 4 vuelos o el vuelo sale antes de que llegue el anterior",
                R(CAC, CAWS, "ErrorNegocio(«El carrito admite hasta 4 vuelos» o "
                             "«Los vuelos deben estar en orden de fecha»)"),
                R(CAWS, APP, "CarritoResponseDTO(ERROR, mensaje)"))),
    )),
    Secuencia("Registrar Pasajeros", "CarritoWebService.registrarPasajeros -> CarritoController.registrarPasajeros.", (
        L(C, APP, "completar la tarjeta de cada pasajero y presionar «Continuar»"),
        P(APP, "validar la cédula y el pasaporte al salir de cada campo"),
        L(APP, CAWS, "registrarPasajeros(token, idCarrito, pasajeros)"),
        L(CAWS, CAC, "registrarPasajeros(token, idCarrito, lista)"),
        L(CAC, TS, CLIENTE),
        R(TS, CAC, "Sesion(idUsuario, usuario, tipo)"),
        P(CAC, "abierto(conexion, cliente, id, ahora)"),
        L(CAC, CAR, "listarTramos(conexion, idCarrito)"),
        L(CAR, BD, "SELECT ... FROM VUELOS v ... JOIN CARRITO_TRAMOS t ... ORDER BY t.ORDEN"),
        R(BD, CAR, "vuelos del carrito"),
        R(CAR, CAC, "List<VueloCarrito>"),
        P(CAC, "validarPasajeros(conexion, cliente, recibidos, primerVuelo, hoy)"),
        L(CAC, VAL, "cedulaValida(documento) o pasaporte(documento)"),
        R(VAL, CAC, "documento válido"),
        L(CAC, VAL, "tipoPasajero(fecha, primerVuelo)"),
        R(VAL, CAC, "ADULTO, NINO o INFANTE"),
        L(CAC, CAR, "guardarPasajeros(conexion, idCarrito, pasajeros)"),
        L(CAR, BD, "DELETE FROM CARRITO_PASAJEROS WHERE ID_CARRITO = ? e INSERT INTO CARRITO_PASAJEROS"),
        R(BD, CAR, "pasajeros guardados"),
        R(CAR, CAC, "void"),
        R(CAC, CAWS, "CarritoDTO con los pasajeros y su tipo"),
        R(CAWS, APP, "CarritoResponseDTO(OK, carrito)"),
        R(APP, C, "abrir Asientos"),
        ALT(reg("no viaja un adulto, un infante no tiene un adulto distinto o un documento se repite",
                R(CAC, CAWS, "ErrorNegocio(«Debe viajar al menos un adulto», «Cada infante debe viajar con un "
                             "adulto distinto» o «El documento ya está en el carrito»)"),
                R(CAWS, APP, "CarritoResponseDTO(ERROR, mensaje)"),
                R(APP, C, "mostrar el mensaje en la tarjeta del pasajero")),
            reg("la cédula o el pasaporte no son válidos",
                R(CAC, CAWS, "ErrorNegocio(«Cédula no válida» o «Pasaporte no válido»)"))),
    )),
    Secuencia("Sugerir Asientos", "CarritoWebService.sugerirAsientos -> CarritoController y SugerenciaService.sugerir.", (
        L(C, APP, "pedir la sugerencia de asientos"),
        L(APP, CAWS, "sugerirAsientos(token, idCarrito, idVuelo, incluirPreferente)"),
        L(CAWS, CAC, "sugerirAsientos(token, idCarrito, idVuelo, incluirPreferente)"),
        P(CAC, "cliente(token)"),
        P(CAC, "abierto(conexion, cliente, id, ahora)"),
        P(CAC, "tramo(conexion, id, idVuelo)"),
        L(CAC, CAR, "listarPasajeros(conexion, idCarrito)"),
        L(CAR, BD, "SELECT * FROM CARRITO_PASAJEROS WHERE ID_CARRITO = ? ORDER BY NUMERO"),
        R(BD, CAR, "pasajeros del carrito"),
        R(CAR, CAC, "List<PasajeroCarrito>"),
        L(CAC, CAR, "mapa(conexion, idVuelo, idCarrito, ahora)"),
        L(CAR, BD, "SELECT ... FROM ASIENTOS ... con BOLETOS y RETENCIONES_ASIENTO vigentes"),
        R(BD, CAR, "asientos con su estado"),
        R(CAR, CAC, "List<AsientoDTO>"),
        L(CAC, SS, "sugerir(avion, mapa, pasajeros, incluirPreferente)"),
        P(SS, "buscar un bloque contiguo en una fila, luego en dos y tres filas seguidas"),
        P(SS, "excluir la salida de emergencia para niños y adultos con infante"),
        OPT("no hay un bloque contiguo para todos",
            P(SS, "elegir la mejor ubicación con el aviso «No hay <N> asientos juntos; le sugerimos la mejor "
                  "ubicación disponible»")),
        R(SS, CAC, "SugerenciaDTO"),
        R(CAC, CAWS, "SugerenciaDTO"),
        R(CAWS, APP, "SugerenciaResponseDTO(OK, sugerencia)"),
        R(APP, C, "marcar los asientos sugeridos en el mapa (se retienen con asignarAsientos)"),
        ALT(reg("no alcanzan los asientos libres",
                R(SS, CAC, "ErrorNegocio(«No hay asientos suficientes en este vuelo»)"),
                R(CAWS, APP, "SugerenciaResponseDTO(ERROR, «No hay asientos suficientes en este vuelo»)"))),
    )),
    Secuencia("Retener Asientos",
              "CarritoWebService.listarAsientosCarrito, asignarAsientos y extenderRetencion -> CarritoController.", (
        L(C, APP, "abrir Asientos de un vuelo"),
        L(APP, CAWS, "listarAsientosCarrito(token, idCarrito, idVuelo)"),
        L(CAWS, CAC, "listarAsientos(token, idCarrito, idVuelo)"),
        L(CAC, CAR, "mapa(conexion, idVuelo, idCarrito, ahora)"),
        R(CAR, CAC, "asientos LIBRE, OCUPADO o RETENIDO"),
        R(CAC, CAWS, "MapaAvionDTO"),
        R(CAWS, APP, "MapaAsientosResponseDTO(OK, mapa)"),
        R(APP, C, "dibujar el fuselaje con los asientos libres, ocupados y retenidos"),
        L(C, APP, "tocar un asiento para cada pasajero"),
        L(APP, CAWS, "asignarAsientos(token, idCarrito, idVuelo, asignaciones)"),
        L(CAWS, CAC, "asignarAsientos(token, idCarrito, idVuelo, lista)"),
        L(CAC, CAR, "bloquearAsientos(conexion, idVuelo, codigos)"),
        L(CAR, BD, "SELECT ... FROM ASIENTOS WHERE ID_VUELO = ? AND CODIGO_ASIENTO = ? FOR UPDATE, "
                   "en orden de código"),
        R(BD, CAR, "asientos bloqueados"),
        R(CAR, CAC, "List<AsientoDTO>"),
        L(CAC, CAR, "borrarRetencionesVencidas(conexion, idVuelo, ahora)"),
        R(CAR, CAC, "void"),
        L(CAC, CAR, "asientosTomados(conexion, idVuelo, codigos, idCarrito, ahora)"),
        R(CAR, CAC, "lista vacía"),
        L(CAC, CAR, "insertarRetencion(conexion, idCarrito, retencion)"),
        L(CAR, BD, "INSERT INTO RETENCIONES_ASIENTO (ID_VUELO, CODIGO_ASIENTO, ID_CARRITO, NUMERO_PASAJERO, VENCE)"),
        R(BD, CAR, "1 fila insertada"),
        R(CAR, CAC, "void"),
        R(CAC, CAWS, "CarritoDTO con vence y segundosRestantes"),
        R(CAWS, APP, "CarritoResponseDTO(OK, carrito)"),
        R(APP, C, "mostrar «Reserva vence en mm:ss»"),
        OPT("quedan tres minutos o menos y la reserva no se extendió",
            L(APP, CAWS, "extenderRetencion(token, idCarrito)"),
            R(CAWS, APP, "CarritoResponseDTO(OK, carrito con 10 minutos más)")),
        ALT(reg("otro carrito retuvo o compró el asiento primero",
                R(CAC, CAWS, "ErrorNegocio(«Asiento ocupado: <código>»)"),
                R(CAWS, APP, "CarritoResponseDTO(ERROR, «Asiento ocupado: <código>»)"))),
    )),
    Secuencia("Pagar Carrito", "CarritoWebService.pagarCarrito -> CarritoController.pagar y EmisionCompra.emitir.", (
        L(C, APP, "elegir la forma de pago, el plazo y la moneda y confirmar el pago"),
        P(APP, "generar la clave de idempotencia (UUID)"),
        L(APP, CAWS, "pagarCarrito(token, idCarrito, formaPago, plazoMeses, monedaReferencia, claveIdempotencia)"),
        L(CAWS, CAC, "pagar(token, idCarrito, formaPago, plazoMeses, monedaReferencia, claveIdempotencia)"),
        P(CAC, "cliente(token)"),
        L(CAC, CR, "buscarPorClave(conexion, cliente, clave)"),
        R(CR, CAC, "null (la clave no se usó)"),
        L(CAC, CS, "tasa(moneda)"),
        L(CS, FRANKFURTER, GET_TASA),
        R(FRANKFURTER, CS, "JSON con el campo rate"),
        R(CS, CAC, "tasa"),
        L(CAC, EC, "emitir(conexion, compras, creditos, cliente, idCarrito, clave, false, pasajeros, boletos, "
                   "formaPago, plazo, moneda, tasa, ahora)"),
        L(EC, PNR, "generar()"),
        R(PNR, EC, "PNR de 6 caracteres"),
        L(EC, CR, "guardarCompra(conexion, codigoReserva, cliente, idCarrito, clave, fecha)"),
        L(CR, BD, "INSERT INTO COMPRAS (CODIGO_RESERVA, ID_CLIENTE, ID_CARRITO, CLAVE_IDEMPOTENCIA, FECHA)"),
        R(BD, CR, "ID_COMPRA"),
        R(CR, EC, "idCompra"),
        OPT("el pago es a crédito",
            L(EC, CRC, "simular(total, plazo, fecha)"),
            R(CRC, EC, "CreditoResponseDTO sobre el total con IVA")),
        R(EC, CAC, "número de factura (PASAJEROS, BOLETOS, FACTURAS y FACTURA_DETALLE guardados)"),
        L(CAC, CAR, "actualizar(conexion, carrito PAGADO)"),
        R(CAR, CAC, "void"),
        R(CAC, CAWS, "FacturaDTO con el PNR y los pases con QR"),
        R(CAWS, APP, "CompraResponseDTO(OK, factura)"),
        R(APP, C, "mostrar la factura con el PNR y los pases"),
        ALT(reg("la misma clave ya pagó este carrito",
                R(CR, CAC, "CompraRegistrada del mismo carrito"),
                R(CAWS, APP, "CompraResponseDTO(OK, la misma factura)")),
            reg("la reserva venció",
                R(CAC, CAWS, "ErrorNegocio(«Su reserva venció y los asientos fueron liberados»)"),
                R(CAWS, APP, "CompraResponseDTO(ERROR, «Su reserva venció y los asientos fueron liberados»)"))),
    )),
    Secuencia("Consultar Compra por PNR", "CompraWebService.consultarCompra -> CompraController.consultarCompra.", (
        L(C, APP, "escribir el código de reserva (PNR)"),
        L(APP, CWS, "consultarCompra(token, codigoReserva)"),
        L(CWS, CC, "consultarCompra(token, codigoReserva)"),
        L(CC, TS, CLIENTE),
        R(TS, CC, "Sesion(idUsuario, usuario, tipo)"),
        L(CC, PNR, "validar(codigoReserva)"),
        R(PNR, CC, "PNR en mayúsculas"),
        L(CC, CR, "buscarFacturaPorReserva(conexion, cliente, codigo)"),
        L(CR, BD, "SELECT f.NUMERO_FACTURA FROM COMPRAS co JOIN FACTURAS f ... WHERE co.ID_CLIENTE = ? "
                  "AND co.CODIGO_RESERVA = ?"),
        R(BD, CR, "número de factura"),
        R(CR, CC, "numero"),
        L(CC, EC, "consultar(conexion, compras, creditos, cliente, numero)"),
        L(EC, CR, "consultarFactura(conexion, cliente, numero)"),
        R(CR, EC, "FacturaDTO"),
        R(EC, CC, "FacturaDTO con detalle y boletos"),
        L(CC, EC, "conQr(factura)"),
        L(EC, QR, "generarPng(codigoQr)"),
        R(QR, EC, "imagen PNG del código QR"),
        R(EC, CC, "FacturaDTO con qrPng"),
        R(CC, CWS, "FacturaDTO"),
        R(CWS, APP, "CompraResponseDTO(OK, factura)"),
        R(APP, C, "mostrar la factura y los pases de la compra"),
        ALT(reg("el código no tiene 6 caracteres válidos",
                R(PNR, CC, "ErrorNegocio(«Código de reserva no válido»)"),
                R(CWS, APP, "CompraResponseDTO(ERROR, «Código de reserva no válido»)")),
            reg("la reserva no existe o es de otro cliente",
                R(CR, CC, "ErrorNegocio(«Reserva no registrada»)"),
                R(CWS, APP, "CompraResponseDTO(ERROR, «Reserva no registrada»)"))),
    )),
    Secuencia("Mis viajes", "CompraWebService.listarMisCompras -> CompraController.listarCompras.", (
        L(C, APP, "elegir «Mis viajes»"),
        L(APP, CWS, "listarMisCompras(token)"),
        L(CWS, CC, "listarCompras(token)"),
        L(CC, TS, CLIENTE),
        R(TS, CC, "Sesion(idUsuario, usuario, tipo)"),
        L(CC, CR, "listarCompras(conexion, cliente)"),
        L(CR, BD, "SELECT ... FROM FACTURAS f ... JOIN COMPRAS ... ORDER BY f.NUMERO_FACTURA DESC"),
        R(BD, CR, "cabeceras de las facturas"),
        R(CR, CC, "List<FacturaDTO>"),
        R(CC, CWS, "List<FacturaDTO>"),
        R(CWS, APP, "CompraResponseDTO(OK, facturas)"),
        P(APP, "agrupar las compras por PNR en próximas y pasadas"),
        R(APP, C, "mostrar los viajes próximos y pasados"),
        OPT("el cliente elige una compra",
            L(C, APP, "elegir una compra"),
            L(APP, CWS, "consultarFactura(token, numeroFactura)"),
            R(CWS, APP, "CompraResponseDTO(OK, factura), como en Generar y Consultar Factura"),
            R(APP, C, "abrir la factura con sus pases")),
        ALT(reg("el cliente no tiene compras",
                R(APP, C, "mostrar «Aún no tiene compras» y ofrecer buscar vuelos")),
            reg("el token venció",
                R(TS, CC, "ErrorNegocio(«Sesión inválida o vencida»)"),
                R(CWS, APP, "CompraResponseDTO(ERROR, «Sesión inválida o vencida»)"))),
    )),
]


def secuencia(caso):
    for s in SECUENCIAS:
        if s.caso == caso:
            return s
    raise KeyError(caso)


def mensajes(s):
    """Todos los mensajes de una secuencia, en orden, incluidos los de los fragmentos."""
    resultado = []
    for paso in s.pasos:
        if isinstance(paso, Mensaje):
            resultado.append(paso)
        else:
            for region in paso.regiones:
                resultado.extend(region.mensajes)
    return resultado


def capa(nombre):
    """Columna relativa de una línea de vida, como en los .oom de referencia: actor, cliente,
    servicio web, controlador, servicios, repositorios, base de datos y sistemas externos."""
    p = PARTICIPANTES[nombre]
    if p.tipo == "actor":
        return 0
    if nombre == APP:
        return 1
    for orden, carpeta in enumerate(("ws/", "controladores/", "servicios/", "modelos/repositorios/"), 2):
        if p.java.startswith(carpeta):
            return orden
    return 6 if nombre == BD else 7


def participantes(s):
    """Nombres de las líneas de vida por capa y, dentro de cada capa, en el orden en que aparecen."""
    nombres = []
    for m in mensajes(s):
        for n in (m.origen, m.destino):
            if n not in nombres:
                nombres.append(n)
    return sorted(nombres, key=lambda n: (capa(n), nombres.index(n)))
