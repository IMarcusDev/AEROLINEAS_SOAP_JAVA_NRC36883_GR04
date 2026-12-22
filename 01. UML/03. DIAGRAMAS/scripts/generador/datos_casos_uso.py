# revisado y aprobado por Marcos Escobar
"""Datos de los casos de uso de Viajecitos SA - Aerolíneas Cóndor.

Fuentes:
- Los 17 casos, sus identificadores, sus RQF y las líneas «Casos de uso incluidos/extendidos»
  salen de `01. UML/02. ECUD/ECUD_JAVA_SOAP_AEROLINEAS_ESCOBAR.docx`.
- Los actores y la relación actor-caso salen del ERS (tabla 21 y apartado 8.2.3).
- Los 7 casos del carrito salen de CLAUDE.md («Cambios para la documentación») y del código
  del servidor (`CarritoWebService`, `CarritoController` y `CompraWebService`).

Las relaciones se escriben con el sentido UML de la flecha:
- include: origen = caso base, destino = caso incluido.
- extend: origen = caso que extiende, destino = caso base.
"""

from dataclasses import dataclass


@dataclass(frozen=True)
class Actor:
    nombre: str
    identificador: str
    externo: bool = False
    descripcion: str = ""


@dataclass(frozen=True)
class CasoUso:
    nombre: str
    identificador: str = ""  # ECUD1 a ECUD17; vacío en los casos del carrito y en los secundarios
    rqf: str = ""
    grupo: str = "ECUD"  # ECUD, CARRITO o SECUNDARIO
    ver_en: str = ""  # solo SECUNDARIO: caso en cuyo diagrama individual aparece
    descripcion: str = ""


@dataclass(frozen=True)
class Relacion:
    tipo: str  # include o extend
    origen: str
    destino: str
    fuente: str  # de dónde sale la relación (ECUDn, ERS, código o CLAUDE.md)


@dataclass(frozen=True)
class Asociacion:
    actor: str
    caso: str
    fuente: str


ACTORES = [
    Actor("Visitante", "ACT-001", descripcion="Usa los cuatro clientes sin iniciar sesión."),
    Actor("Cliente", "ACT-002", descripcion="Visitante registrado que inició sesión."),
    Actor("Empleado", "ACT-003", descripcion="Administra las oficinas desde la web."),
    Actor("Servicio de mapas y rutas", "ACT-004", externo=True, descripcion="OSRM y OpenStreetMap."),
    Actor("Servicio de tipos de cambio", "ACT-005", externo=True, descripcion="Frankfurter."),
]

# Cliente es una especialización de Visitante (ERS, ACT-002).
GENERALIZACIONES = [("Cliente", "Visitante")]

CASOS_ECUD = [
    CasoUso("Registrar Cliente", "ECUD1", "RQF-001"),
    CasoUso("Iniciar Sesión", "ECUD2", "RQF-002"),
    CasoUso("Buscar Vuelos", "ECUD3", "RQF-003"),
    CasoUso("Mostrar Vuelo de Mayor Valor", "ECUD4", "RQF-004"),
    CasoUso("Seleccionar Asiento", "ECUD5", "RQF-005"),
    CasoUso("Comprar Boleto", "ECUD6", "RQF-006"),
    CasoUso("Generar Tabla de Amortización", "ECUD7", "RQF-007"),
    CasoUso("Generar y Consultar Factura", "ECUD8", "RQF-008"),
    CasoUso("Verificar Boleto", "ECUD9", "RQF-009"),
    CasoUso("Consultar Rutas entre Ciudades", "ECUD10", "RQF-010"),
    CasoUso("Localizar Oficinas y Aeropuertos", "ECUD11", "RQF-011"),
    CasoUso("Gestionar Oficinas", "ECUD12", "RQF-012"),
    CasoUso("Convertir Moneda", "ECUD13", "RQF-013"),
    CasoUso("Validar Token", "ECUD14", "RQF-014"),
    CasoUso("Consultar Tipo de Cambio", "ECUD15", "RQF-015"),
    CasoUso("Calcular Ruta por Carretera", "ECUD16", "RQF-016"),
    CasoUso("Generar Respuesta Estructurada", "ECUD17", "RQF-017"),
]

CASOS_CARRITO = [
    CasoUso("Gestionar Carrito", grupo="CARRITO",
            descripcion="crearCarrito, agregarTramo, quitarTramo, consultarCarrito, cancelarCarrito"),
    CasoUso("Registrar Pasajeros", grupo="CARRITO", descripcion="registrarPasajeros"),
    CasoUso("Sugerir Asientos", grupo="CARRITO", descripcion="sugerirAsientos"),
    CasoUso("Retener Asientos", grupo="CARRITO",
            descripcion="listarAsientosCarrito, asignarAsientos, extenderRetencion"),
    CasoUso("Pagar Carrito", grupo="CARRITO", descripcion="pagarCarrito"),
    CasoUso("Consultar Compra por PNR", grupo="CARRITO", descripcion="CompraWebService.consultarCompra"),
    CasoUso("Mis viajes", grupo="CARRITO", descripcion="CompraWebService.listarMisCompras"),
]

# Casos que el ECUD nombra en «Casos de uso extendidos» (o el ERS en el nivel 1) pero que no
# son uno de los 24. Solo aparecen en el diagrama individual del caso indicado en ver_en.
CASOS_SECUNDARIOS = [
    CasoUso("Cerrar Sesión", grupo="SECUNDARIO", ver_en="Iniciar Sesión"),
    CasoUso("Leer QR con la cámara", grupo="SECUNDARIO", ver_en="Verificar Boleto"),
    CasoUso("Ordenar por cercanía", grupo="SECUNDARIO", ver_en="Localizar Oficinas y Aeropuertos"),
    CasoUso("Listar Oficinas", grupo="SECUNDARIO", ver_en="Gestionar Oficinas"),
    CasoUso("Registrar Oficina", grupo="SECUNDARIO", ver_en="Gestionar Oficinas"),
    CasoUso("Actualizar Oficina", grupo="SECUNDARIO", ver_en="Gestionar Oficinas"),
    CasoUso("Cambiar Estado de Oficina", grupo="SECUNDARIO", ver_en="Gestionar Oficinas"),
]

# Nombre con que el ECUD llama a un caso que hoy tiene otro nombre.
ALIAS_ECUD = {"Mis viajes": "Listar Mis Compras"}

GRE = "Generar Respuesta Estructurada"
VT = "Validar Token"

RELACIONES = [
    # ECUD1 a ECUD17, en el orden de las líneas «Casos de uso incluidos/extendidos».
    Relacion("include", "Registrar Cliente", GRE, "ECUD1"),
    Relacion("include", "Iniciar Sesión", GRE, "ECUD2"),
    Relacion("extend", "Cerrar Sesión", "Iniciar Sesión", "ECUD2"),
    Relacion("include", "Buscar Vuelos", "Mostrar Vuelo de Mayor Valor", "ECUD3"),
    Relacion("include", "Buscar Vuelos", GRE, "ECUD3"),
    Relacion("extend", "Consultar Rutas entre Ciudades", "Buscar Vuelos", "ECUD3"),
    Relacion("include", "Mostrar Vuelo de Mayor Valor", GRE, "ECUD4"),
    Relacion("include", "Seleccionar Asiento", GRE, "ECUD5"),
    Relacion("include", "Comprar Boleto", "Seleccionar Asiento", "ECUD6"),
    Relacion("include", "Comprar Boleto", VT, "ECUD6"),
    Relacion("include", "Comprar Boleto", "Consultar Tipo de Cambio", "ECUD6"),
    Relacion("include", "Comprar Boleto", "Generar y Consultar Factura", "ECUD6"),
    Relacion("include", "Comprar Boleto", GRE, "ECUD6"),
    Relacion("extend", "Generar Tabla de Amortización", "Comprar Boleto", "ECUD6"),
    Relacion("include", "Generar Tabla de Amortización", GRE, "ECUD7"),
    Relacion("include", "Generar Tabla de Amortización", VT, "ECUD7"),
    Relacion("include", "Generar y Consultar Factura", VT, "ECUD8"),
    Relacion("include", "Generar y Consultar Factura", GRE, "ECUD8"),
    Relacion("extend", "Mis viajes", "Generar y Consultar Factura", "ECUD8"),
    Relacion("include", "Verificar Boleto", GRE, "ECUD9"),
    Relacion("extend", "Leer QR con la cámara", "Verificar Boleto", "ECUD9"),
    Relacion("include", "Consultar Rutas entre Ciudades", "Calcular Ruta por Carretera", "ECUD10"),
    Relacion("include", "Consultar Rutas entre Ciudades", GRE, "ECUD10"),
    Relacion("include", "Localizar Oficinas y Aeropuertos", GRE, "ECUD11"),
    Relacion("extend", "Ordenar por cercanía", "Localizar Oficinas y Aeropuertos", "ECUD11"),
    Relacion("extend", "Calcular Ruta por Carretera", "Localizar Oficinas y Aeropuertos", "ECUD11"),
    Relacion("include", "Gestionar Oficinas", VT, "ECUD12"),
    Relacion("include", "Gestionar Oficinas", GRE, "ECUD12"),
    Relacion("include", "Gestionar Oficinas", "Listar Oficinas", "ERS"),
    Relacion("extend", "Registrar Oficina", "Listar Oficinas", "ECUD12"),
    Relacion("extend", "Actualizar Oficina", "Listar Oficinas", "ECUD12"),
    Relacion("extend", "Cambiar Estado de Oficina", "Listar Oficinas", "ECUD12"),
    Relacion("include", "Convertir Moneda", VT, "ECUD13"),
    Relacion("include", "Convertir Moneda", "Consultar Tipo de Cambio", "ECUD13"),
    Relacion("include", "Convertir Moneda", GRE, "ECUD13"),
    Relacion("include", VT, GRE, "ECUD14"),
    # Carrito: cada operación valida el token de CLIENTE y responde con estado, mensaje y datos.
    Relacion("include", "Gestionar Carrito", VT, "código"),
    Relacion("include", "Gestionar Carrito", GRE, "código"),
    Relacion("include", "Registrar Pasajeros", "Gestionar Carrito", "CLAUDE.md"),
    Relacion("include", "Registrar Pasajeros", VT, "código"),
    Relacion("include", "Registrar Pasajeros", GRE, "código"),
    Relacion("include", "Retener Asientos", VT, "código"),
    Relacion("include", "Retener Asientos", GRE, "código"),
    Relacion("extend", "Sugerir Asientos", "Retener Asientos", "CLAUDE.md"),
    Relacion("include", "Sugerir Asientos", VT, "código"),
    Relacion("include", "Sugerir Asientos", GRE, "código"),
    Relacion("include", "Pagar Carrito", "Registrar Pasajeros", "código"),
    Relacion("include", "Pagar Carrito", "Retener Asientos", "código"),
    Relacion("include", "Pagar Carrito", VT, "código"),
    Relacion("include", "Pagar Carrito", "Consultar Tipo de Cambio", "código"),
    Relacion("include", "Pagar Carrito", "Generar y Consultar Factura", "código"),
    Relacion("include", "Pagar Carrito", GRE, "código"),
    Relacion("extend", "Generar Tabla de Amortización", "Pagar Carrito", "código"),
    Relacion("include", "Consultar Compra por PNR", VT, "código"),
    Relacion("include", "Consultar Compra por PNR", GRE, "código"),
    Relacion("extend", "Consultar Compra por PNR", "Generar y Consultar Factura", "CLAUDE.md"),
    Relacion("include", "Mis viajes", VT, "código"),
    Relacion("include", "Mis viajes", GRE, "código"),
]

ASOCIACIONES = [
    # ERS, tabla 21 y nivel 0. Los actores externos solo se unen a los casos que los consumen.
    Asociacion("Visitante", "Registrar Cliente", "ERS"),
    Asociacion("Cliente", "Iniciar Sesión", "ERS"),
    Asociacion("Empleado", "Iniciar Sesión", "ERS"),
    Asociacion("Visitante", "Buscar Vuelos", "ERS"),
    Asociacion("Cliente", "Seleccionar Asiento", "ERS"),
    Asociacion("Cliente", "Comprar Boleto", "ERS"),
    Asociacion("Cliente", "Generar Tabla de Amortización", "ERS"),
    Asociacion("Cliente", "Generar y Consultar Factura", "ERS"),
    Asociacion("Visitante", "Verificar Boleto", "ERS"),
    Asociacion("Visitante", "Consultar Rutas entre Ciudades", "ERS"),
    Asociacion("Visitante", "Localizar Oficinas y Aeropuertos", "ERS"),
    Asociacion("Empleado", "Gestionar Oficinas", "ERS"),
    Asociacion("Cliente", "Convertir Moneda", "ERS"),
    Asociacion("Servicio de tipos de cambio", "Consultar Tipo de Cambio", "ERS"),
    Asociacion("Servicio de mapas y rutas", "Calcular Ruta por Carretera", "ERS"),
    Asociacion("Cliente", "Gestionar Carrito", "código"),
    Asociacion("Cliente", "Registrar Pasajeros", "código"),
    Asociacion("Cliente", "Sugerir Asientos", "código"),
    Asociacion("Cliente", "Retener Asientos", "código"),
    Asociacion("Cliente", "Pagar Carrito", "código"),
    Asociacion("Cliente", "Consultar Compra por PNR", "código"),
    Asociacion("Cliente", "Mis viajes", "código"),
]

# revisado y aprobado por Marcos Escobar
# Explosiones de nivel 1 del ERS (ilustraciones 2 y 3). El diagrama individual de estos casos
# se dibuja igual que en el ERS en lugar de con el vecindario de RELACIONES.
EXPLOSIONES_ERS = {
    "Comprar Boleto": {
        "actores": ["Cliente", "Servicio de tipos de cambio"],
        "casos": ["Reservar Vuelo", "Elegir Forma de Pago", VT, "Generar y Consultar Factura",
                  "Consultar Tipo de Cambio", "Seleccionar Asiento", "Generar Tabla de Amortización"],
        "asociaciones": [
            Asociacion("Cliente", "Reservar Vuelo", "ERS"),
            Asociacion("Servicio de tipos de cambio", "Consultar Tipo de Cambio", "ERS"),
        ],
        "relaciones": [
            Relacion("include", "Reservar Vuelo", "Elegir Forma de Pago", "ERS"),
            Relacion("include", "Reservar Vuelo", VT, "ERS"),
            Relacion("include", "Reservar Vuelo", "Generar y Consultar Factura", "ERS"),
            Relacion("include", "Reservar Vuelo", "Consultar Tipo de Cambio", "ERS"),
            Relacion("include", "Reservar Vuelo", "Seleccionar Asiento", "ERS"),
            Relacion("extend", "Generar Tabla de Amortización", "Elegir Forma de Pago", "ERS"),
        ],
    },
    "Gestionar Oficinas": {
        "actores": ["Empleado"],
        "casos": ["Listar Oficinas", VT, "Cambiar Estado de Oficina", "Actualizar Oficina",
                  "Registrar Oficina"],
        "asociaciones": [Asociacion("Empleado", "Listar Oficinas", "ERS")],
        "relaciones": [
            Relacion("include", "Listar Oficinas", VT, "ERS"),
            Relacion("extend", "Cambiar Estado de Oficina", "Listar Oficinas", "ERS"),
            Relacion("extend", "Actualizar Oficina", "Listar Oficinas", "ERS"),
            Relacion("extend", "Registrar Oficina", "Listar Oficinas", "ERS"),
        ],
    },
}


def casos_principales():
    """Los 24 casos del diagrama general: 17 del ECUD y 7 del carrito."""
    return CASOS_ECUD + CASOS_CARRITO


def todos_los_casos():
    return CASOS_ECUD + CASOS_CARRITO + CASOS_SECUNDARIOS


def caso(nombre):
    for c in todos_los_casos():
        if c.nombre == nombre:
            return c
    raise KeyError(nombre)


def actor(nombre):
    for a in ACTORES:
        if a.nombre == nombre:
            return a
    raise KeyError(nombre)
