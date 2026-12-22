# revisado y aprobado por Marcos Escobar
"""Datos del diagrama de arquitectura de aplicaciones (EAM) y de su respaldo en OOM.

Las áreas y los nodos de infraestructura salen de CLAUDE.md (clientes de Viajecitos SA, Payara,
MariaDB local o MySQL en RDS, Frankfurter y OSRM). Lo demás se deduce del código con
datos_clases.py: los 7 servicios SOAP son las clases de `ws` con @WebService, los componentes son
las clases de cada capa del servidor y los enlaces internos salen de las referencias entre clases.
"""

import re
from dataclasses import dataclass

import datos_clases

AREA_VIAJECITOS = "VIAJECITOS SA (clientes; solo se comunican con Cóndor por SOAP)"
AREA_CONDOR = "AEROLÍNEAS CÓNDOR"
AREA_EXTERNOS = "SERVICIOS EXTERNOS (Internet)"


@dataclass
class Area:
    clave: str
    nombre: str
    padre: str = ""
    comentario: str = ""


@dataclass
class Elemento:
    clave: str
    tipo: str          # aplicacion, servicio, componente o formulario
    nombre: str
    area: str
    comentario: str = ""
    interno: bool = False   # parte interna del servidor (no va al respaldo OOM)


@dataclass
class Enlace:
    origen: str
    destino: str
    nombre: str


# Áreas: (clave, nombre, padre, comentario)
AREAS = [
    Area("a:viajecitos", AREA_VIAJECITOS, "", "Cuatro clientes MVC que consumen los servicios SOAP de Cóndor."),
    Area("a:movil", "Dispositivo móvil (Android)", "a:viajecitos"),
    Area("a:pc", "PC del usuario (consola, escritorio y navegador)", "a:viajecitos"),
    Area("a:servidor_web", "Servidor web de Viajecitos (Payara)", "a:viajecitos"),
    Area("a:condor", AREA_CONDOR, "", "Servidor SOAP y base de datos CONDOR."),
    Area("a:contrato", "CONTRATO DEL SERVICIO (SOAP 1.1 sobre HTTP, 7 WSDL en /WS_CONDOR_JAVA_SOAP/)", "a:condor"),
    Area("a:payara", "SERVIDOR DE APLICACIONES (Payara 7, Jakarta EE, Metro) - WS_CONDOR_JAVA_SOAP", "a:condor"),
    Area("a:ws", "Capa de exposición «ws»", "a:payara"),
    Area("a:controladores", "Capa de control «controladores»", "a:payara"),
    Area("a:servicios", "Capa de servicios «servicios»", "a:payara"),
    Area("a:modelos", "Capa de modelo «modelos»", "a:payara"),
    Area("a:config", "Configuración «config»", "a:payara"),
    Area("a:bd", "SERVIDOR DE BASE DE DATOS (MariaDB 11.4 local o MySQL 8.4 en AWS RDS)", "a:condor"),
    Area("a:externos", AREA_EXTERNOS, "", "Servicios públicos que se consultan por HTTPS."),
]

AREA_DE_CLIENTE = {"mov": "a:movil", "con": "a:pc", "esc": "a:pc", "web": "a:servidor_web"}
CAPAS_SERVIDOR = {"controladores": "a:controladores", "servicios": "a:servicios",
                  "modelos.repositorios": "a:modelos", "config": "a:config"}

SERVIDOR = "e:servidor"
BD = "e:bd"
FRANKFURTER = "e:frankfurter"
OSRM = "e:osrm"
NAVEGADOR = "e:navegador"
DATOS_DTO = "e:datos_dto"


def _sin_importaciones(texto):
    return "\n".join(l for l in texto.split("\n") if not re.match(r"^\s*(import|package)\b", l))


def _menciona(texto, nombre):
    return re.search(r"\b{}\b".format(re.escape(nombre)), texto) is not None


def _texto_modulo(modulo):
    return "\n".join(t.original for t in modulo.todos.values())


def servicios_soap():
    """Clases de `ws` del servidor con @WebService, en orden."""
    srv = datos_clases.servidor()
    return [t for t in srv.tipos_de("ws") if "WebService" in t.anotaciones]


def _proyecto(modulo):
    return modulo.raiz.parents[5].name


def construir():
    """(areas, elementos, enlaces) del diagrama de arquitectura."""
    srv = datos_clases.servidor()
    clientes = datos_clases.clientes()
    servicios = servicios_soap()
    elementos = []
    enlaces = []

    # Viajecitos SA
    for m in clientes:
        elementos.append(Elemento("e:cliente_" + m.clave, "aplicacion", "Cliente " + m.nombre, AREA_DE_CLIENTE[m.clave],
                                  m.comentario + " Proyecto " + _proyecto(m) + "."))
    elementos.append(Elemento(NAVEGADOR, "formulario", "Navegador web", "a:pc", "Abre las páginas JSP del cliente web."))
    enlaces.append(Enlace(NAVEGADOR, "e:cliente_web", "HTTP"))

    # Contrato: los 7 servicios SOAP, y los clientes que los usan.
    for t in servicios:
        ops = [o.nombre for o in t.operaciones]
        elementos.append(Elemento("s:" + t.nombre, "servicio", "Servicio SOAP " + t.nombre, "a:contrato",
                                  "{} operaciones: {}.".format(len(ops), ", ".join(ops))))
    for m in clientes:
        texto = _texto_modulo(m)
        for t in servicios:
            if _menciona(texto, t.nombre):
                enlaces.append(Enlace("e:cliente_" + m.clave, "s:" + t.nombre, "SOAP"))

    # Servidor de aplicaciones: la aplicación, la capa ws (formularios) y los componentes por capa.
    elementos.append(Elemento(SERVIDOR, "aplicacion", "WS_CONDOR_JAVA_SOAP", "a:payara",
                              datos_clases.SERVIDOR.comentario))
    for t in servicios:
        elementos.append(Elemento("f:" + t.nombre, "formulario", t.nombre, "a:ws",
                                  "Clase " + t.clave + " del servidor.", interno=True))
        enlaces.append(Enlace("s:" + t.nombre, "f:" + t.nombre, "WSDL"))
    componentes = {}
    for paquete, area in CAPAS_SERVIDOR.items():
        for t in srv.tipos_de(paquete):
            if any(p.endswith("Exception") for p in t.padres):
                continue
            componentes[t.nombre] = t
            elementos.append(Elemento("k:" + t.nombre, "componente", t.nombre, area,
                                      "Clase " + t.clave + " del servidor.", interno=True))
    modelos = [t for t in srv.tipos.values() if t.paquete in ("modelos.data", "modelos.dto")]
    elementos.append(Elemento(DATOS_DTO, "componente", "Datos y DTO ({} clases)".format(len(modelos)), "a:modelos",
                              "Paquetes modelos.data y modelos.dto: " + ", ".join(sorted(t.nombre for t in modelos)) + ".",
                              interno=True))

    # Interfaces del modelo -> la clase que las implementa (por ejemplo CarritoRepository -> CarritoImplRepository).
    implementa = {}
    for e in datos_clases.enlaces(srv):
        if e.tipo == "realizacion":
            implementa[srv.tipos[e.destino].nombre] = srv.tipos[e.origen].nombre

    def usos(t, propio):
        texto = _sin_importaciones(t.texto)
        destinos = []
        for nombre in list(componentes) + list(implementa):
            real = implementa.get(nombre, nombre)
            if real != propio and real in componentes and _menciona(texto, nombre) and real not in destinos:
                destinos.append(real)
        return destinos

    for t in servicios:
        for d in usos(t, t.nombre):
            enlaces.append(Enlace("f:" + t.nombre, "k:" + d, ""))
    for nombre, t in componentes.items():
        for d in usos(t, nombre):
            enlaces.append(Enlace("k:" + nombre, "k:" + d, ""))

    # Base de datos y servicios externos.
    elementos.append(Elemento(BD, "componente", "BD CONDOR (17 tablas, InnoDB, utf8mb4)", "a:bd",
                              "MariaDB 11.4 en Docker (local) o MySQL 8.4 en AWS RDS con el usuario condor_app y TLS."))
    for nombre, t in componentes.items():
        if "jdbc:" in t.original:
            enlaces.append(Enlace("k:" + nombre, BD, "JDBC"))
    elementos.append(Elemento(FRANKFURTER, "aplicacion", "Frankfurter (tipos de cambio, api.frankfurter.dev)",
                              "a:externos", "API pública de tipos de cambio que consulta el servidor."))
    for nombre, t in componentes.items():
        if "frankfurter" in t.original.lower():
            enlaces.append(Enlace("k:" + nombre, FRANKFURTER, "HTTPS"))
    elementos.append(Elemento(OSRM, "aplicacion", "OSRM (rutas por carretera, router.project-osrm.org)",
                              "a:externos", "Los clientes calculan la ruta por carretera sin pasar por Cóndor."))
    for m in clientes:
        if "project-osrm" in _texto_modulo(m):
            enlaces.append(Enlace("e:cliente_" + m.clave, OSRM, "HTTPS"))
    return AREAS, elementos, enlaces


def respaldo():
    """(elementos, enlaces) del respaldo OOM: lo interno del servidor se resume en WS_CONDOR_JAVA_SOAP."""
    _, elementos, enlaces = construir()
    internos = {e.clave for e in elementos if e.interno}
    tipos = {e.clave: e.tipo for e in elementos}
    visibles = [e for e in elementos if not e.interno]
    resultado = []
    vistos = set()
    for l in enlaces:
        a = SERVIDOR if l.origen in internos else l.origen
        b = SERVIDOR if l.destino in internos else l.destino
        nombre = l.nombre
        if tipos.get(a) == "servicio" and b == SERVIDOR:
            a, b, nombre = SERVIDOR, a, "implementa"
        if a == b or (a, b) in vistos:
            continue
        vistos.add((a, b))
        resultado.append(Enlace(a, b, nombre))
    return visibles, resultado


def ruta_de_area(clave):
    """Nombre del área con sus áreas padre: «AEROLÍNEAS CÓNDOR › SERVIDOR DE …»."""
    areas = {a.clave: a for a in AREAS}
    partes = []
    while clave:
        partes.insert(0, areas[clave].nombre)
        clave = areas[clave].padre
    return " › ".join(partes)
