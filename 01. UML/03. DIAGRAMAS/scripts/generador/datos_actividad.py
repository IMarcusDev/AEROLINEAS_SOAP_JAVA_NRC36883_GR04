# revisado y aprobado por Marcos Escobar
"""Datos de los diagramas de actividad de Viajecitos SA - Aerolíneas Cóndor (uno por caso de uso).

Fuentes:
- Los 17 casos del ECUD toman el «Flujo básico» y los «Flujo Alternativo» de
  `01. UML/02. ECUD/ECUD_JAVA_SOAP_AEROLINEAS_ESCOBAR.docx`.
- Los 7 casos del carrito toman el flujo de CLAUDE.md (Fase 2 y Fase 4, tabla de mensajes) y del
  código del servidor (`CarritoController`, `CarritoWebService`, `CompraWebService` y `SugerenciaService`).

Cada diagrama se escribe en un texto con una línea por elemento:
    carriles: Carril 1 | Carril 2 | ...
    id | inicio | carril | texto
    id | actividad | carril | texto
    id | decision | carril | texto
    id | fin | carril | texto
    origen > destino            (flujo sin condición)
    origen > destino | condición (flujo con condición; obligatorio al salir de una decisión)
Los carriles son el actor del caso de uso, «Aplicación cliente» (cualquiera de los cuatro clientes),
«Servidor Cóndor» y, si el caso los usa, los servicios externos. Las actividades se nombran con verbo
y objeto; los mensajes van entre «» con el texto exacto del ECUD o del servidor.
"""

from dataclasses import dataclass

APP = "Aplicación cliente"
SRV = "Servidor Cóndor"
CARRILES_PROPIOS = (APP, SRV)
CARRILES_EXTERNOS = ("Servicio de tipos de cambio", "Servicio de mapas y rutas")


@dataclass(frozen=True)
class Nodo:
    id: str
    tipo: str  # inicio, actividad, decision o fin
    carril: str
    texto: str


@dataclass(frozen=True)
class Flujo:
    origen: str
    destino: str
    condicion: str = ""


@dataclass(frozen=True)
class DiagramaActividad:
    caso: str
    carriles: tuple = ()
    nodos: tuple = ()
    flujos: tuple = ()

    def nodo(self, id_nodo):
        for n in self.nodos:
            if n.id == id_nodo:
                return n
        raise KeyError(id_nodo)


TIPOS = ("inicio", "actividad", "decision", "fin")


def leer(caso, texto):
    """Convierte el texto de un diagrama en un DiagramaActividad."""
    carriles, nodos, flujos = [], [], []
    for linea in texto.strip().split("\n"):
        linea = linea.strip()
        if not linea:
            continue
        if linea.startswith("carriles:"):
            carriles = [c.strip() for c in linea[len("carriles:"):].split("|")]
            continue
        partes = [p.strip() for p in linea.split("|")]
        if " > " in partes[0]:
            origen, destino = [p.strip() for p in partes[0].split(" > ")]
            flujos.append(Flujo(origen, destino, partes[1] if len(partes) > 1 else ""))
        else:
            if len(partes) != 4 or partes[1] not in TIPOS:
                raise ValueError("Línea no válida en {}: {}".format(caso, linea))
            nodos.append(Nodo(*partes))
    return DiagramaActividad(caso, tuple(carriles), tuple(nodos), tuple(flujos))


TEXTOS = {}

TEXTOS["Registrar Cliente"] = """
carriles: Visitante | Aplicación cliente | Servidor Cóndor
i | inicio | Visitante | Inicio
a1 | actividad | Visitante | Elegir «Registrarse»
a2 | actividad | Aplicación cliente | Mostrar el formulario de registro
a3 | actividad | Visitante | Completar los datos y presionar «Registrarme»
d0 | decision | Visitante | ¿Presiona «Cancelar»?
a4 | actividad | Aplicación cliente | Validar los datos del formulario
d1 | decision | Aplicación cliente | ¿Los datos son válidos?
a4e | actividad | Aplicación cliente | Indicar el campo con error («Cédula no válida», «Correo o usuario no válido», «Ingrese una clave de 8 a 128 caracteres» o «Las claves no coinciden»)
a5 | actividad | Aplicación cliente | Enviar registrarCliente
a6 | actividad | Servidor Cóndor | Validar cédula, nombres, correo, usuario y clave
d2 | decision | Servidor Cóndor | ¿El servidor acepta los datos?
a6e | actividad | Servidor Cóndor | Devolver ERROR con el mensaje del dato rechazado
a7 | actividad | Servidor Cóndor | Derivar la clave con PBKDF2 y guardar el usuario CLIENTE
d3 | decision | Servidor Cóndor | ¿La cédula, el correo o el usuario ya existen?
a7e | actividad | Servidor Cóndor | Devolver ERROR «La cédula, el correo o el usuario ya existe»
a8 | actividad | Servidor Cóndor | Devolver OK «Cliente registrado»
a9 | actividad | Aplicación cliente | Abrir el inicio de sesión con el usuario escrito
a9e | actividad | Aplicación cliente | Mostrar el error y conservar los datos
f0 | fin | Aplicación cliente | Fin: registro cancelado
f1 | fin | Aplicación cliente | Fin: cliente registrado
i > a1
a1 > a2
a2 > a3
a3 > d0
d0 > f0 | Sí
d0 > a4 | No
a4 > d1
d1 > a4e | No
a4e > a3
d1 > a5 | Sí
a5 > a6
a6 > d2
d2 > a6e | No
a6e > a9e
a9e > a3
d2 > a7 | Sí
a7 > d3
d3 > a7e | Sí
a7e > a9e
d3 > a8 | No
a8 > a9
a9 > f1
"""

TEXTOS["Iniciar Sesión"] = """
carriles: Cliente | Empleado | Aplicación cliente | Servidor Cóndor
i | inicio | Cliente | Inicio
a1 | actividad | Cliente | Elegir «Iniciar sesión»
a2 | actividad | Aplicación cliente | Mostrar los campos «Usuario» y «Clave»
a3 | actividad | Cliente | Ingresar las credenciales y presionar «Ingresar»
d1 | decision | Aplicación cliente | ¿Ambos campos tienen datos?
a3e | actividad | Aplicación cliente | Mostrar «Ingrese el usuario» o «Ingrese la clave»
a4 | actividad | Aplicación cliente | Enviar login(usuario, clave)
a5 | actividad | Servidor Cóndor | Comparar la clave con PBKDF2
d2 | decision | Servidor Cóndor | ¿El usuario existe y la clave coincide?
a5e | actividad | Servidor Cóndor | Devolver ERROR «Usuario o clave incorrectos»
a5f | actividad | Aplicación cliente | Mostrar el mensaje y borrar la clave
a6 | actividad | Servidor Cóndor | Generar el token de 15 minutos y devolver OK «Sesión iniciada»
a7 | actividad | Aplicación cliente | Guardar el token de la sesión
d3 | decision | Aplicación cliente | ¿El tipo de usuario es CLIENTE?
a8 | actividad | Cliente | Ver el menú del cliente
a9 | actividad | Empleado | Ver el menú del empleado
d4 | decision | Aplicación cliente | ¿Elige «Cerrar sesión»?
a10 | actividad | Aplicación cliente | Enviar logout(token)
a11 | actividad | Servidor Cóndor | Eliminar el token y responder OK «Sesión cerrada»
a12 | actividad | Aplicación cliente | Borrar la sesión y la reserva
f1 | fin | Aplicación cliente | Fin: sesión iniciada
f2 | fin | Aplicación cliente | Fin: sesión cerrada
i > a1
a1 > a2
a2 > a3
a3 > d1
d1 > a3e | No
a3e > a3
d1 > a4 | Sí
a4 > a5
a5 > d2
d2 > a5e | No
a5e > a5f
a5f > a3
d2 > a6 | Sí
a6 > a7
a7 > d3
d3 > a8 | Sí
d3 > a9 | No, es EMPLEADO
a8 > d4
a9 > d4
d4 > f1 | No
d4 > a10 | Sí
a10 > a11
a11 > a12
a12 > f2
"""

TEXTOS["Buscar Vuelos"] = """
carriles: Visitante | Aplicación cliente | Servidor Cóndor
i | inicio | Visitante | Inicio
a1 | actividad | Visitante | Elegir «Buscar vuelos»
a2 | actividad | Aplicación cliente | Listar las ciudades y mostrar el formulario
a3 | actividad | Visitante | Elegir origen, destino y fecha y presionar «Buscar»
d1 | decision | Aplicación cliente | ¿Ciudades elegidas y distintas, y fecha válida?
a3e | actividad | Aplicación cliente | Mostrar «Seleccione las ciudades de origen y destino», «Ingrese una fecha de viaje válida» o «La ciudad de origen y destino deben ser distintas»
a4 | actividad | Aplicación cliente | Enviar buscarVuelosPorFecha
d2 | decision | Servidor Cóndor | ¿Los códigos y la fecha son válidos?
a4e | actividad | Servidor Cóndor | Devolver ERROR «Código de ciudad no válido», «Código de ciudad no registrado», «La fecha de viaje no puede ser pasada» o «Ingrese la fecha en formato AAAA-MM-DD»
a4f | actividad | Aplicación cliente | Mostrar el mensaje del servidor
a5 | actividad | Servidor Cóndor | Consultar los vuelos del día por valor
d3 | decision | Servidor Cóndor | ¿Hay vuelos disponibles?
a5e | actividad | Aplicación cliente | Mostrar «Vuelo no Disponible»
a6 | actividad | Aplicación cliente | Obtener el vuelo de mayor valor
a7 | actividad | Aplicación cliente | Mostrar el vuelo destacado y los demás vuelos
d4 | decision | Visitante | ¿Presiona «Ver ruta por carretera»?
a8 | actividad | Aplicación cliente | Abrir Consultar Rutas entre Ciudades
f1 | fin | Aplicación cliente | Fin: resultados mostrados
f2 | fin | Aplicación cliente | Fin: sin vuelos disponibles
f3 | fin | Aplicación cliente | Fin: ruta por carretera solicitada
i > a1
a1 > a2
a2 > a3
a3 > d1
d1 > a3e | No
a3e > a3
d1 > a4 | Sí
a4 > d2
d2 > a4e | No
a4e > a4f
a4f > a3
d2 > a5 | Sí
a5 > d3
d3 > a5e | No
a5e > f2
d3 > a6 | Sí
a6 > a7
a7 > d4
d4 > a8 | Sí
a8 > f3
d4 > f1 | No
"""

TEXTOS["Mostrar Vuelo de Mayor Valor"] = """
carriles: Visitante | Aplicación cliente | Servidor Cóndor
i | inicio | Aplicación cliente | Inicio
a1 | actividad | Aplicación cliente | Enviar obtenerVueloMayorValor(origen, destino, fecha)
a2 | actividad | Servidor Cóndor | Consultar los vuelos por valor y hora de salida
d1 | decision | Servidor Cóndor | ¿La lista de vuelos está vacía?
a2e | actividad | Servidor Cóndor | Devolver ERROR «Vuelo no Disponible»
a2f | actividad | Aplicación cliente | Mostrar el mensaje y permitir cambiar la búsqueda
a3 | actividad | Servidor Cóndor | Devolver el primer vuelo de la lista
a4 | actividad | Aplicación cliente | Mostrar la tarjeta del vuelo destacado
d2 | decision | Visitante | ¿Presiona «Reservar»?
a5 | actividad | Aplicación cliente | Iniciar Comprar Boleto
f1 | fin | Aplicación cliente | Fin: vuelo destacado mostrado
f2 | fin | Aplicación cliente | Fin: sin vuelo de mayor valor
f3 | fin | Aplicación cliente | Fin: reserva iniciada
i > a1
a1 > a2
a2 > d1
d1 > a2e | Sí
a2e > a2f
a2f > f2
d1 > a3 | No
a3 > a4
a4 > d2
d2 > a5 | Sí
a5 > f3
d2 > f1 | No
"""

TEXTOS["Seleccionar Asiento"] = """
carriles: Cliente | Aplicación cliente | Servidor Cóndor
i | inicio | Aplicación cliente | Inicio
a1 | actividad | Aplicación cliente | Enviar listarAsientos(idVuelo)
d1 | decision | Servidor Cóndor | ¿El vuelo existe y tiene asientos?
a1e | actividad | Servidor Cóndor | Devolver ERROR «Vuelo no Disponible»
a1f | actividad | Aplicación cliente | Volver a los resultados
a2 | actividad | Servidor Cóndor | Devolver los asientos por fila y letra
a3 | actividad | Aplicación cliente | Dibujar el mapa del avión
a4 | actividad | Cliente | Elegir un asiento libre
d3 | decision | Aplicación cliente | ¿El asiento existe y está libre?
a4e | actividad | Aplicación cliente | Indicar el código no válido y pedirlo otra vez
a5 | actividad | Aplicación cliente | Resaltar y guardar el asiento en la reserva
a6 | actividad | Cliente | Presionar «Continuar»
d2 | decision | Aplicación cliente | ¿Eligió un asiento?
a6e | actividad | Aplicación cliente | Mostrar «Seleccione un asiento disponible»
a7 | actividad | Aplicación cliente | Pasar a la forma de pago
f1 | fin | Aplicación cliente | Fin: asiento elegido
f2 | fin | Aplicación cliente | Fin: vuelo no disponible
i > a1
a1 > d1
d1 > a1e | No
a1e > a1f
a1f > f2
d1 > a2 | Sí
a2 > a3
a3 > a4
a4 > d3
d3 > a4e | No
a4e > a4
d3 > a5 | Sí
a5 > a6
a6 > d2
d2 > a6e | No
a6e > a4
d2 > a7 | Sí
a7 > f1
"""

TEXTOS["Comprar Boleto"] = """
carriles: Cliente | Aplicación cliente | Servidor Cóndor | Servicio de tipos de cambio
i | inicio | Cliente | Inicio
d0 | decision | Aplicación cliente | ¿El visitante inició sesión?
a0 | actividad | Aplicación cliente | Pedir iniciar sesión o registrarse
a1 | actividad | Cliente | Revisar la reserva
a2 | actividad | Aplicación cliente | Mostrar el resumen con «Contado» y «Crédito»
a3 | actividad | Cliente | Elegir la forma de pago y la moneda de referencia
d1 | decision | Aplicación cliente | ¿Eligió crédito?
a3c | actividad | Aplicación cliente | Pedir el plazo y mostrar la tabla de amortización
a4 | actividad | Cliente | Presionar «Comprar»
d2 | decision | Aplicación cliente | ¿Eligió la forma de pago?
a4e | actividad | Aplicación cliente | Mostrar «Seleccione la forma de pago»
a5 | actividad | Aplicación cliente | Generar la clave de idempotencia y enviar comprarBoleto
a6 | actividad | Servidor Cóndor | Validar token, asiento, forma de pago, clave y moneda
d3 | decision | Servidor Cóndor | ¿Los datos y el token son válidos?
a6e | actividad | Servidor Cóndor | Devolver ERROR «Sesión inválida o vencida», «No tiene permiso para esta operación», «Forma de pago no válida» o «El plazo debe ser de 3 a 18 meses»
d4 | decision | Servidor Cóndor | ¿La clave ya tiene una compra con los mismos datos?
a6r | actividad | Servidor Cóndor | Devolver la factura ya creada
d5 | decision | Servidor Cóndor | ¿La moneda de referencia no es USD?
a7 | actividad | Servicio de tipos de cambio | Responder la tasa del dólar
d6 | decision | Servidor Cóndor | ¿Frankfurter respondió?
a7e | actividad | Servidor Cóndor | Devolver ERROR «No se pudo consultar la tasa de cambio»
a8 | actividad | Servidor Cóndor | Bloquear cliente, vuelo y asiento
d7 | decision | Servidor Cóndor | ¿El vuelo está programado y el asiento libre?
a8e | actividad | Servidor Cóndor | Deshacer y devolver ERROR «Asiento ocupado», «Asiento no válido para este vuelo» o «Vuelo no Disponible»
a8f | actividad | Aplicación cliente | Volver al mapa de asientos actualizado
a9 | actividad | Servidor Cóndor | Registrar el boleto con QR y la factura
d8 | decision | Servidor Cóndor | ¿La forma de pago es crédito?
a10 | actividad | Servidor Cóndor | Registrar el crédito y sus cuotas
a11 | actividad | Servidor Cóndor | Confirmar la transacción y devolver la factura
a12 | actividad | Aplicación cliente | Borrar la reserva y mostrar la factura
a13 | actividad | Aplicación cliente | Mostrar el mensaje del servidor
f1 | fin | Aplicación cliente | Fin: compra realizada
f2 | fin | Aplicación cliente | Fin: compra rechazada
f3 | fin | Aplicación cliente | Fin: factura devuelta por reintento
i > d0
d0 > a0 | No
a0 > a1
d0 > a1 | Sí
a1 > a2
a2 > a3
a3 > d1
d1 > a3c | Sí
a3c > a4
d1 > a4 | No, contado
a4 > d2
d2 > a4e | No
a4e > a3
d2 > a5 | Sí
a5 > a6
a6 > d3
d3 > a6e | No
a6e > a13
a13 > f2
d3 > d4 | Sí
d4 > a6r | Sí
a6r > f3
d4 > d5 | No
d5 > a7 | Sí
a7 > d6
d6 > a7e | No
a7e > a13
d6 > a8 | Sí
d5 > a8 | No, es USD
a8 > d7
d7 > a8e | No
a8e > a8f
a8f > f2
d7 > a9 | Sí
a9 > d8
d8 > a10 | Sí
a10 > a11
d8 > a11 | No, contado
a11 > a12
a12 > f1
"""

TEXTOS["Generar Tabla de Amortización"] = """
carriles: Cliente | Aplicación cliente | Servidor Cóndor
i | inicio | Cliente | Inicio
a1 | actividad | Cliente | Elegir un plazo de 3 a 18 meses
a2 | actividad | Aplicación cliente | Enviar simularAmortizacion(importe, plazoMeses)
d1 | decision | Servidor Cóndor | ¿El importe es mayor que cero?
a2e | actividad | Servidor Cóndor | Devolver ERROR «Importe no válido»
d2 | decision | Servidor Cóndor | ¿El plazo está entre 3 y 18 meses?
a2f | actividad | Servidor Cóndor | Devolver ERROR «El plazo debe ser de 3 a 18 meses»
a3 | actividad | Servidor Cóndor | Calcular la cuota fija al 16,5 % anual
a4 | actividad | Servidor Cóndor | Calcular interés, capital y saldo de cada mes
a5 | actividad | Servidor Cóndor | Devolver OK con la lista de cuotas
a6 | actividad | Aplicación cliente | Mostrar la tabla con sus totales
a6e | actividad | Aplicación cliente | Mostrar el mensaje del servidor
d3 | decision | Cliente | ¿Confirma la compra a crédito?
a7 | actividad | Servidor Cóndor | Recalcular la tabla sobre el total de la factura
a8 | actividad | Servidor Cóndor | Registrar el crédito y sus cuotas
a9 | actividad | Aplicación cliente | Enviar consultarAmortizacion(token, idCredito)
d4 | decision | Servidor Cóndor | ¿El crédito pertenece al cliente del token?
a9e | actividad | Servidor Cóndor | Devolver ERROR «Crédito no disponible»
a10 | actividad | Servidor Cóndor | Devolver la tabla guardada
f1 | fin | Aplicación cliente | Fin: tabla simulada
f2 | fin | Aplicación cliente | Fin: tabla registrada y consultada
f3 | fin | Aplicación cliente | Fin: solicitud rechazada
i > a1
a1 > a2
a2 > d1
d1 > a2e | No
a2e > a6e
a6e > f3
d1 > d2 | Sí
d2 > a2f | No
a2f > a6e
d2 > a3 | Sí
a3 > a4
a4 > a5
a5 > a6
a6 > d3
d3 > f1 | No
d3 > a7 | Sí
a7 > a8
a8 > a9
a9 > d4
d4 > a9e | No
a9e > a6e
d4 > a10 | Sí
a10 > f2
"""

TEXTOS["Generar y Consultar Factura"] = """
carriles: Cliente | Aplicación cliente | Servidor Cóndor
i | inicio | Servidor Cóndor | Inicio
a1 | actividad | Servidor Cóndor | Armar la factura de la compra
d1 | decision | Servidor Cóndor | ¿La compra fue a crédito?
a1c | actividad | Servidor Cóndor | Agregar el plazo, la cuota y la tabla de amortización
a1d | actividad | Servidor Cóndor | Agregar el código QR y la moneda de referencia
a2 | actividad | Aplicación cliente | Mostrar la factura con el código QR
d2 | decision | Cliente | ¿Presiona «Imprimir» o «Compartir»?
a3 | actividad | Aplicación cliente | Imprimir o compartir la factura
a4 | actividad | Cliente | Elegir «Mis compras»
a5 | actividad | Aplicación cliente | Enviar listarMisCompras(token)
a6 | actividad | Servidor Cóndor | Validar el token y devolver las facturas del cliente
d5 | decision | Servidor Cóndor | ¿El token es válido?
a6s | actividad | Servidor Cóndor | Devolver ERROR «Sesión inválida o vencida»
a6t | actividad | Aplicación cliente | Pedir iniciar sesión otra vez
d3 | decision | Aplicación cliente | ¿El cliente tiene compras?
a6e | actividad | Aplicación cliente | Mostrar «Aún no tiene compras»
a7 | actividad | Cliente | Elegir una compra
a8 | actividad | Aplicación cliente | Enviar consultarFactura(token, numeroFactura)
d4 | decision | Servidor Cóndor | ¿La factura existe y es del cliente?
a8e | actividad | Servidor Cóndor | Devolver ERROR «Factura no disponible»
a8f | actividad | Aplicación cliente | Mostrar el mensaje del servidor
a9 | actividad | Servidor Cóndor | Cargar las cuotas y el QR y devolver la factura
f1 | fin | Aplicación cliente | Fin: factura mostrada
f2 | fin | Aplicación cliente | Fin: sin compras
f3 | fin | Aplicación cliente | Fin: factura no disponible
f4 | fin | Aplicación cliente | Fin: sesión vencida
i > a1
a1 > d1
d1 > a1c | Sí
a1c > a1d
d1 > a1d | No, contado
a1d > a2
a2 > d2
d2 > a3 | Sí
a3 > f1
d2 > a4 | No, consulta el historial
a4 > a5
a5 > a6
a6 > d5
d5 > a6s | No
a6s > a6t
a6t > f4
d5 > d3 | Sí
d3 > a6e | No
a6e > f2
d3 > a7 | Sí
a7 > a8
a8 > d4
d4 > a8e | No
a8e > a8f
a8f > f3
d4 > a9 | Sí
a9 > a2
"""

TEXTOS["Verificar Boleto"] = """
carriles: Visitante | Aplicación cliente | Servidor Cóndor
i | inicio | Visitante | Inicio
a1 | actividad | Visitante | Elegir «Verificar boleto»
d1 | decision | Aplicación cliente | ¿Hay cámara y permiso para usarla?
a2 | actividad | Aplicación cliente | Mostrar la vista de la cámara
a2c | actividad | Aplicación cliente | Mostrar el campo del código
a3 | actividad | Visitante | Leer el código QR o escribirlo y presionar «Verificar»
d2 | decision | Aplicación cliente | ¿Hay un código para verificar?
a3e | actividad | Aplicación cliente | Mostrar «Ingrese el código QR del boleto»
a4 | actividad | Aplicación cliente | Enviar consultarBoleto(codigoQr)
d3 | decision | Servidor Cóndor | ¿El texto tiene el formato del código QR del boleto?
a4e | actividad | Servidor Cóndor | Devolver ERROR «Código QR no válido»
d4 | decision | Servidor Cóndor | ¿Existe un boleto con ese código?
a5e | actividad | Servidor Cóndor | Devolver ERROR «Boleto no registrado»
a5 | actividad | Servidor Cóndor | Devolver los datos del boleto
a6 | actividad | Aplicación cliente | Mostrar «Boleto válido» con los datos
a6e | actividad | Aplicación cliente | Mostrar el mensaje en rojo
f1 | fin | Aplicación cliente | Fin: boleto válido
f2 | fin | Aplicación cliente | Fin: boleto no válido
i > a1
a1 > d1
d1 > a2 | Sí
d1 > a2c | No
a2 > a3
a2c > a3
a3 > d2
d2 > a3e | No
a3e > a3
d2 > a4 | Sí
a4 > d3
d3 > a4e | No
a4e > a6e
d3 > d4 | Sí
d4 > a5e | No
a5e > a6e
d4 > a5 | Sí
a5 > a6
a6 > f1
a6e > f2
"""

TEXTOS["Consultar Rutas entre Ciudades"] = """
carriles: Visitante | Aplicación cliente | Servicio de mapas y rutas
i | inicio | Visitante | Inicio
a1 | actividad | Visitante | Elegir «Rutas entre ciudades»
a2 | actividad | Aplicación cliente | Mostrar las listas «Desde» y «Hasta»
a3 | actividad | Visitante | Elegir las ciudades y presionar «Calcular ruta»
d1 | decision | Aplicación cliente | ¿Son dos ciudades distintas?
a3e | actividad | Aplicación cliente | Mostrar «Seleccione dos ciudades distintas»
a4 | actividad | Aplicación cliente | Calcular la ruta por carretera
a5 | actividad | Servicio de mapas y rutas | Responder hasta tres rutas
d2 | decision | Aplicación cliente | ¿OSRM respondió con rutas en 10 segundos?
a5e | actividad | Aplicación cliente | Mostrar «No se pudo calcular la ruta»
a6 | actividad | Aplicación cliente | Mostrar las alternativas con «Más corta» y «Más rápida»
d3 | decision | Aplicación cliente | ¿El cliente tiene mapa (web o móvil)?
a7 | actividad | Aplicación cliente | Dibujar las rutas y la línea del vuelo
a8 | actividad | Visitante | Elegir otra alternativa
a9 | actividad | Aplicación cliente | Resaltar la alternativa elegida
f1 | fin | Aplicación cliente | Fin: rutas mostradas
f2 | fin | Aplicación cliente | Fin: ruta no disponible
i > a1
a1 > a2
a2 > a3
a3 > d1
d1 > a3e | No
a3e > a3
d1 > a4 | Sí
a4 > a5
a5 > d2
d2 > a5e | No
a5e > f2
d2 > a6 | Sí
a6 > d3
d3 > a7 | Sí
a7 > a8
a8 > a9
a9 > f1
d3 > f1 | No, consola o escritorio
"""

TEXTOS["Localizar Oficinas y Aeropuertos"] = """
carriles: Visitante | Aplicación cliente | Servidor Cóndor | Servicio de mapas y rutas
i | inicio | Visitante | Inicio
a1 | actividad | Visitante | Elegir «Oficinas»
a2 | actividad | Aplicación cliente | Enviar listarOficinasActivas()
a3 | actividad | Servidor Cóndor | Devolver las oficinas y aeropuertos activos
d1 | decision | Aplicación cliente | ¿Hay oficinas activas?
a3e | actividad | Aplicación cliente | Mostrar «No hay oficinas disponibles»
a4 | actividad | Aplicación cliente | Mostrar el mapa y la lista de oficinas
a5 | actividad | Visitante | Escribir un nombre o una ciudad en el filtro
a6 | actividad | Aplicación cliente | Filtrar la lista y los marcadores
d2 | decision | Visitante | ¿Presiona «Usar mi ubicación» o marca un punto?
d3 | decision | Aplicación cliente | ¿Hay ubicación válida?
a7 | actividad | Aplicación cliente | Ordenar las oficinas por cercanía
a7e | actividad | Aplicación cliente | Mostrar el aviso y ordenar por nombre
a8 | actividad | Visitante | Elegir una oficina y presionar «Cómo llegar»
a9 | actividad | Aplicación cliente | Calcular la ruta hasta la oficina
a9s | actividad | Servicio de mapas y rutas | Responder la ruta por carretera
d4 | decision | Aplicación cliente | ¿OSRM calculó la ruta?
a9e | actividad | Aplicación cliente | Mostrar «No se pudo calcular la ruta»
a10 | actividad | Aplicación cliente | Dibujar la ruta con su distancia y duración
f1 | fin | Aplicación cliente | Fin: ruta a la oficina mostrada
f2 | fin | Aplicación cliente | Fin: sin oficinas
f3 | fin | Aplicación cliente | Fin: lista de oficinas mostrada
i > a1
a1 > a2
a2 > a3
a3 > d1
d1 > a3e | No
a3e > f2
d1 > a4 | Sí
a4 > a5
a5 > a6
a6 > d2
d2 > f3 | No
d2 > d3 | Sí
d3 > a7 | Sí
d3 > a7e | No
a7e > f3
a7 > a8
a8 > a9
a9 > a9s
a9s > d4
d4 > a9e | No
a9e > f3
d4 > a10 | Sí
a10 > f1
"""

TEXTOS["Gestionar Oficinas"] = """
carriles: Empleado | Aplicación cliente | Servidor Cóndor
i | inicio | Empleado | Inicio
a1 | actividad | Empleado | Elegir «Administrar oficinas»
a2 | actividad | Aplicación cliente | Enviar listarOficinas(token)
a3 | actividad | Servidor Cóndor | Validar el token como EMPLEADO
d1 | decision | Servidor Cóndor | ¿El token es válido y de un empleado?
a3e | actividad | Servidor Cóndor | Devolver ERROR «Sesión inválida o vencida» o «No tiene permiso para esta operación»
a4 | actividad | Servidor Cóndor | Devolver todas las oficinas
a5 | actividad | Aplicación cliente | Mostrar la tabla de oficinas
d2 | decision | Empleado | ¿Qué operación elige?
a6 | actividad | Empleado | Completar la oficina nueva y presionar «Guardar»
a7 | actividad | Empleado | Modificar la oficina y presionar «Guardar»
a8 | actividad | Empleado | Presionar «Desactivar» o «Activar» y confirmar
d4 | decision | Empleado | ¿Cancela la operación?
a9 | actividad | Aplicación cliente | Enviar la operación con el token
a10 | actividad | Servidor Cóndor | Validar los datos de la oficina
d3 | decision | Servidor Cóndor | ¿Los datos y la oficina son válidos?
a10e | actividad | Servidor Cóndor | Devolver ERROR «Ingrese los datos de la oficina», «Tipo de oficina no válido», «Coordenadas no válidas», «Estado de oficina no válido», «Código de ciudad no registrado» u «Oficina no registrada»
a11 | actividad | Servidor Cóndor | Guardar la oficina y devolver OK
a12 | actividad | Aplicación cliente | Mostrar el mensaje y actualizar la tabla
a12e | actividad | Aplicación cliente | Mostrar el mensaje del servidor
a13 | actividad | Aplicación cliente | Cerrar el formulario sin enviar nada
f1 | fin | Aplicación cliente | Fin: oficina guardada
f2 | fin | Aplicación cliente | Fin: operación rechazada
f3 | fin | Aplicación cliente | Fin: operación cancelada
i > a1
a1 > a2
a2 > a3
a3 > d1
d1 > a3e | No
a3e > a12e
a12e > f2
d1 > a4 | Sí
a4 > a5
a5 > d2
d2 > a6 | Registrar
d2 > a7 | Actualizar
d2 > a8 | Cambiar estado
a6 > d4
a7 > d4
a8 > d4
d4 > a13 | Sí
a13 > f3
d4 > a9 | No
a9 > a10
a10 > d3
d3 > a10e | No
a10e > a12e
d3 > a11 | Sí
a11 > a12
a12 > f1
"""

TEXTOS["Convertir Moneda"] = """
carriles: Cliente | Aplicación cliente | Servidor Cóndor | Servicio de tipos de cambio
i | inicio | Cliente | Inicio
a1 | actividad | Cliente | Elegir «Convertir moneda»
a2 | actividad | Aplicación cliente | Listar las monedas y mostrar «Importe en USD» y «Moneda destino»
a3 | actividad | Cliente | Escribir el importe, elegir la moneda y presionar «Convertir»
d1 | decision | Aplicación cliente | ¿El importe y la moneda son válidos?
a3e | actividad | Aplicación cliente | Mostrar «Ingrese un importe válido en USD» o «Seleccione una moneda válida»
a4 | actividad | Aplicación cliente | Enviar convertirMonto(token, importe, monedaDestino)
a5 | actividad | Servidor Cóndor | Validar el token, el importe y la moneda
d2 | decision | Servidor Cóndor | ¿El token, el importe y la moneda son válidos?
a5e | actividad | Servidor Cóndor | Devolver ERROR «Sesión inválida o vencida», «Importe no válido» o «Moneda no disponible»
d3 | decision | Servidor Cóndor | ¿La moneda destino es USD?
a6 | actividad | Servidor Cóndor | Usar la tasa 1
a7 | actividad | Servicio de tipos de cambio | Responder la tasa del dólar
d4 | decision | Servidor Cóndor | ¿Hay tasa disponible?
a7e | actividad | Servidor Cóndor | Devolver ERROR «No se pudo consultar la tasa de cambio»
a8 | actividad | Servidor Cóndor | Calcular el importe convertido y devolver OK
a9 | actividad | Aplicación cliente | Mostrar «<importe> USD = <convertido> <moneda>» y la tasa
a9e | actividad | Aplicación cliente | Mostrar el mensaje del servidor
f1 | fin | Aplicación cliente | Fin: monto convertido
f2 | fin | Aplicación cliente | Fin: conversión rechazada
i > a1
a1 > a2
a2 > a3
a3 > d1
d1 > a3e | No
a3e > a3
d1 > a4 | Sí
a4 > a5
a5 > d2
d2 > a5e | No
a5e > a9e
a9e > f2
d2 > d3 | Sí
d3 > a6 | Sí
a6 > a8
d3 > a7 | No
a7 > d4
d4 > a7e | No
a7e > a9e
d4 > a8 | Sí
a8 > a9
a9 > f1
"""

TEXTOS["Validar Token"] = """
carriles: Aplicación cliente | Servidor Cóndor
i | inicio | Servidor Cóndor | Inicio
a1 | actividad | Servidor Cóndor | Recibir el token de la operación
a2 | actividad | Servidor Cóndor | Buscar el token en las sesiones
d1 | decision | Servidor Cóndor | ¿El token existe y no venció?
a2e | actividad | Servidor Cóndor | Eliminar el token y devolver ERROR «Sesión inválida o vencida»
a2f | actividad | Aplicación cliente | Borrar la sesión y mostrar el inicio de sesión
a3 | actividad | Servidor Cóndor | Renovar el vencimiento por 15 minutos
d2 | decision | Servidor Cóndor | ¿La operación exige otro tipo de usuario?
a3e | actividad | Servidor Cóndor | Devolver ERROR «No tiene permiso para esta operación»
a4 | actividad | Servidor Cóndor | Continuar con el usuario del token
f1 | fin | Servidor Cóndor | Fin: token válido
f2 | fin | Aplicación cliente | Fin: sesión inválida o vencida
f3 | fin | Servidor Cóndor | Fin: sin permiso
i > a1
a1 > a2
a2 > d1
d1 > a2e | No
a2e > a2f
a2f > f2
d1 > a3 | Sí
a3 > d2
d2 > a3e | Sí
a3e > f3
d2 > a4 | No
a4 > f1
"""

TEXTOS["Consultar Tipo de Cambio"] = """
carriles: Servidor Cóndor | Servicio de tipos de cambio
i | inicio | Servidor Cóndor | Inicio
a1 | actividad | Servidor Cóndor | Recibir la moneda destino
d0 | decision | Servidor Cóndor | ¿La moneda está en la lista admitida?
a1e | actividad | Servidor Cóndor | Devolver ERROR «Moneda no disponible»
d1 | decision | Servidor Cóndor | ¿La moneda es USD?
a1u | actividad | Servidor Cóndor | Devolver la tasa 1
d2 | decision | Servidor Cóndor | ¿La caché tiene una tasa vigente?
a2 | actividad | Servidor Cóndor | Devolver la tasa de la caché
a3 | actividad | Servidor Cóndor | Consultar Frankfurter con espera de 5 segundos
a4 | actividad | Servicio de tipos de cambio | Responder la tasa (rate)
d3 | decision | Servidor Cóndor | ¿Respondió con código 200 en 5 segundos?
a4e | actividad | Servidor Cóndor | Devolver ERROR «No se pudo consultar la tasa de cambio»
a5 | actividad | Servidor Cóndor | Leer la tasa con 10 decimales
d4 | decision | Servidor Cóndor | ¿La tasa es mayor que cero y razonable?
a5e | actividad | Servidor Cóndor | Devolver ERROR «Tasa de cambio no válida»
a6 | actividad | Servidor Cóndor | Guardar la tasa en caché por 60 minutos
f1 | fin | Servidor Cóndor | Fin: tasa devuelta
f2 | fin | Servidor Cóndor | Fin: tasa no disponible
i > a1
a1 > d0
d0 > a1e | No
a1e > f2
d0 > d1 | Sí
d1 > a1u | Sí
a1u > f1
d1 > d2 | No
d2 > a2 | Sí
a2 > f1
d2 > a3 | No
a3 > a4
a4 > d3
d3 > a4e | No
a4e > f2
d3 > a5 | Sí
a5 > d4
d4 > a5e | No
a5e > f2
d4 > a6 | Sí
a6 > f1
"""

TEXTOS["Calcular Ruta por Carretera"] = """
carriles: Aplicación cliente | Servicio de mapas y rutas
i | inicio | Aplicación cliente | Inicio
a1 | actividad | Aplicación cliente | Recibir los dos puntos
d1 | decision | Aplicación cliente | ¿Las coordenadas son válidas?
a1e | actividad | Aplicación cliente | Mostrar «Ingrese coordenadas válidas»
a2 | actividad | Aplicación cliente | Consultar OSRM con espera de 10 segundos
a3 | actividad | Servicio de mapas y rutas | Responder hasta tres rutas
d2 | decision | Aplicación cliente | ¿OSRM respondió Ok con al menos una ruta?
a3e | actividad | Aplicación cliente | Mostrar «No se pudo calcular la ruta»
a4 | actividad | Aplicación cliente | Convertir la distancia y la duración
a5 | actividad | Aplicación cliente | Marcar «Más corta» y «Más rápida»
a6 | actividad | Aplicación cliente | Entregar las alternativas a la pantalla
f1 | fin | Aplicación cliente | Fin: rutas calculadas
f2 | fin | Aplicación cliente | Fin: coordenadas no válidas
f3 | fin | Aplicación cliente | Fin: ruta no disponible
i > a1
a1 > d1
d1 > a1e | No
a1e > f2
d1 > a2 | Sí
a2 > a3
a3 > d2
d2 > a3e | No
a3e > f3
d2 > a4 | Sí
a4 > a5
a5 > a6
a6 > f1
"""

TEXTOS["Generar Respuesta Estructurada"] = """
carriles: Aplicación cliente | Servidor Cóndor
i | inicio | Servidor Cóndor | Inicio
a1 | actividad | Servidor Cóndor | Crear la respuesta OK «Operación realizada correctamente»
a2 | actividad | Servidor Cóndor | Ejecutar el controlador y llenar los datos
d1 | decision | Servidor Cóndor | ¿El controlador detectó una regla incumplida?
a2e | actividad | Servidor Cóndor | Cambiar a ERROR con el mensaje de la regla
d2 | decision | Servidor Cóndor | ¿Ocurrió un error técnico o una interrupción?
a2f | actividad | Servidor Cóndor | Registrar el log y usar «Servicio no disponible, intente más tarde»
a3 | actividad | Servidor Cóndor | Devolver la respuesta SOAP
a4 | actividad | Aplicación cliente | Revisar el estado de la respuesta
d3 | decision | Aplicación cliente | ¿El estado es OK?
a5 | actividad | Aplicación cliente | Usar los datos de la respuesta
a5e | actividad | Aplicación cliente | Mostrar el mensaje de la respuesta
f1 | fin | Aplicación cliente | Fin: datos usados
f2 | fin | Aplicación cliente | Fin: mensaje de error mostrado
i > a1
a1 > a2
a2 > d1
d1 > a2e | Sí
d1 > d2 | No
d2 > a2f | Sí
d2 > a3 | No
a2e > a3
a2f > a3
a3 > a4
a4 > d3
d3 > a5 | Sí
a5 > f1
d3 > a5e | No
a5e > f2
"""

TEXTOS["Gestionar Carrito"] = """
carriles: Cliente | Aplicación cliente | Servidor Cóndor
i | inicio | Cliente | Inicio
a1 | actividad | Cliente | Presionar «Continuar» con los vuelos elegidos
a2 | actividad | Aplicación cliente | Enviar crearCarrito(token)
a3 | actividad | Servidor Cóndor | Validar el token y bloquear al cliente
a3v | actividad | Servidor Cóndor | Vencer los carritos vencidos
d1 | decision | Servidor Cóndor | ¿Tiene un carrito abierto y vigente?
a3a | actividad | Servidor Cóndor | Devolver el carrito vigente
a3n | actividad | Servidor Cóndor | Crear un carrito ABIERTO
a4 | actividad | Aplicación cliente | Enviar agregarTramo(token, idCarrito, idVuelo)
d2 | decision | Servidor Cóndor | ¿El vuelo cumple las reglas del carrito?
a4e | actividad | Servidor Cóndor | Devolver ERROR «El carrito admite hasta 4 vuelos», «El vuelo ya está en el carrito», «Los vuelos deben estar en orden de fecha» o «Vuelo no Disponible»
a4f | actividad | Aplicación cliente | Mostrar el mensaje del servidor
a5 | actividad | Servidor Cóndor | Agregar el tramo
d6 | decision | Servidor Cóndor | ¿Cambió el tipo de algún pasajero?
a5p | actividad | Servidor Cóndor | Borrar pasajeros y asientos con el aviso «Registre los pasajeros otra vez porque cambió la fecha del primer vuelo»
a5d | actividad | Servidor Cóndor | Devolver el carrito actualizado
d3 | decision | Cliente | ¿Qué acción elige?
a6 | actividad | Aplicación cliente | Enviar quitarTramo(token, idCarrito, idVuelo)
d7 | decision | Servidor Cóndor | ¿El vuelo está en el carrito?
a6e | actividad | Servidor Cóndor | Devolver ERROR «El vuelo no está en el carrito»
a6s | actividad | Servidor Cóndor | Quitar el tramo y liberar sus asientos
a7 | actividad | Aplicación cliente | Enviar consultarCarrito(token, idCarrito)
d4 | decision | Servidor Cóndor | ¿La reserva venció?
a7v | actividad | Servidor Cóndor | Liberar los asientos y responder «Su reserva venció y los asientos fueron liberados»
a7o | actividad | Aplicación cliente | Mostrar «Tu reserva vence en mm:ss»
a8 | actividad | Aplicación cliente | Enviar cancelarCarrito(token, idCarrito)
d5 | decision | Servidor Cóndor | ¿El carrito está abierto?
a8e | actividad | Servidor Cóndor | Devolver ERROR «Carrito no disponible»
a8c | actividad | Servidor Cóndor | Borrar las retenciones y cancelar el carrito
f1 | fin | Aplicación cliente | Fin: carrito listo para registrar pasajeros
f3 | fin | Aplicación cliente | Fin: reserva vencida
f4 | fin | Aplicación cliente | Fin: carrito consultado
f5 | fin | Aplicación cliente | Fin: carrito cancelado
f6 | fin | Aplicación cliente | Fin: operación rechazada
i > a1
a1 > a2
a2 > a3
a3 > a3v
a3v > d1
d1 > a3a | Sí
a3a > a4
d1 > a3n | No
a3n > a4
a4 > d2
d2 > a4e | No
a4e > a4f
a4f > f6
d2 > a5 | Sí
a5 > d6
d6 > a5p | Sí
a5p > a5d
d6 > a5d | No
a5d > d3
d3 > f1 | Continuar
d3 > a4 | Agregar otro vuelo
d3 > a6 | Quitar un vuelo
a6 > d7
d7 > a6e | No
a6e > a4f
d7 > a6s | Sí
a6s > d6
d3 > a7 | Consultar la reserva
a7 > d4
d4 > a7v | Sí
a7v > f3
d4 > a7o | No
a7o > f4
d3 > a8 | Cancelar la reserva
a8 > d5
d5 > a8e | No
a8e > a4f
d5 > a8c | Sí
a8c > f5
"""

TEXTOS["Registrar Pasajeros"] = """
carriles: Cliente | Aplicación cliente | Servidor Cóndor
i | inicio | Cliente | Inicio
a1 | actividad | Aplicación cliente | Mostrar una tarjeta por pasajero con «Yo también viajo»
a2 | actividad | Cliente | Completar los pasajeros y el adulto de cada infante
a3 | actividad | Aplicación cliente | Validar la cédula y el pasaporte
d1 | decision | Aplicación cliente | ¿Los datos son válidos y hay un adulto?
a3e | actividad | Aplicación cliente | Marcar el campo con error
a4 | actividad | Aplicación cliente | Enviar registrarPasajeros(token, idCarrito, pasajeros)
a5 | actividad | Servidor Cóndor | Validar el token y obtener el carrito abierto
d2 | decision | Servidor Cóndor | ¿El carrito está disponible y tiene vuelos?
a5e | actividad | Servidor Cóndor | Devolver ERROR «Carrito no disponible», «Su reserva venció y los asientos fueron liberados» o «Agregue un vuelo al carrito»
a6 | actividad | Servidor Cóndor | Calcular el tipo con la fecha del primer vuelo
d3 | decision | Servidor Cóndor | ¿Cumple la cantidad de pasajeros y titulares?
a6e | actividad | Servidor Cóndor | Devolver ERROR «Debe viajar al menos un adulto», «El carrito admite hasta 9 pasajeros» o «Solo un pasajero puede ser el titular»
d4 | decision | Servidor Cóndor | ¿Los documentos y los infantes son válidos?
a6f | actividad | Servidor Cóndor | Devolver ERROR «Cédula no válida», «Pasaporte no válido», «El documento ya está en el carrito» o «Cada infante debe viajar con un adulto distinto»
a7 | actividad | Servidor Cóndor | Guardar los pasajeros y devolver el carrito
a8 | actividad | Aplicación cliente | Guardar el borrador y abrir Asientos
a8e | actividad | Aplicación cliente | Mostrar el mensaje del servidor
f1 | fin | Aplicación cliente | Fin: pasajeros registrados
f2 | fin | Aplicación cliente | Fin: registro rechazado
i > a1
a1 > a2
a2 > a3
a3 > d1
d1 > a3e | No
a3e > a2
d1 > a4 | Sí
a4 > a5
a5 > d2
d2 > a5e | No
a5e > a8e
a8e > f2
d2 > a6 | Sí
a6 > d3
d3 > a6e | No
a6e > a8e
d3 > d4 | Sí
d4 > a6f | No
a6f > a8e
d4 > a7 | Sí
a7 > a8
a8 > f1
"""

TEXTOS["Sugerir Asientos"] = """
carriles: Cliente | Aplicación cliente | Servidor Cóndor
i | inicio | Cliente | Inicio
a1 | actividad | Cliente | Pedir la sugerencia de asientos
a2 | actividad | Aplicación cliente | Enviar sugerirAsientos(token, idCarrito, idVuelo, incluirPreferente)
a3 | actividad | Servidor Cóndor | Validar el token y obtener el carrito abierto
d1 | decision | Servidor Cóndor | ¿El vuelo está en el carrito?
a3e | actividad | Servidor Cóndor | Devolver ERROR «El vuelo no está en el carrito»
d0 | decision | Servidor Cóndor | ¿Hay asientos libres para todos?
a3f | actividad | Servidor Cóndor | Devolver ERROR «No hay asientos suficientes en este vuelo»
a4 | actividad | Servidor Cóndor | Descartar la salida de emergencia y la clase preferente no pedida
d2 | decision | Servidor Cóndor | ¿Hay un bloque contiguo en una fila?
a5 | actividad | Servidor Cóndor | Buscar un bloque en dos o tres filas
d3 | decision | Servidor Cóndor | ¿Hay un bloque en filas seguidas?
a6 | actividad | Servidor Cóndor | Elegir la mejor ubicación con el aviso «No hay N asientos juntos; le sugerimos la mejor ubicación disponible»
a8 | actividad | Servidor Cóndor | Devolver un asiento por pasajero
a9 | actividad | Aplicación cliente | Mostrar los asientos sugeridos en el mapa
a9e | actividad | Aplicación cliente | Mostrar el mensaje del servidor
f1 | fin | Aplicación cliente | Fin: asientos sugeridos
f2 | fin | Aplicación cliente | Fin: sugerencia rechazada
i > a1
a1 > a2
a2 > a3
a3 > d1
d1 > a3e | No
a3e > a9e
a9e > f2
d1 > d0 | Sí
d0 > a3f | No
a3f > a9e
d0 > a4 | Sí
a4 > d2
d2 > a8 | Sí
d2 > a5 | No
a5 > d3
d3 > a8 | Sí
d3 > a6 | No
a6 > a8
a8 > a9
a9 > f1
"""

TEXTOS["Retener Asientos"] = """
carriles: Cliente | Aplicación cliente | Servidor Cóndor
i | inicio | Aplicación cliente | Inicio
a1 | actividad | Aplicación cliente | Enviar listarAsientosCarrito y dibujar el mapa
a2 | actividad | Cliente | Tocar un pasajero y un asiento libre
a3 | actividad | Aplicación cliente | Marcar el asiento al instante
d1 | decision | Aplicación cliente | ¿Cada pasajero con asiento tiene uno?
a4 | actividad | Aplicación cliente | Enviar asignarAsientos(token, idCarrito, idVuelo, asignaciones)
a5 | actividad | Servidor Cóndor | Bloquear el carrito y los asientos
d2 | decision | Servidor Cóndor | ¿La reserva y las asignaciones son válidas?
a5e | actividad | Servidor Cóndor | Devolver ERROR «Su reserva venció y los asientos fueron liberados», «Asigne un asiento a cada pasajero», «Asiento no válido para este vuelo» o «Un niño o un adulto con infante no puede ir en la salida de emergencia»
d3 | decision | Servidor Cóndor | ¿Otro carrito retiene algún asiento?
a6e | actividad | Servidor Cóndor | Devolver ERROR «Asiento ocupado: <código>»
a6r | actividad | Aplicación cliente | Revertir la selección y mostrar el mensaje
a7 | actividad | Servidor Cóndor | Retener los asientos por 10 minutos
a8 | actividad | Aplicación cliente | Mostrar «Tu reserva vence en mm:ss»
d4 | decision | Cliente | ¿Presiona «Extender» en los últimos tres minutos?
a9 | actividad | Aplicación cliente | Enviar extenderRetencion(token, idCarrito)
d5 | decision | Servidor Cóndor | ¿La reserva se puede extender?
a9e | actividad | Servidor Cóndor | Devolver ERROR «La reserva ya fue extendida» o «Asigne un asiento a cada pasajero»
a9f | actividad | Aplicación cliente | Mostrar el mensaje del servidor
a10 | actividad | Servidor Cóndor | Extender la retención 10 minutos
f1 | fin | Aplicación cliente | Fin: asientos retenidos
f2 | fin | Aplicación cliente | Fin: asiento rechazado
f3 | fin | Aplicación cliente | Fin: reserva extendida
f4 | fin | Aplicación cliente | Fin: extensión rechazada
i > a1
a1 > a2
a2 > a3
a3 > d1
d1 > a2 | No, faltan pasajeros
d1 > a4 | Sí
a4 > a5
a5 > d2
d2 > a5e | No
a5e > a6r
d2 > d3 | Sí
d3 > a6e | Sí
a6e > a6r
a6r > f2
d3 > a7 | No
a7 > a8
a8 > d4
d4 > f1 | No
d4 > a9 | Sí
a9 > d5
d5 > a9e | No
a9e > a9f
a9f > f4
d5 > a10 | Sí
a10 > f3
"""

TEXTOS["Pagar Carrito"] = """
carriles: Cliente | Aplicación cliente | Servidor Cóndor | Servicio de tipos de cambio
i | inicio | Aplicación cliente | Inicio
a1 | actividad | Aplicación cliente | Mostrar el desglose por pasajero y tramo con IVA
a2 | actividad | Cliente | Elegir la forma de pago y confirmar el pago
a3 | actividad | Aplicación cliente | Generar la clave de idempotencia y enviar pagarCarrito
a4 | actividad | Servidor Cóndor | Validar el token, la forma de pago y el plazo
d1 | decision | Servidor Cóndor | ¿La forma de pago y el plazo son válidos?
a4e | actividad | Servidor Cóndor | Devolver ERROR «Forma de pago no válida» o «El plazo debe ser de 3 a 18 meses»
d3 | decision | Servidor Cóndor | ¿La moneda de referencia no es USD?
a5 | actividad | Servicio de tipos de cambio | Responder la tasa del dólar
d4 | decision | Servidor Cóndor | ¿Hay tasa disponible?
a5e | actividad | Servidor Cóndor | Devolver ERROR «No se pudo consultar la tasa de cambio»
a6 | actividad | Servidor Cóndor | Abrir la transacción y bloquear al cliente
d2 | decision | Servidor Cóndor | ¿La clave ya tiene una compra?
d2b | decision | Servidor Cóndor | ¿Es de este carrito y con los mismos datos?
a4r | actividad | Servidor Cóndor | Devolver la factura ya creada
a4o | actividad | Servidor Cóndor | Devolver ERROR «Ya se realizó en otra compra»
d5 | decision | Servidor Cóndor | ¿Vuelos, pasajeros, reserva y asientos están listos?
a6e | actividad | Servidor Cóndor | Deshacer y devolver ERROR «Agregue un vuelo al carrito», «Registre los pasajeros del carrito», «Su reserva venció y los asientos fueron liberados», «Asigne un asiento a cada pasajero» o «Vuelo no Disponible»
a7 | actividad | Servidor Cóndor | Emitir la compra con PNR, boletos y factura
d6 | decision | Servidor Cóndor | ¿La forma de pago es crédito?
a8 | actividad | Servidor Cóndor | Registrar el crédito sobre el total con IVA
a9 | actividad | Servidor Cóndor | Marcar el carrito PAGADO y devolver la factura
a10 | actividad | Aplicación cliente | Mostrar la factura con el PNR y los pases
a10e | actividad | Aplicación cliente | Mostrar el mensaje del servidor
f1 | fin | Aplicación cliente | Fin: carrito pagado
f2 | fin | Aplicación cliente | Fin: pago rechazado
f3 | fin | Aplicación cliente | Fin: factura devuelta por reintento
i > a1
a1 > a2
a2 > a3
a3 > a4
a4 > d1
d1 > a4e | No
a4e > a10e
a10e > f2
d1 > d3 | Sí
d3 > a5 | Sí
a5 > d4
d4 > a5e | No
a5e > a10e
d4 > a6 | Sí
d3 > a6 | No, es USD
a6 > d2
d2 > d2b | Sí
d2b > a4r | Sí
a4r > f3
d2b > a4o | No
a4o > a10e
d2 > d5 | No
d5 > a6e | No
a6e > a10e
d5 > a7 | Sí
a7 > d6
d6 > a8 | Sí
a8 > a9
d6 > a9 | No, contado
a9 > a10
a10 > f1
"""

TEXTOS["Consultar Compra por PNR"] = """
carriles: Cliente | Aplicación cliente | Servidor Cóndor
i | inicio | Cliente | Inicio
a1 | actividad | Cliente | Escribir el código de reserva (PNR)
a2 | actividad | Aplicación cliente | Enviar consultarCompra(token, pnr)
a3 | actividad | Servidor Cóndor | Validar el token como CLIENTE
d1 | decision | Servidor Cóndor | ¿El token es válido?
a3e | actividad | Servidor Cóndor | Devolver ERROR «Sesión inválida o vencida»
d2 | decision | Servidor Cóndor | ¿El código de reserva es válido?
a4e | actividad | Servidor Cóndor | Devolver ERROR «Código de reserva no válido»
d3 | decision | Servidor Cóndor | ¿La compra existe y es del cliente?
a5e | actividad | Servidor Cóndor | Devolver ERROR «Reserva no registrada»
a6 | actividad | Servidor Cóndor | Devolver la factura con sus pases
a7 | actividad | Aplicación cliente | Mostrar la factura con el PNR y los pases
a7e | actividad | Aplicación cliente | Mostrar el mensaje del servidor
f1 | fin | Aplicación cliente | Fin: compra consultada
f2 | fin | Aplicación cliente | Fin: consulta rechazada
i > a1
a1 > a2
a2 > a3
a3 > d1
d1 > a3e | No
a3e > a7e
a7e > f2
d1 > d2 | Sí
d2 > a4e | No
a4e > a7e
d2 > d3 | Sí
d3 > a5e | No
a5e > a7e
d3 > a6 | Sí
a6 > a7
a7 > f1
"""

TEXTOS["Mis viajes"] = """
carriles: Cliente | Aplicación cliente | Servidor Cóndor
i | inicio | Cliente | Inicio
a1 | actividad | Cliente | Elegir «Mis viajes»
a2 | actividad | Aplicación cliente | Enviar listarMisCompras(token)
a3 | actividad | Servidor Cóndor | Validar el token como CLIENTE
d1 | decision | Servidor Cóndor | ¿El token es válido?
a3e | actividad | Servidor Cóndor | Devolver ERROR «Sesión inválida o vencida»
a4 | actividad | Servidor Cóndor | Devolver las compras del cliente
d2 | decision | Aplicación cliente | ¿El cliente tiene compras?
a4e | actividad | Aplicación cliente | Mostrar «Aún no tiene compras»
a5 | actividad | Aplicación cliente | Agrupar por PNR en próximas y pasadas
a6 | actividad | Cliente | Elegir una compra
a7 | actividad | Aplicación cliente | Enviar consultarFactura(token, numeroFactura)
d3 | decision | Servidor Cóndor | ¿La factura existe y es del cliente?
a7e | actividad | Servidor Cóndor | Devolver ERROR «Factura no disponible»
a8 | actividad | Servidor Cóndor | Devolver la factura con sus pases
a9 | actividad | Aplicación cliente | Mostrar la factura con el PNR y los pases
a9e | actividad | Aplicación cliente | Mostrar el mensaje del servidor
f1 | fin | Aplicación cliente | Fin: viaje consultado
f2 | fin | Aplicación cliente | Fin: sin compras
f3 | fin | Aplicación cliente | Fin: consulta rechazada
i > a1
a1 > a2
a2 > a3
a3 > d1
d1 > a3e | No
a3e > a9e
a9e > f3
d1 > a4 | Sí
a4 > d2
d2 > a4e | No
a4e > f2
d2 > a5 | Sí
a5 > a6
a6 > a7
a7 > d3
d3 > a7e | No
a7e > a9e
d3 > a8 | Sí
a8 > a9
a9 > f1
"""

DIAGRAMAS = [leer(caso, texto) for caso, texto in TEXTOS.items()]


def diagrama(caso):
    for d in DIAGRAMAS:
        if d.caso == caso:
            return d
    raise KeyError(caso)
