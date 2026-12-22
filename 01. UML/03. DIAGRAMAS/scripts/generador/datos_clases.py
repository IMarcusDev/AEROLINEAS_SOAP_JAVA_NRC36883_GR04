# revisado y aprobado por Marcos Escobar
"""Datos de los diagramas de clases, leídos del código Java en cada generación.

No hay clases escritas a mano: `leer_tipo()` analiza cada archivo `.java` (sin librerías externas)
y obtiene el nombre del tipo, si es clase, interfaz, enumeración o record, lo que extiende e
implementa, sus campos con tipo y visibilidad y sus métodos públicos con parámetros y tipo de
retorno. Así los scripts quedan al día con el código cuando se vuelven a generar.

Solo se leen las fuentes de `src/main/java`; se excluyen los paquetes `pruebas` y el código que
genera wsimport (está en `target/`, que no se lee). En los clientes se toman las clases principales
de cada capa MVC según `SELECCION_*`, que solo elige nombres y nunca el contenido.
"""

import re
from dataclasses import dataclass, field
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[4]
PAQUETE_BASE = "ec.edu.monster"
MAXIMO_ATRIBUTOS = 12
MAXIMO_OPERACIONES = 15
# Métodos que no aportan al diagrama.
METODOS_OMITIDOS = {"toString", "equals", "hashCode"}

MODIFICADORES = {"public", "protected", "private", "static", "final", "abstract", "synchronized", "native",
                 "default", "strictfp", "transient", "volatile", "sealed", "non-sealed"}
COLECCIONES = {"List", "Set", "Collection", "Iterable", "ArrayList", "LinkedList", "HashSet", "TreeSet",
               "LinkedHashSet", "SortedSet", "Deque", "Queue", "Stream"}
MAPAS = {"Map", "HashMap", "TreeMap", "LinkedHashMap", "ConcurrentHashMap", "SortedMap", "EnumMap"}
VISIBILIDAD = {"public": "+", "protected": "#", "private": "-"}
CLAVES_TIPO = ("class", "interface", "enum", "record")


@dataclass
class Atributo:
    nombre: str
    tipo: str
    visibilidad: str


@dataclass
class Operacion:
    nombre: str
    retorno: str
    visibilidad: str
    parametros: list


@dataclass
class TipoJava:
    nombre: str
    paquete: str          # relativo a ec.edu.monster; "" es el paquete raíz
    clase: str            # clase, interfaz, enum o record
    abstracta: bool
    padres: list          # nombres simples de lo que extiende
    interfaces: list      # nombres simples de lo que implementa
    atributos: list
    operaciones: list
    anotaciones: list
    importaciones: list
    texto: str            # código sin comentarios ni cadenas, para buscar referencias
    original: str         # código tal como está en el archivo
    ruta: str = ""
    campos: list = field(default_factory=list)  # (tipo, nombre) de todos los campos, sin tope

    @property
    def clave(self):
        return self.paquete + "." + self.nombre if self.paquete else self.nombre


# ---------------------------------------------------------------------------
# Lectura del código Java
# ---------------------------------------------------------------------------

def limpiar(codigo):
    """Quita comentarios y deja vacías las cadenas, los caracteres y los bloques de texto."""
    salida = []
    i, n = 0, len(codigo)
    while i < n:
        c = codigo[i]
        if codigo.startswith("//", i):
            fin = codigo.find("\n", i)
            i = n if fin < 0 else fin
        elif codigo.startswith("/*", i):
            fin = codigo.find("*/", i + 2)
            i = n if fin < 0 else fin + 2
            salida.append(" ")
        elif codigo.startswith('"""', i):
            fin = codigo.find('"""', i + 3)
            i = n if fin < 0 else fin + 3
            salida.append('""')
        elif c in "\"'":
            j = i + 1
            while j < n and codigo[j] != c and codigo[j] != "\n":
                j += 2 if codigo[j] == "\\" else 1
            salida.append(c + c)
            i = j + 1
        else:
            salida.append(c)
            i += 1
    return "".join(salida)


def _cerrar(texto, inicio, abre, cierra):
    """Posición del cierre que equilibra la apertura en texto[inicio]."""
    profundidad = 0
    for j in range(inicio, len(texto)):
        if texto[j] == abre:
            profundidad += 1
        elif texto[j] == cierra:
            profundidad -= 1
            if profundidad == 0:
                return j
    return len(texto) - 1


def quitar_anotaciones(texto):
    """Quita @Anotacion y @Anotacion(...) con paréntesis anidados."""
    resultado = []
    i = 0
    while i < len(texto):
        m = re.compile(r"@(?!interface\b)[A-Za-z_][\w.]*").match(texto, i)
        if m:
            j = m.end()
            while j < len(texto) and texto[j].isspace():
                j += 1
            if j < len(texto) and texto[j] == "(":
                j = _cerrar(texto, j, "(", ")") + 1
            else:
                j = m.end()
            resultado.append(" ")
            i = j
        else:
            resultado.append(texto[i])
            i += 1
    return "".join(resultado)


def partir(texto, separador=","):
    """Parte por el separador fuera de <>, () y []."""
    partes, actual, profundidad = [], [], 0
    for c in texto:
        if c in "<([":
            profundidad += 1
        elif c in ">)]":
            profundidad -= 1
        if c == separador and profundidad == 0:
            partes.append("".join(actual))
            actual = []
        else:
            actual.append(c)
    partes.append("".join(actual))
    return [p.strip() for p in partes if p.strip()]


def normalizar_tipo(tipo):
    tipo = re.sub(r"\s+", " ", tipo).strip()
    tipo = re.sub(r"\s*([<>,\[\]])\s*", r"\1", tipo)
    return tipo.replace(",", ", ")


def nombre_simple(tipo):
    """Nombre del tipo sin genéricos, arreglos ni paquete: java.util.List<X> -> List."""
    base = re.sub(r"<.*$", "", tipo.strip()).replace("[]", "").replace("...", "").strip()
    return base.split(".")[-1]


def _quitar_modificadores(texto):
    palabras = texto.split()
    while palabras and palabras[0] in MODIFICADORES:
        palabras.pop(0)
    return " ".join(palabras)


def _modificadores(texto):
    return {p for p in re.findall(r"[\w-]+", texto) if p in MODIFICADORES}


def _visibilidad(mods, en_interfaz):
    for m, v in VISIBILIDAD.items():
        if m in mods:
            return v
    return "+" if en_interfaz else "*"


def _parametros(texto):
    resultado = []
    for p in partir(texto):
        p = _quitar_modificadores(quitar_anotaciones(p).replace("final ", " "))
        m = re.match(r"^(.*?)\s*([A-Za-z_]\w*)\s*((?:\[\])*)$", p)
        if not m or not m.group(1):
            continue
        resultado.append((m.group(2), normalizar_tipo(m.group(1) + m.group(3))))
    return resultado


def _quitar_genericos_iniciales(texto):
    texto = texto.strip()
    if texto.startswith("<"):
        texto = texto[_cerrar(texto, 0, "<", ">") + 1:]
    return texto.strip()


def _metodo(cabecera, nombre_tipo, en_interfaz):
    """(nombre, retorno, visibilidad, parametros) o None si es un constructor o no es un método."""
    abre = cabecera.index("(")
    previo = cabecera[:abre]
    m = re.search(r"([A-Za-z_]\w*)\s*$", previo)
    if not m:
        return None
    nombre = m.group(1)
    mods = _modificadores(previo[:m.start()])
    retorno = _quitar_genericos_iniciales(_quitar_modificadores(previo[:m.start()]))
    if not retorno or nombre == nombre_tipo:
        return None
    if en_interfaz and "private" not in mods:
        mods.add("public")
    cierre = _cerrar(cabecera, abre, "(", ")")
    return nombre, normalizar_tipo(retorno), _visibilidad(mods, en_interfaz), _parametros(cabecera[abre + 1:cierre])


def _campos(sentencia, en_interfaz):
    """[(nombre, tipo, visibilidad, estático)] de una declaración de campos."""
    texto = partir(sentencia, "=")[0] if "=" in sentencia else sentencia
    declaradores = partir(texto)
    if not declaradores:
        return []
    m = re.match(r"^(.*?)\s*([A-Za-z_]\w*)\s*((?:\[\])*)$", declaradores[0])
    if not m:
        return []
    mods = _modificadores(m.group(1))
    tipo = _quitar_modificadores(m.group(1))
    if not tipo or not re.match(r"^[A-Za-z_]", tipo):
        return []
    visibilidad = "+" if en_interfaz else _visibilidad(mods, False)
    resultado = [(m.group(2), normalizar_tipo(tipo + m.group(3)), visibilidad)]
    for d in declaradores[1:]:
        md = re.match(r"^([A-Za-z_]\w*)\s*((?:\[\])*)", d)
        if md:
            resultado.append((md.group(1), normalizar_tipo(tipo + md.group(2)), visibilidad))
    return resultado


def _miembros(cuerpo, clase):
    """Recorre el cuerpo del tipo y devuelve (constantes de enum, sentencias, cabeceras de bloque)."""
    sentencias, bloques, constantes = [], [], []
    actual = []
    profundidad = 0
    parentesis = 0
    modo = None
    en_constantes = clase == "enum"
    for c in cuerpo:
        if profundidad > 0:
            if c == "{":
                profundidad += 1
            elif c == "}":
                profundidad -= 1
                if profundidad == 0 and modo == "cuerpo":
                    actual = []
            continue
        if c == "(":
            parentesis += 1
        elif c == ")":
            parentesis -= 1
        if c == ";" and parentesis == 0:
            texto = "".join(actual).strip()
            if en_constantes:
                constantes = partir(texto)
                en_constantes = False
            elif texto:
                sentencias.append(texto)
            actual = []
        elif c == "{":
            cabecera = "".join(actual)
            antes = cabecera.split("(")[0]
            if en_constantes or parentesis > 0 or "=" in antes or "->" in cabecera:
                modo = "campo"
                actual.append("{}")
            else:
                modo = "cuerpo"
                bloques.append(cabecera.strip())
            profundidad = 1
        else:
            actual.append(c)
    resto = "".join(actual).strip()
    if en_constantes and resto:
        constantes = partir(resto)
    constantes = [re.match(r"^\s*([A-Za-z_]\w*)", quitar_anotaciones(k)) for k in constantes]
    return [k.group(1) for k in constantes if k], sentencias, bloques


def leer_tipo(codigo, paquete="", ruta=""):
    """Analiza un archivo Java y devuelve el TipoJava de su tipo de primer nivel (o None)."""
    limpio = limpiar(codigo)
    importaciones = re.findall(r"^\s*import\s+(?:static\s+)?([\w.]+(?:\.\*)?)\s*;", limpio, re.M)
    sin_anotaciones = quitar_anotaciones(limpio)
    profundidad = 0
    inicio = None
    for i, c in enumerate(sin_anotaciones):
        if c == "{":
            profundidad += 1
        elif c == "}":
            profundidad -= 1
        elif profundidad == 0:
            m = re.compile(r"\b(class|interface|enum|record)\s+([A-Za-z_]\w*)").match(sin_anotaciones, i)
            if m and (i == 0 or not (sin_anotaciones[i - 1].isalnum() or sin_anotaciones[i - 1] in "_.@")):
                inicio = m
                break
    if inicio is None:
        return None
    clave, nombre = inicio.group(1), inicio.group(2)
    previo = sin_anotaciones[:inicio.start()]
    linea_inicio = max(previo.rfind(";"), previo.rfind("}")) + 1
    mods = _modificadores(previo[linea_inicio:])
    abre = sin_anotaciones.index("{", inicio.end())
    cabecera = sin_anotaciones[inicio.end():abre]
    componentes = []
    resto = cabecera.strip()
    if resto.startswith("<"):
        resto = resto[_cerrar(resto, 0, "<", ">") + 1:].strip()
    if clave == "record" and resto.startswith("("):
        fin = _cerrar(resto, 0, "(", ")")
        componentes = _parametros(resto[1:fin])
        resto = resto[fin + 1:]
    padres, interfaces = [], []
    m = re.search(r"\bextends\s+(.*?)(?=\bimplements\b|\bpermits\b|$)", resto, re.S)
    if m:
        padres = [nombre_simple(t) for t in partir(m.group(1))]
    m = re.search(r"\bimplements\s+(.*?)(?=\bpermits\b|$)", resto, re.S)
    if m:
        interfaces = [nombre_simple(t) for t in partir(m.group(1))]
    clase = {"class": "clase", "interface": "interfaz", "enum": "enum", "record": "record"}[clave]
    if clase == "interfaz":
        interfaces, padres = padres, []
    cuerpo = sin_anotaciones[abre + 1:_cerrar(sin_anotaciones, abre, "{", "}")]
    constantes, sentencias, bloques = _miembros(cuerpo, clave)
    en_interfaz = clase == "interfaz"

    campos = [Atributo(n, t, "-") for n, t in componentes]
    operaciones = []
    for es_sentencia, texto in [(True, s) for s in sentencias] + [(False, b) for b in bloques]:
        texto = re.sub(r"\s+", " ", texto).strip()
        if not texto or re.search(r"\b(class|interface|enum|record)\s+\w", texto):
            continue
        if "(" in texto and "=" not in texto.split("(")[0]:
            metodo = _metodo(texto, nombre, en_interfaz)
            if metodo and metodo[2] == "+" and metodo[0] not in METODOS_OMITIDOS:
                operaciones.append(Operacion(*metodo))
        elif es_sentencia:
            for n, t, v in _campos(texto, en_interfaz):
                if n != "serialVersionUID":
                    campos.append(Atributo(n, t, v))
    anotaciones = re.findall(r"@([A-Za-z_]\w*)", limpio[:_posicion_en_limpio(limpio, nombre, clave)])
    return TipoJava(
        nombre=nombre, paquete=paquete, clase=clase, abstracta="abstract" in mods,
        padres=padres, interfaces=interfaces,
        atributos=[Atributo(k, nombre, "+") for k in constantes] + campos, operaciones=operaciones,
        anotaciones=anotaciones, importaciones=importaciones, texto=limpio, original=codigo, ruta=ruta,
        campos=[(a.tipo, a.nombre) for a in campos])


def _posicion_en_limpio(limpio, nombre, clave):
    m = re.search(r"\b{}\s+{}\b".format(clave, re.escape(nombre)), limpio)
    return m.start() if m else len(limpio)


# ---------------------------------------------------------------------------
# Módulos (servidor y clientes) y su selección de clases
# ---------------------------------------------------------------------------

@dataclass
class Modulo:
    clave: str
    nombre: str
    raiz: Path
    seleccion: dict = None   # {paquete relativo: expresión regular del nombre o None = todas}
    comentario: str = ""
    tipos: dict = field(default_factory=dict)       # clave -> TipoJava (los que se dibujan)
    todos: dict = field(default_factory=dict)       # clave -> TipoJava (todo src/main/java)

    def paquetes(self):
        """Paquetes con al menos una clase dibujada, en orden."""
        return sorted({t.paquete for t in self.tipos.values()}, key=lambda p: (p.count("."), p))

    def tipos_de(self, paquete):
        return sorted((t for t in self.tipos.values() if t.paquete == paquete), key=lambda t: t.nombre)


# Capas comunes de los clientes: controladores, servicios, repositorios, modelos clave y vistas.
SELECCION_CLIENTE = {
    "": None,
    "controlador": None,
    "servicios": None,
    "modelos.interfaces": None,
    "modelos.repositorios": r"(Repositorio|RepositorioSoap|RepositorioWs)$",
    "modelos.data": r"^(Sesion|Vuelo|Ciudad|Carrito|Tramo|Pasajero|MapaAvion|Asiento|Factura|Boleto|Resultado"
                    r"|Reserva|Busqueda)$",
}
SELECCION_MOVIL = dict(SELECCION_CLIENTE, vista=r"(Activity|^MapaAsientosView)$")
SELECCION_CONSOLA = dict(SELECCION_CLIENTE, vista=r"(View|^CompraFlujo|^Pantalla)$")
SELECCION_ESCRITORIO = dict(SELECCION_CLIENTE, **{
    "vista": r"^PanelPrincipal$",
    "vista.base": r"^Pantalla$",
    "vista.pantallas": None,
    "vista.compra": r"Pantalla$",
    "vista.accesos": r"Pantalla$",
})
SELECCION_WEB = dict(SELECCION_CLIENTE, **{
    "controladores": None,
    "filtros": None,
    "web": None,
    "modelos.servicios": None,
})


def _ruta(*partes):
    return RAIZ.joinpath(*partes, "src", "main", "java", *PAQUETE_BASE.split("."))


SERVIDOR = Modulo("srv", "Servidor WS_CONDOR_JAVA_SOAP", _ruta("04. SERVIDOR", "WS_CONDOR_JAVA_SOAP"),
                  comentario="Servidor SOAP de Aerolíneas Cóndor (Java 17, Jakarta EE, Metro, Payara).")
CLIENTES = [
    Modulo("mov", "Móvil Android", _ruta("04. CLIMOV", "MOV_VIAJECITOS_JAVA_SOAP"), SELECCION_MOVIL,
           "Cliente Android de Viajecitos SA (Java 17, Gradle, SOAP sin librerías externas)."),
    Modulo("con", "Consola", _ruta("04. CLICON", "CONSOLE_VIAJECITOS_JAVA_SOAP"), SELECCION_CONSOLA,
           "Viajecitos Terminal (Java 21, Maven, SOAP sin librerías externas)."),
    Modulo("esc", "Escritorio Swing", _ruta("04. CLIESC", "ESC_VIAJECITOS_JAVA_SOAP"), SELECCION_ESCRITORIO,
           "Cliente de escritorio (Java 17, Swing con FlatLaf, wsimport)."),
    Modulo("web", "Web JSP", _ruta("04. CLIWEB", "web_viajecitos_soap_java"), SELECCION_WEB,
           "Cliente web (JSP y Servlets, wsimport)."),
]


def _excluido(relativa):
    partes = relativa.parts
    return "pruebas" in partes or "test" in partes or "target" in partes or "build" in partes


def cargar(modulo):
    """Lee todas las fuentes del módulo y aplica la selección. Devuelve el módulo."""
    if modulo.tipos:
        return modulo
    if not modulo.raiz.exists():
        raise FileNotFoundError("No está el código fuente: " + str(modulo.raiz))
    for archivo in sorted(modulo.raiz.rglob("*.java")):
        relativa = archivo.relative_to(modulo.raiz)
        if _excluido(relativa):
            continue
        paquete = ".".join(relativa.parent.parts)
        tipo = leer_tipo(archivo.read_text(encoding="utf-8"), paquete, str(archivo.relative_to(RAIZ)))
        if tipo is None:
            continue
        modulo.todos[tipo.clave] = tipo
        if modulo.seleccion is None:
            elegido = True
        elif paquete in modulo.seleccion:
            patron = modulo.seleccion[paquete]
            elegido = patron is None or re.search(patron, tipo.nombre) is not None
        else:
            elegido = False
        if elegido:
            modulo.tipos[tipo.clave] = tipo
    return modulo


def resolver(modulo, tipo, nombre):
    """Clave del tipo del módulo al que se refiere `nombre` desde `tipo`, o None.

    Se busca en el mismo paquete, en las importaciones explícitas y en las importaciones con *.
    Solo se devuelven tipos dibujados en el diagrama.
    """
    nombre = nombre_simple(nombre)
    candidatos = [tipo.paquete + "." + nombre if tipo.paquete else nombre]
    for imp in tipo.importaciones:
        if not imp.startswith(PAQUETE_BASE + "."):
            continue
        relativo = imp[len(PAQUETE_BASE) + 1:]
        if relativo.endswith(".*"):
            candidatos.append(relativo[:-2] + "." + nombre)
        elif relativo.split(".")[-1] == nombre:
            candidatos.append(relativo)
    for c in candidatos:
        if c in modulo.tipos:
            return c
    return None


def destinos_de_campo(tipo_campo):
    """[(nombre simple, multiplicidad)] de los tipos a los que apunta un campo."""
    texto = tipo_campo.strip()
    if texto.endswith("[]") or texto.endswith("..."):
        return [(nombre_simple(texto), "0..*")]
    externo = nombre_simple(texto)
    m = re.match(r"^[\w.]+<(.*)>$", texto)
    argumentos = partir(m.group(1)) if m else []
    if externo in COLECCIONES and argumentos:
        return [(nombre_simple(argumentos[0]), "0..*")]
    if externo in MAPAS and len(argumentos) == 2:
        return [(nombre_simple(argumentos[1]), "0..*")]
    if externo == "Optional" and argumentos:
        return [(nombre_simple(argumentos[0]), "0..1")]
    return [(externo, "1")]


@dataclass
class Enlace:
    tipo: str          # asociacion, realizacion o generalizacion
    origen: str        # clave del tipo
    destino: str
    multiplicidad: str = ""


def enlaces(modulo):
    """Asociaciones (campos), realizaciones (implements) y generalizaciones (extends) del módulo."""
    resultado = []
    for clave, t in sorted(modulo.tipos.items()):
        vistos = {}
        for tipo_campo, _ in t.campos:
            for nombre, mult in destinos_de_campo(tipo_campo):
                destino = resolver(modulo, t, nombre)
                if destino is None or destino == clave:
                    continue
                if destino not in vistos or mult == "0..*":
                    vistos[destino] = mult
        for destino, mult in vistos.items():
            resultado.append(Enlace("asociacion", clave, destino, mult))
        for nombre in t.interfaces:
            destino = resolver(modulo, t, nombre)
            if destino and destino != clave:
                gen = modulo.tipos[destino].clase == "interfaz" and t.clase == "interfaz"
                resultado.append(Enlace("generalizacion" if gen else "realizacion", clave, destino))
        for nombre in t.padres:
            destino = resolver(modulo, t, nombre)
            if destino and destino != clave:
                resultado.append(Enlace("generalizacion", clave, destino))
    return resultado


def dependencias_de_paquetes(modulo):
    """[(paquete origen, paquete destino)] según los enlaces entre clases de paquetes distintos."""
    pares = []
    for e in enlaces(modulo):
        a, b = modulo.tipos[e.origen].paquete, modulo.tipos[e.destino].paquete
        if a != b and (a, b) not in pares:
            pares.append((a, b))
    return sorted(pares)


def comentario(tipo):
    """Comentario de la clase: tipo Java, lo que extiende o implementa fuera del diagrama y el tope."""
    partes = []
    if tipo.clase == "record":
        partes.append("Record de Java.")
    elif tipo.clase == "enum":
        partes.append("Enumeración de Java.")
    elif tipo.abstracta:
        partes.append("Clase abstracta.")
    if tipo.padres:
        partes.append("Extiende " + ", ".join(tipo.padres) + ".")
    if tipo.interfaces:
        partes.append(("Extiende " if tipo.clase == "interfaz" else "Implementa ") + ", ".join(tipo.interfaces) + ".")
    if "WebService" in tipo.anotaciones:
        partes.append("Servicio SOAP (@WebService).")
    elif "WebServlet" in tipo.anotaciones:
        partes.append("Servlet (@WebServlet).")
    elif "WebFilter" in tipo.anotaciones:
        partes.append("Filtro (@WebFilter).")
    if len(tipo.atributos) > MAXIMO_ATRIBUTOS:
        partes.append("Se muestran {} de {} atributos «…».".format(MAXIMO_ATRIBUTOS, len(tipo.atributos)))
    if len(tipo.operaciones) > MAXIMO_OPERACIONES:
        partes.append("Se muestran {} de {} operaciones «…».".format(MAXIMO_OPERACIONES, len(tipo.operaciones)))
    partes.append("Fuente: " + tipo.ruta.replace("\\", "/"))
    return " ".join(partes)


def servidor():
    return cargar(SERVIDOR)


def clientes():
    return [cargar(m) for m in CLIENTES]
