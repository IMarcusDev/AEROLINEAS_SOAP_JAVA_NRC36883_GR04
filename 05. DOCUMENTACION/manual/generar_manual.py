# revisado y aprobado por Marcos Escobar
"""Genera el manual de configuración de Aerolíneas Cóndor y Viajecitos SA.

Lee el paquete docx del manual de EurekaBank (referencia de solo lectura) y el archivo
contenido.md, y escribe MANUAL_SOAP_JAVA_AEROLINEAS_GR4.docx con el mismo formato: se copian
estilos, numeración, tema, fuentes, encabezado, pie y secciones, y cada párrafo nuevo se clona
del XML del párrafo equivalente de la referencia, cambiando solo su texto.

Uso: python3 -B generar_manual.py [--contenido X] [--salida Y] [--imagenes CARPETA]
"""

import argparse
import io
import math
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile
import xml.etree.ElementTree as ET
from fnmatch import fnmatch
from pathlib import Path
from xml.sax.saxutils import escape

from PIL import Image, ImageDraw, ImageFont

CARPETA_MANUAL = Path(__file__).resolve().parent
RAIZ = CARPETA_MANUAL.parents[1]
REFERENCIA = (RAIZ.parents[1] / "PARCIAL_1" / "CONBDD"
              / "TG.2.1. PAO202651_SOAP_JAVA_BDDNUBE_NRC36883_GR04" / "05. DOCUMENTACION"
              / "MANUAL_SOAP_JAVA_CONBDD_GR4.docx")
CONTENIDO = CARPETA_MANUAL / "contenido.md"
SALIDA = RAIZ / "05. DOCUMENTACION" / "MANUAL_SOAP_JAVA_AEROLINEAS_GR4.docx"
DDL = RAIZ / "03. BDD" / "Condor_MySQL.sql"

# Índice de cada plantilla entre los elementos de primer nivel de <w:body> de la referencia.
# Entre paréntesis, el índice del párrafo contando todos los <w:p> del documento.
PLANTILLAS = {
    "portada": 0,          # (0-19) grupo de formas con logo, tema, autores, tutor y fecha
    "titulo_portada": 1,   # (20) título antes del índice
    "indice": 2,           # (21-84) w:sdt con el campo TOC
    "salto_indice": 3,     # (85) Heading1 vacío con salto de página
    "titulo1": 4,          # (86) «Introducción»
    "parrafo": 5,          # (87) texto normal
    "titulo2": 9,          # (91) «Objetivo General»
    "vineta": 12,          # (94) viñeta, numId 5
    "vineta_negrita": 24,  # (106) viñeta con prefijo en negrita
    "titulo3": 35,         # (117) «02. MER»
    "imagen": 37,          # (119) imagen en línea centrada (man_901)
    "titulo_archivo": 43,  # (125) «docker-compose.yml»
    "codigo": 44,          # (126-164) tabla de una celda con una línea de código por párrafo
    "vacio_codigo": 45,    # (165) párrafo vacío después del código
    "paso": 55,            # (179) paso numerado, numId 50 (abstractNum 2, empieza en 1)
    "conclusion": 844,     # (15712) párrafo de Conclusiones y Recomendaciones
    "vacio_conclusion": 845,  # (15713) separador entre conclusiones
    "referencia": 862,     # (15734) entrada de Referencias Bibliográficas
}

TITULO_REFERENCIA = "MANUAL DE CONFIGURACIÓN SISTEMA EUREKABANK CON SOAP CON BDD EN JAVA"
FECHA_REFERENCIA = "05/11/2026"
EMU_POR_PIXEL = 6096          # escala de las capturas de tree de la referencia (150 ppp)
ANCHO_MAXIMO = 5486400        # ancho de man_901, el más ancho de la referencia (6 pulgadas)
ALTO_MAXIMO = 8229600         # 9 pulgadas; el área útil de la página A4 mide 9,69
LINEAS_POR_PAGINA = 45
PRIMER_NUM_LISTA = 50
INSTRUCCION_TOC = ' TOC \\o "1-3" \\h \\z \\u \\t "Heading 1,1,Heading 2,2,Heading 3,3," '

# Lo que no se transcribe (S2), igual que verificar_contenido.py: pruebas, archivos generados,
# binarios, documentos y, como en la referencia, los íconos y dibujos de Android.
CARPETAS_EXCLUIDAS = {"target", "build", ".gradle", "pruebas", "wrapper", "node_modules", ".git",
                      ".idea", "drawable", "drawable-nodpi", "mipmap", "mipmap-anydpi-v26"}
EXTENSIONES_EXCLUIDAS = {".wsdl", ".xsd", ".png", ".jpg", ".jpeg", ".webp", ".gif", ".jar",
                         ".class", ".md"}
NOMBRES_EXCLUIDOS = {".gitkeep", ".gitignore", "gradlew", "gradlew.bat"}

# Estilo de las imágenes de tree (medido en man_902 a man_931).
FUENTE_ARBOL = Path("/usr/share/fonts/google-noto-vf/NotoSansMono[wght].ttf")
TAMANO_ARBOL = 22.2
FONDO_ARBOL = (12, 12, 12)
TEXTO_ARBOL = (204, 204, 204)
MARGEN_X_ARBOL = 13
MARGEN_Y_ARBOL = 10
ALTO_LINEA_ARBOL = 28
SIN_SUBCARPETAS = "No existe ninguna subcarpeta"

TIPO_IMAGEN = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/image"


class ErrorContenido(Exception):
    """Error en una línea de contenido.md; el mensaje lleva el número de línea."""


# ---------------------------------------------------------------- XML de la referencia

# revisado y aprobado por Marcos Escobar
def dividir_cuerpo(documento):
    """Devuelve (inicio, elementos de primer nivel de w:body, fin) sin alterar el XML."""
    inicio = documento.index("<w:body>") + len("<w:body>")
    fin = documento.rindex("</w:body>")
    cuerpo = documento[inicio:fin]
    apertura = re.compile(r"<(w:p|w:sdt|w:tbl|w:sectPr)(?=[\s>/])")
    elementos = []
    posicion = 0
    while True:
        m = apertura.search(cuerpo, posicion)
        if not m:
            break
        patron = re.compile(r"<(/?)" + m.group(1) + r"(?=[\s>/])")
        profundidad = 0
        j = m.start()
        while True:
            mm = patron.search(cuerpo, j)
            cierre = cuerpo.index(">", mm.start())
            if mm.group(1):
                profundidad -= 1
            elif cuerpo[cierre - 1] != "/":
                profundidad += 1
            j = cierre + 1
            if profundidad == 0:
                break
        elementos.append(cuerpo[m.start():j])
        posicion = j
    return documento[:inicio], elementos, documento[fin:]


# revisado y aprobado por Marcos Escobar
def parrafos_internos(xml):
    """Párrafos de primer nivel dentro de un w:sdt o una celda de tabla."""
    _, elementos, _ = dividir_cuerpo("<w:body>" + xml[xml.index("<w:p"):] + "</w:body>")
    return [e for e in elementos if e.startswith("<w:p")]


# revisado y aprobado por Marcos Escobar
def reemplazar_texto(xml, texto):
    """Cambia el contenido del primer w:t del párrafo por texto escapado."""
    m = re.search(r"<w:t(?: [^>]*)?>[^<]*</w:t>", xml)
    if not m:
        raise ValueError("La plantilla no tiene w:t")
    nuevo = '<w:t xml:space="preserve">' + escape(limpiar_xml(texto)) + "</w:t>"
    return xml[:m.start()] + nuevo + xml[m.end():]


# revisado y aprobado por Marcos Escobar
def limpiar_xml(texto):
    """Quita los caracteres de control que XML 1.0 no admite."""
    return re.sub("[\\x00-\\x08\\x0b\\x0c\\x0e-\\x1f\\ufffe\\uffff]", "", texto)


class Referencia:
    """Partes del paquete de referencia y plantillas de párrafo clonadas de su XML."""

    # revisado y aprobado por Marcos Escobar
    def __init__(self, ruta):
        if not ruta.is_file():
            raise FileNotFoundError(f"No existe el docx de referencia: {ruta}")
        with zipfile.ZipFile(ruta) as paquete:
            self.partes = {n: paquete.read(n) for n in paquete.namelist()}
        documento = self.partes["word/document.xml"].decode("utf-8")
        self.inicio, self.elementos, self.fin = dividir_cuerpo(documento)
        self.seccion_final = self.elementos[-1]
        if not self.seccion_final.startswith("<w:sectPr"):
            raise ValueError("La referencia no termina con w:sectPr")
        self.p = {nombre: self.elementos[i] for nombre, i in PLANTILLAS.items()}
        self._verificar()
        self.rels = self._leer_rels()
        self.extensiones_ref = self._extensiones_por_media()

    # revisado y aprobado por Marcos Escobar
    def _verificar(self):
        """Comprueba que cada índice apunte al tipo de párrafo esperado."""
        p = self.p
        esperado = {
            "portada": TITULO_REFERENCIA in p["portada"] and FECHA_REFERENCIA in p["portada"],
            "titulo_portada": TITULO_REFERENCIA in p["titulo_portada"],
            "indice": p["indice"].startswith("<w:sdt") and "TOC" in p["indice"],
            "salto_indice": 'w:type="page"' in p["salto_indice"],
            "titulo1": 'w:val="Heading1"' in p["titulo1"] and "<w:numPr>" in p["titulo1"],
            "titulo2": 'w:val="Heading2"' in p["titulo2"],
            "titulo3": 'w:val="Heading3"' in p["titulo3"],
            "parrafo": "pStyle" not in p["parrafo"] and "<w:numPr>" not in p["parrafo"],
            "vineta": 'w:numId w:val="5"' in p["vineta"],
            "vineta_negrita": 'w:numId w:val="5"' in p["vineta_negrita"],
            "paso": 'w:numId w:val="50"' in p["paso"],
            "titulo_archivo": ">docker-compose.yml<" in p["titulo_archivo"],
            "codigo": p["codigo"].startswith("<w:tbl") and "Calibri" in p["codigo"],
            "vacio_codigo": "<w:r " not in p["vacio_codigo"],
            "imagen": 'r:embed="rId901"' in p["imagen"],
            "conclusion": 'w:left="360"' in p["conclusion"],
            "vacio_conclusion": "<w:r " not in p["vacio_conclusion"],
            "referencia": 'w:left="709"' in p["referencia"],
        }
        fallas = [n for n, ok in esperado.items() if not ok]
        if fallas:
            raise ValueError("La referencia cambió; plantillas no reconocidas: " + ", ".join(fallas))

    # revisado y aprobado por Marcos Escobar
    def _leer_rels(self):
        raiz = ET.fromstring(self.partes["word/_rels/document.xml.rels"])
        return {r.get("Id"): (r.get("Type"), r.get("Target")) for r in raiz}

    # revisado y aprobado por Marcos Escobar
    def _extensiones_por_media(self):
        """Tamaño (cx, cy) con el que la referencia usó cada imagen por primera vez."""
        resultado = {}
        for elemento in self.elementos[1:]:
            m = re.search(r'<wp:extent cx="(\d+)" cy="(\d+)"/>.*?r:embed="(\w+)"', elemento)
            if m and m.group(3) in self.rels:
                nombre = Path(self.rels[m.group(3)][1]).name
                resultado.setdefault(nombre, (int(m.group(1)), int(m.group(2))))
        return resultado


# ---------------------------------------------------------------- árboles de carpetas

# revisado y aprobado por Marcos Escobar
def excluido(ruta):
    """Misma regla que excluido() de verificar_contenido.py.

    Las carpetas se revisan en la ruta relativa a la raíz del proyecto; fuera del proyecto
    (pruebas con carpetas temporales) se revisa la ruta completa.
    """
    try:
        partes = ruta.relative_to(RAIZ).parts
    except ValueError:
        partes = ruta.parts
    return (any(parte in CARPETAS_EXCLUIDAS for parte in partes[:-1])
            or ruta.suffix.lower() in EXTENSIONES_EXCLUIDAS or ruta.name in NOMBRES_EXCLUIDOS)


# revisado y aprobado por Marcos Escobar
def es_binario(ruta):
    with open(ruta, "rb") as archivo:
        return b"\0" in archivo.read(4096)


# revisado y aprobado por Marcos Escobar
def contenido_carpeta(carpeta):
    """Archivos transcribibles y subcarpetas no excluidas, en orden alfabético."""
    archivos, subcarpetas = [], []
    for hijo in sorted(carpeta.iterdir(), key=lambda h: h.name.lower()):
        if hijo.is_dir():
            if hijo.name not in CARPETAS_EXCLUIDAS:
                subcarpetas.append(hijo)
        elif not excluido(hijo):
            archivos.append(hijo)
    return archivos, subcarpetas


# revisado y aprobado por Marcos Escobar
def es_raiz_de_modulo(carpeta):
    return any((carpeta / n).is_file() for n in ("pom.xml", "build.gradle", "settings.gradle"))


# revisado y aprobado por Marcos Escobar
def etiqueta_raiz(carpeta):
    """Ruta en mayúsculas desde la carpeta del módulo, como WS_CONDOR_JAVA_SOAP\\SRC\\MAIN."""
    try:
        partes = carpeta.relative_to(RAIZ).parts
    except ValueError:
        partes = (carpeta.name,)
    if len(partes) > 1 and partes[0].startswith("04. "):
        partes = partes[1:]
    return "\\".join(partes).upper()


# revisado y aprobado por Marcos Escobar
def lineas_arbol(carpeta, etiqueta=None, con_archivos=None):
    """Salida de tree de Windows con la raíz en mayúsculas en la primera línea.

    Sin etiqueta se deriva de la ruta. Con etiqueta explícita o en la raíz de un módulo muestra
    solo carpetas (tree, como man_903); en las demás carpetas muestra también los archivos
    (tree /F, como man_906).
    """
    if con_archivos is None:
        con_archivos = etiqueta is None and not es_raiz_de_modulo(carpeta)
    lineas = [(etiqueta or etiqueta_raiz(carpeta)).upper()]

    def recorrer(actual, prefijo):
        archivos, subcarpetas = contenido_carpeta(actual)
        if con_archivos and archivos:
            relleno = "│   " if subcarpetas else "    "
            lineas.extend(prefijo + relleno + a.name for a in archivos)
            lineas.append(prefijo + relleno)
        for i, sub in enumerate(subcarpetas):
            ultima = i == len(subcarpetas) - 1
            lineas.append(prefijo + ("└───" if ultima else "├───") + sub.name)
            recorrer(sub, prefijo + ("    " if ultima else "│   "))

    recorrer(carpeta, "")
    lineas = [l.rstrip() for l in lineas]
    while lineas and not lineas[-1]:
        lineas.pop()
    return lineas


# revisado y aprobado por Marcos Escobar
def lineas_lista(carpeta):
    """Archivos de la carpeta sin subcarpetas, como tree /F (man_904 y man_905)."""
    archivos, subcarpetas = contenido_carpeta(carpeta)
    lineas = ["    " + a.name for a in archivos]
    if not subcarpetas:
        lineas += ["", SIN_SUBCARPETAS]
    return lineas


# revisado y aprobado por Marcos Escobar
def dibujar_lineas(lineas, destino):
    """Dibuja las líneas con fondo negro y letra monoespaciada clara, como man_9xx.png."""
    fuente = ImageFont.truetype(str(FUENTE_ARBOL), TAMANO_ARBOL)
    avance = fuente.getlength("M")
    columnas = max([len(l) for l in lineas] + [1])
    ancho = round(columnas * avance + 2 * MARGEN_X_ARBOL)
    alto = len(lineas) * ALTO_LINEA_ARBOL + 2 * MARGEN_Y_ARBOL
    imagen = Image.new("RGB", (ancho, alto), FONDO_ARBOL)
    lienzo = ImageDraw.Draw(imagen)
    for i, linea in enumerate(lineas):
        y = MARGEN_Y_ARBOL + i * ALTO_LINEA_ARBOL - 1
        for j, caracter in enumerate(linea):
            if caracter != " ":
                lienzo.text((MARGEN_X_ARBOL + j * avance, y), caracter, font=fuente,
                            fill=TEXTO_ARBOL)
    imagen.save(destino)
    return destino


# ---------------------------------------------------------------- modelo entidad-relación

# revisado y aprobado por Marcos Escobar
def leer_tablas(sql):
    """Tablas del DDL: columnas (nombre, tipo, nulo), llave primaria y llaves foráneas."""
    sin_comentarios = re.sub(r"--[^\n]*", "", sql)
    tablas = {}
    for m in re.finditer(r"CREATE TABLE\s+(\w+)\s*\(", sin_comentarios, re.I):
        nombre = m.group(1)
        profundidad, i, partes, actual = 1, m.end(), [], ""
        en_texto = False
        while profundidad:
            c = sin_comentarios[i]
            if c == "'":
                en_texto = not en_texto
            elif not en_texto and c == "(":
                profundidad += 1
            elif not en_texto and c == ")":
                profundidad -= 1
            if profundidad == 1 and c == "," and not en_texto:
                partes.append(actual.strip())
                actual = ""
            elif profundidad:
                actual += c
            i += 1
        partes.append(actual.strip())
        columnas, pk, fks = [], [], []
        for parte in partes:
            plano = " ".join(parte.split())
            mayus = plano.upper()
            fk = re.search(r"FOREIGN KEY\s*\(([^)]*)\)\s*REFERENCES\s+(\w+)", plano, re.I)
            if fk:
                fks.append(([c.strip() for c in fk.group(1).split(",")], fk.group(2)))
                continue
            pkm = re.match(r"(?:CONSTRAINT \w+ )?PRIMARY KEY\s*\(([^)]*)\)", plano, re.I)
            if pkm:
                pk += [c.strip() for c in pkm.group(1).split(",")]
                continue
            if re.match(r"(CONSTRAINT|CHECK|INDEX|KEY|UNIQUE)\b", mayus):
                continue
            col = re.match(r"(\w+)\s+(\w+(?:\s*\([^)]*\))?)", plano)
            if col:
                columnas.append((col.group(1), col.group(2).replace(" ", ""),
                                 "NOT NULL" in mayus or "PRIMARY KEY" in mayus))
                if "PRIMARY KEY" in mayus:
                    pk.append(col.group(1))
        tablas[nombre] = {"columnas": columnas, "pk": pk, "fks": fks}
    return tablas


# revisado y aprobado por Marcos Escobar
def dot_mer(tablas):
    """Grafo DOT con el estilo de PowerDesigner de man_901 (cajas celestes, líneas cian).

    Cada columna muestra nombre, tipo y marcas: <pk>, <fk> y «null» si acepta nulos (las demás
    son NOT NULL). Se omite la columna «not null» para que el diagrama quepa a lo ancho.
    """
    lineas = [
        "digraph MER {",
        '  graph [rankdir=TB, splines=polyline, nodesep=0.15, ranksep=0.3, pad=0.15,'
        ' bgcolor="white", dpi=250];',
        '  node [shape=plaintext, fontname="Arial", fontsize=10];',
        '  edge [color="#00AAAA", penwidth=1.3, dir=both, arrowhead=crow, arrowtail=teeodot,'
        ' arrowsize=0.8];',
    ]
    for nombre, tabla in tablas.items():
        fk_columnas = {c for columnas, _ in tabla["fks"] for c in columnas}
        filas = []
        for columna, tipo, obligatorio in tabla["columnas"]:
            marcas = []
            if columna in tabla["pk"]:
                marcas.append("pk")
            if columna in fk_columnas:
                marcas.append("fk")
            texto = escape(columna)
            if columna in tabla["pk"]:
                texto = f"<U>{texto}</U>"
            marca = "&lt;" + ",".join(marcas) + "&gt;" if marcas else ""
            if not obligatorio:
                marca = (marca + " null").strip()
            filas.append(
                f'<TR><TD ALIGN="LEFT">{texto}</TD><TD ALIGN="LEFT">{escape(tipo.lower())}</TD>'
                f'<TD ALIGN="LEFT">{marca}</TD></TR>')
        etiqueta = (
            '<TABLE BORDER="1" CELLBORDER="0" CELLSPACING="0" CELLPADDING="1" COLOR="#00AAAA"'
            ' BGCOLOR="#F4FFFF:#BDFFFF" GRADIENTANGLE="315">'
            f'<TR><TD COLSPAN="3" CELLPADDING="3">{escape(nombre)}</TD></TR><HR/>'
            + "".join(filas) + "</TABLE>")
        lineas.append(f"  {nombre} [label=<{etiqueta}>];")
    for nombre, tabla in tablas.items():
        for _, destino in tabla["fks"]:
            if destino in tablas:
                lineas.append(f"  {destino} -> {nombre};")
    lineas.append("}")
    return "\n".join(lineas)


# revisado y aprobado por Marcos Escobar
def generar_mer(ddl, destino):
    if not ddl.is_file():
        raise FileNotFoundError(f"No existe el DDL: {ddl}")
    tablas = leer_tablas(ddl.read_text(encoding="utf-8"))
    resultado = subprocess.run(["dot", "-Tpng", "-o", str(destino)], input=dot_mer(tablas),
                               text=True, capture_output=True)
    if resultado.returncode != 0:
        raise RuntimeError("Graphviz no pudo generar el MER: " + resultado.stderr)
    return destino


# ---------------------------------------------------------------- generador del documento

class Generador:
    """Convierte contenido.md en el cuerpo del documento clonando las plantillas."""

    # revisado y aprobado por Marcos Escobar
    def __init__(self, referencia, temporal):
        self.ref = referencia
        self.temporal = temporal
        self.bloques = []          # cadenas XML o el marcador del índice
        self.titulos = []          # (nivel, número, texto, marcador, página estimada)
        self.media = {}            # nombre en word/media -> bytes o ruta
        self.rel_por_media = {}    # nombre en word/media -> rId
        self.listas_nuevas = []    # numId de cada lista numerada
        self.lista_actual = None
        self.numero_titulo = [0, 0, 0]
        self.titulo1_actual = ""
        self.contador_para = 0x10000000
        self.contador_marcador = 1001
        self.contador_docpr = 1000
        self.contador_imagen = 0
        self.unidades = 0.0        # líneas de 45 por página, para estimar páginas
        self.estadisticas = {"titulos": 0, "lineas_codigo": 0, "imagenes": 0, "archivos": 0}
        self.imagenes_generadas = []

    # ---------------------------------------------- utilidades

    # revisado y aprobado por Marcos Escobar
    def nuevo_para_id(self, xml):
        def cambiar(_):
            self.contador_para += 1
            return f'w14:paraId="{self.contador_para:08X}"'
        return re.sub(r'w14:paraId="[0-9A-Fa-f]+"', cambiar, xml)

    # revisado y aprobado por Marcos Escobar
    def agregar(self, xml, unidades=1.0):
        self.bloques.append(self.nuevo_para_id(xml))
        self.unidades += unidades

    # revisado y aprobado por Marcos Escobar
    def pagina_actual(self):
        return 2 + int(self.unidades // LINEAS_POR_PAGINA)

    # revisado y aprobado por Marcos Escobar
    @staticmethod
    def unidades_texto(texto, caracteres=95):
        return max(1, math.ceil(len(texto) / caracteres))

    # revisado y aprobado por Marcos Escobar
    def parrafo_con_formato(self, plantilla, texto):
        """Clona la plantilla y admite **negrita** con el rPr de la viñeta de la referencia."""
        if "**" not in texto:
            return reemplazar_texto(plantilla, texto)
        m = re.search(r"<w:r [^>]*>.*?</w:r>", plantilla)
        run = m.group(0)
        run_negrita = re.sub(r'<w:b w:val="0"/><w:bCs w:val="0"/>',
                             '<w:bCs w:val="1"/><w:b w:val="1"/>', run)
        partes = texto.split("**")
        if len(partes) % 2 == 0:
            raise ValueError("Negrita sin cerrar")
        runs = "".join(reemplazar_texto(run_negrita if i % 2 else run, parte)
                       for i, parte in enumerate(partes) if parte)
        return plantilla[:m.start()] + runs + plantilla[m.end():]

    # ---------------------------------------------- directivas y párrafos

    # revisado y aprobado por Marcos Escobar
    def portada(self, argumentos):
        valores = {}
        for par in argumentos.split("|"):
            if "=" not in par:
                raise ValueError(f"Se esperaba clave=valor en «{par.strip()}»")
            clave, valor = par.split("=", 1)
            valores[clave.strip()] = valor.strip()
        faltan = {"titulo", "fecha"} - valores.keys()
        if faltan:
            raise ValueError("Faltan en @portada: " + ", ".join(sorted(faltan)))
        titulo = escape(valores["titulo"])
        portada = self.ref.p["portada"].replace(f">{TITULO_REFERENCIA}<", f">{titulo}<")
        portada = portada.replace(f">{FECHA_REFERENCIA}<", f">{escape(valores['fecha'])}<")
        self.agregar(portada, 0)
        self.agregar(reemplazar_texto(self.ref.p["titulo_portada"], valores["titulo"]), 0)

    # revisado y aprobado por Marcos Escobar
    def indice(self):
        self.bloques.append(None)
        self.agregar(self.ref.p["salto_indice"], 0)

    # revisado y aprobado por Marcos Escobar
    def titulo(self, nivel, texto):
        self.numero_titulo[nivel - 1] += 1
        for i in range(nivel, 3):
            self.numero_titulo[i] = 0
        numero = ".".join(str(n) for n in self.numero_titulo[:nivel])
        marcador = f"_heading=h.man{self.contador_marcador}"
        xml = self.ref.p[f"titulo{nivel}"]
        xml = re.sub(r'w:name="_heading=h\.\w+" w:id="\d+"',
                     f'w:name="{marcador}" w:id="{self.contador_marcador}"', xml)
        xml = re.sub(r'w:bookmarkEnd w:id="\d+"', f'w:bookmarkEnd w:id="{self.contador_marcador}"',
                     xml)
        self.contador_marcador += 1
        self.titulos.append((nivel, numero, texto, marcador, self.pagina_actual()))
        self.agregar(reemplazar_texto(xml, texto), {1: 3, 2: 2.5, 3: 2}[nivel])
        self.lista_actual = None
        if nivel == 1:
            self.titulo1_actual = texto.lower()
        self.estadisticas["titulos"] += 1

    # revisado y aprobado por Marcos Escobar
    def parrafo(self, texto):
        unidades = self.unidades_texto(texto) * 1.1 + 0.6
        if self.titulo1_actual.startswith(("conclusi", "recomendaci")):
            self.agregar(self.parrafo_con_formato(self.ref.p["conclusion"], texto), unidades)
            self.agregar(self.ref.p["vacio_conclusion"], 1)
        elif self.titulo1_actual.startswith("referencias"):
            self.agregar(self.parrafo_con_formato(self.ref.p["referencia"], texto), unidades)
        else:
            self.agregar(self.parrafo_con_formato(self.ref.p["parrafo"], texto), unidades)

    # revisado y aprobado por Marcos Escobar
    def vineta(self, texto):
        self.agregar(self.parrafo_con_formato(self.ref.p["vineta"], texto),
                     self.unidades_texto(texto, 88) * 1.5)

    # revisado y aprobado por Marcos Escobar
    def paso(self, numero, texto):
        if numero == 1 or self.lista_actual is None:
            self.lista_actual = PRIMER_NUM_LISTA + len(self.listas_nuevas)
            self.listas_nuevas.append(self.lista_actual)
        xml = self.ref.p["paso"].replace('<w:numId w:val="50"/>',
                                         f'<w:numId w:val="{self.lista_actual}"/>')
        self.agregar(self.parrafo_con_formato(xml, texto), self.unidades_texto(texto, 88) * 1.5)

    # revisado y aprobado por Marcos Escobar
    def codigo(self, ruta, nombre_titulo=None):
        texto = ruta.read_bytes()
        try:
            texto = texto.decode("utf-8-sig")
        except UnicodeDecodeError:
            texto = texto.decode("cp1252")
        lineas = texto.replace("\r\n", "\n").replace("\r", "\n").split("\n")
        if lineas and lineas[-1] == "":
            lineas.pop()
        tabla = self.ref.p["codigo"]
        prefijo = tabla[:tabla.index("<w:p ")]
        plantilla = parrafos_internos(tabla)[0]
        vacia = re.sub(r"<w:t(?: [^>]*)?>[^<]*</w:t>", "", plantilla)
        filas = []
        for linea in lineas:
            linea = linea.replace("\t", "    ").rstrip()
            filas.append(self.nuevo_para_id(reemplazar_texto(plantilla, linea) if linea else vacia))
            self.unidades += self.unidades_texto(linea, 100)
        self.agregar(reemplazar_texto(self.ref.p["titulo_archivo"], nombre_titulo or ruta.name), 1.6)
        self.bloques.append(prefijo + "".join(filas) + "</w:tc></w:tr></w:tbl>")
        self.agregar(self.ref.p["vacio_codigo"], 1.6)
        self.estadisticas["lineas_codigo"] += len(lineas)
        self.estadisticas["archivos"] += 1

    # revisado y aprobado por Marcos Escobar
    def codigos(self, carpeta, patrones):
        if not carpeta.is_dir():
            raise ValueError(f"No existe la carpeta {carpeta}")
        for archivo in archivos_de_codigo(carpeta, patrones):
            self.codigo(archivo)

    # revisado y aprobado por Marcos Escobar
    def imagen(self, origen, nombre_media=None, extension=None):
        """Inserta una imagen con el párrafo de man_901; origen es una ruta o bytes."""
        if nombre_media is None:
            self.contador_imagen += 1
            sufijo = Path(origen).suffix.lower() if not isinstance(origen, bytes) else ".png"
            nombre_media = f"manual_{self.contador_imagen:03d}{sufijo}"
        if nombre_media not in self.media:
            self.media[nombre_media] = origen
            self.rel_por_media[nombre_media] = f"rIdM{len(self.rel_por_media) + 1}"
        if extension is None:
            with Image.open(origen if not isinstance(origen, bytes) else _bytes_io(origen)) as im:
                ancho_px, alto_px = im.size
            cx, cy = ancho_px * EMU_POR_PIXEL, alto_px * EMU_POR_PIXEL
            escala = min(1.0, ANCHO_MAXIMO / cx, ALTO_MAXIMO / cy)
            cx, cy = round(cx * escala), round(cy * escala)
        else:
            cx, cy = extension
        self.contador_docpr += 1
        nombre = f"Imagen {self.contador_docpr}"
        xml = self.ref.p["imagen"]
        xml = re.sub(r'<wp:extent cx="\d+" cy="\d+"/>', f'<wp:extent cx="{cx}" cy="{cy}"/>', xml)
        xml = re.sub(r'<a:ext cx="\d+" cy="\d+"/>', f'<a:ext cx="{cx}" cy="{cy}"/>', xml)
        xml = re.sub(r'<wp:docPr id="\d+" name="[^"]*"/>',
                     f'<wp:docPr id="{self.contador_docpr}" name="{nombre}"/>', xml)
        xml = re.sub(r'<pic:cNvPr id="0" name="[^"]*"/>', f'<pic:cNvPr id="0" name="{nombre}"/>',
                     xml)
        xml = xml.replace('r:embed="rId901"', f'r:embed="{self.rel_por_media[nombre_media]}"')
        self.agregar(xml, cy / 914400 * LINEAS_POR_PAGINA / 9.69 + 1)
        self.estadisticas["imagenes"] += 1

    # revisado y aprobado por Marcos Escobar
    def imagen_de_lineas(self, lineas, prefijo):
        destino = self.temporal / f"{prefijo}_{len(self.imagenes_generadas) + 1:03d}.png"
        dibujar_lineas(lineas, destino)
        self.imagenes_generadas.append(destino)
        self.imagen(destino)

    # revisado y aprobado por Marcos Escobar
    def mer(self):
        destino = self.temporal / f"mer_{len(self.imagenes_generadas) + 1:03d}.png"
        generar_mer(DDL, destino)
        self.imagenes_generadas.append(destino)
        self.imagen(destino)

    # ---------------------------------------------- lectura de contenido.md

    # revisado y aprobado por Marcos Escobar
    def procesar(self, texto, nombre="contenido.md"):
        for numero, linea in enumerate(texto.splitlines(), start=1):
            try:
                self.procesar_linea(linea.rstrip())
            except (ValueError, FileNotFoundError, RuntimeError, OSError) as error:
                raise ErrorContenido(f"{nombre}:{numero}: {error}") from error

    # revisado y aprobado por Marcos Escobar
    def procesar_linea(self, linea):
        if not linea.strip() or re.fullmatch(r"\s*<!--.*-->\s*", linea):
            return
        m = re.match(r"(#{1,3}) (.+)", linea)
        if m:
            return self.titulo(len(m.group(1)), m.group(2).strip())
        if linea.startswith("- "):
            return self.vineta(linea[2:].strip())
        m = re.match(r"(\d+)\. (.+)", linea)
        if m:
            return self.paso(int(m.group(1)), m.group(2).strip())
        if linea.startswith("@"):
            return self.directiva(linea)
        if linea.startswith("#"):
            raise ValueError("Título no válido; use #, ## o ### seguido de un espacio")
        self.parrafo(linea.strip())

    # revisado y aprobado por Marcos Escobar
    def directiva(self, linea):
        nombre, _, resto = linea[1:].partition(" ")
        resto = resto.strip()
        if nombre == "portada":
            self.portada(resto)
        elif nombre == "indice":
            self.indice()
        elif nombre == "codigo":
            ruta = resolver(resto)
            if not ruta.is_file():
                raise ValueError(f"No existe el archivo {resto}")
            if es_binario(ruta):
                raise ValueError(f"El archivo {resto} es binario")
            self.codigo(ruta)
        elif nombre == "codigos":
            carpeta, patrones = separar_ruta(resto)
            self.codigos(carpeta, [p.strip() for p in patrones.split(",") if p.strip()])
        elif nombre == "arbol":
            carpeta, etiqueta = separar_ruta(resto)
            self.imagen_de_lineas(lineas_arbol(carpeta, etiqueta or None), "arbol")
        elif nombre == "lista":
            carpeta, sobrante = separar_ruta(resto)
            if sobrante:
                raise ValueError(f"@lista no admite argumentos después de la carpeta: {sobrante}")
            self.imagen_de_lineas(lineas_lista(carpeta), "lista")
        elif nombre == "imagen":
            if resto.startswith("ref:"):
                nombre_media = resto[4:].strip()
                parte = f"word/media/{nombre_media}"
                if parte not in self.ref.partes:
                    raise ValueError(f"La referencia no tiene la imagen {nombre_media}")
                self.imagen(self.ref.partes[parte], nombre_media,
                            self.ref.extensiones_ref.get(nombre_media))
            else:
                ruta = resolver(resto)
                if not ruta.is_file():
                    raise ValueError(f"No existe la imagen {resto}")
                self.imagen(ruta)
        elif nombre == "mer":
            if resto:
                raise ValueError("@mer no admite argumentos")
            self.mer()
        else:
            raise ValueError(f"Directiva desconocida: @{nombre}")

    # ---------------------------------------------- índice

    # revisado y aprobado por Marcos Escobar
    def xml_indice(self):
        sdt = self.ref.p["indice"]
        prefijo = sdt[:sdt.index("<w:p ")]
        entradas = parrafos_internos(sdt)
        plantilla = {1: entradas[1], 2: entradas[2],
                     3: next(e for e in entradas if 'w:ind w:left="720"' in e)}
        paginas_indice = max(1, math.ceil(len(self.titulos) / 38))
        inicio = ('<w:r w:rsidDel="00000000" w:rsidR="00000000" w:rsidRPr="00000000">'
                  '<w:fldChar w:fldCharType="begin"/>'
                  f'<w:instrText xml:space="preserve">{escape(INSTRUCCION_TOC)}</w:instrText>'
                  '<w:fldChar w:fldCharType="separate"/></w:r>')
        fin = '<w:r><w:fldChar w:fldCharType="end"/></w:r>'
        parrafos = []
        for i, (nivel, numero, texto, marcador, pagina) in enumerate(self.titulos):
            xml = plantilla[nivel]
            xml = re.sub(r'w:anchor="[^"]*"', f'w:anchor="{marcador}"', xml)
            xml = re.sub(r'<w:t xml:space="preserve">[^<]*</w:t><w:tab/><w:t>[^<]*</w:t>',
                         f'<w:t xml:space="preserve">{escape(numero + " " + texto)}</w:t>'
                         f'<w:tab/><w:t>{pagina + paginas_indice}</w:t>', xml)
            if i == 0:
                xml = xml.replace("</w:pPr>", "</w:pPr>" + inicio, 1)
            if i == len(self.titulos) - 1:
                xml = xml[:-len("</w:p>")] + fin + "</w:p>"
            parrafos.append(self.nuevo_para_id(xml))
        if not parrafos:
            vacio = re.sub(r"<w:hyperlink .*?</w:hyperlink>", "", plantilla[1])
            parrafos.append(self.nuevo_para_id(
                vacio.replace("</w:pPr>", "</w:pPr>" + inicio, 1)[:-len("</w:p>")] + fin
                + "</w:p>"))
        return prefijo + "".join(parrafos) + "</w:sdtContent></w:sdt>"

    # revisado y aprobado por Marcos Escobar
    def cuerpo(self):
        indice = self.xml_indice()
        return "".join(indice if b is None else b for b in self.bloques) + self.ref.seccion_final


# ---------------------------------------------------------------- rutas

# revisado y aprobado por Marcos Escobar
def resolver(texto):
    texto = texto.strip().strip('"')
    if not texto:
        raise ValueError("Falta la ruta")
    return (RAIZ / texto).resolve()


# revisado y aprobado por Marcos Escobar
def separar_ruta(resto):
    """Separa la carpeta (puede tener espacios) del argumento que la sigue."""
    resto = resto.strip()
    if resto.startswith('"'):
        cierre = resto.find('"', 1)
        if cierre < 0:
            raise ValueError("Comilla sin cerrar")
        carpeta = resolver(resto[1:cierre])
        if not carpeta.is_dir():
            raise ValueError(f"No existe la carpeta {resto[1:cierre]}")
        return carpeta, resto[cierre + 1:].strip()
    partes = resto.split(" ")
    for i in range(len(partes), 0, -1):
        candidata = " ".join(partes[:i])
        if candidata and (RAIZ / candidata).is_dir():
            return resolver(candidata), " ".join(partes[i:]).strip()
    raise ValueError(f"No existe la carpeta {resto}")


# revisado y aprobado por Marcos Escobar
def archivos_de_codigo(carpeta, patrones=None):
    """Archivos de código en el orden de tree /F: primero los de la carpeta, luego las subcarpetas."""
    resultado = []
    archivos, subcarpetas = contenido_carpeta(carpeta)
    for archivo in archivos:
        if not patrones or any(fnmatch(archivo.name, p) for p in patrones):
            if es_binario(archivo):
                raise ValueError(f"El archivo {archivo} es binario")
            resultado.append(archivo)
    for sub in subcarpetas:
        resultado += archivos_de_codigo(sub, patrones)
    return resultado


# revisado y aprobado por Marcos Escobar
def _bytes_io(datos):
    return io.BytesIO(datos)


# ---------------------------------------------------------------- paquete docx

# revisado y aprobado por Marcos Escobar
def construir_docx(ref, generador, salida):
    partes = dict(ref.partes)
    documento = ref.inicio + generador.cuerpo() + ref.fin
    partes["word/document.xml"] = documento.encode("utf-8")

    # Relaciones: las que no son imágenes, las imágenes de la portada y las nuevas.
    cuerpo = documento
    rels = ['<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
            '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">']
    for rid, (tipo, destino) in ref.rels.items():
        if tipo != TIPO_IMAGEN or f'r:embed="{rid}"' in cuerpo:
            rels.append(f'<Relationship Id="{rid}" Type="{tipo}" Target="{escape(destino)}"/>')
    for nombre, rid in generador.rel_por_media.items():
        rels.append(f'<Relationship Id="{rid}" Type="{TIPO_IMAGEN}" Target="media/{nombre}"/>')
    rels.append("</Relationships>")
    partes["word/_rels/document.xml.rels"] = "".join(rels).encode("utf-8")

    # Media: solo la que se usa.
    usadas = {Path(ref.rels[rid][1]).name for rid in ref.rels
              if ref.rels[rid][0] == TIPO_IMAGEN and f'r:embed="{rid}"' in cuerpo}
    for nombre in [n for n in partes if n.startswith("word/media/")]:
        if Path(nombre).name not in usadas:
            del partes[nombre]
    for nombre, origen in generador.media.items():
        partes[f"word/media/{nombre}"] = origen if isinstance(origen, bytes) else Path(origen).read_bytes()

    # Tipos de contenido para extensiones nuevas.
    tipos = partes["[Content_Types].xml"].decode("utf-8")
    mimes = {"png": "image/png", "jpg": "image/jpeg", "jpeg": "image/jpeg", "gif": "image/gif",
             "bmp": "image/bmp"}
    for nombre in generador.media:
        ext = Path(nombre).suffix.lower().lstrip(".")
        if f'Extension="{ext}"' not in tipos:
            if ext not in mimes:
                raise ValueError(f"Formato de imagen no admitido: {nombre}")
            tipos = tipos.replace("</Types>", f'<Default ContentType="{mimes[ext]}" '
                                              f'Extension="{ext}"/></Types>')
    partes["[Content_Types].xml"] = tipos.encode("utf-8")

    # Numeración: una lista nueva (abstractNum 2, empieza en 1) por cada grupo de pasos.
    numeracion = partes["word/numbering.xml"].decode("utf-8")
    existentes = set(re.findall(r'<w:num w:numId="(\d+)"', numeracion))
    nuevas = "".join(
        f'<w:num w:numId="{n}"><w:abstractNumId w:val="2"/><w:lvlOverride w:ilvl="0">'
        f'<w:startOverride w:val="1"/></w:lvlOverride></w:num>'
        for n in generador.listas_nuevas if str(n) not in existentes)
    partes["word/numbering.xml"] = numeracion.replace("</w:numbering>",
                                                      nuevas + "</w:numbering>").encode("utf-8")

    # Word actualiza el índice al abrir.
    ajustes = partes["word/settings.xml"].decode("utf-8")
    if "w:updateFields" not in ajustes:
        ajustes = ajustes.replace("<w:compat>", '<w:updateFields w:val="true"/><w:compat>', 1)
    partes["word/settings.xml"] = ajustes.encode("utf-8")

    # Encabezado y pie: si mencionan EurekaBank, llevan el título de Aerolíneas.
    for nombre in ("word/header1.xml", "word/footer1.xml"):
        xml = partes[nombre].decode("utf-8")
        xml = re.sub(r"(<w:t[^>]*>)[^<]*EUREKABANK[^<]*(</w:t>)",
                     lambda m: m.group(1) + "AEROLÍNEAS CÓNDOR Y VIAJECITOS SA" + m.group(2),
                     xml, flags=re.I)
        partes[nombre] = xml.encode("utf-8")

    salida.parent.mkdir(parents=True, exist_ok=True)
    orden = ["[Content_Types].xml"] + [n for n in ref.partes if n != "[Content_Types].xml"]
    orden += [n for n in partes if n not in orden]
    with zipfile.ZipFile(salida, "w", zipfile.ZIP_DEFLATED) as paquete:
        for nombre in orden:
            if nombre in partes:
                paquete.writestr(nombre, partes[nombre])


# revisado y aprobado por Marcos Escobar
def validar_docx(ruta):
    """Abre el docx, analiza cada parte XML y comprueba imágenes; devuelve las estadísticas."""
    with zipfile.ZipFile(ruta) as paquete:
        if paquete.testzip() is not None:
            raise ValueError("El zip está dañado")
        nombres = set(paquete.namelist())
        for nombre in nombres:
            if nombre.endswith((".xml", ".rels")):
                try:
                    ET.fromstring(paquete.read(nombre))
                except ET.ParseError as error:
                    raise ValueError(f"{nombre} no es XML válido: {error}") from error
        documento = paquete.read("word/document.xml").decode("utf-8")
        rels = ET.fromstring(paquete.read("word/_rels/document.xml.rels"))
        destinos = {r.get("Id"): r.get("Target") for r in rels}
        for rid in set(re.findall(r'r:embed="([^"]+)"', documento)):
            if rid not in destinos:
                raise ValueError(f"La imagen {rid} no tiene relación")
            if "word/" + destinos[rid] not in nombres:
                raise ValueError(f"Falta el archivo word/{destinos[rid]}")
        numeracion = paquete.read("word/numbering.xml").decode("utf-8")
        definidas = set(re.findall(r'<w:num w:numId="(\d+)"', numeracion))
        for num in set(re.findall(r'<w:numId w:val="(\d+)"/>', documento)):
            if num not in definidas:
                raise ValueError(f"La lista {num} no está en numbering.xml")
        marcadores = set(re.findall(r'w:bookmarkStart [^>]*w:name="([^"]+)"', documento))
        for ancla in set(re.findall(r'w:anchor="([^"]+)"', documento)):
            if ancla not in marcadores:
                raise ValueError(f"El índice apunta a un título inexistente: {ancla}")
        ids = re.findall(r'<wp:docPr id="(\d+)"', documento)
        if len(ids) != len(set(ids)):
            raise ValueError("Hay wp:docPr con id repetido")
    return {
        "parrafos": len(re.findall(r"<w:p(?=[\s>/])", documento)),
        "titulos": len(re.findall(r'<w:pStyle w:val="Heading[123]"/>', documento)),
        "imagenes": len(re.findall(r"<w:drawing>", documento)),
    }


# revisado y aprobado por Marcos Escobar
def generar(contenido, salida, referencia=REFERENCIA, imagenes=None):
    """Genera el manual y devuelve sus estadísticas."""
    ref = Referencia(Path(referencia))
    with tempfile.TemporaryDirectory(prefix="manual-") as temporal:
        generador = Generador(ref, Path(temporal))
        generador.procesar(Path(contenido).read_text(encoding="utf-8"), Path(contenido).name)
        construir_docx(ref, generador, Path(salida))
        if imagenes:
            Path(imagenes).mkdir(parents=True, exist_ok=True)
            for imagen in generador.imagenes_generadas:
                shutil.copy(imagen, Path(imagenes) / imagen.name)
    estadisticas = validar_docx(Path(salida))
    estadisticas.update(generador.estadisticas)
    paginas_texto = generador.unidades / LINEAS_POR_PAGINA
    estadisticas["paginas_estimadas"] = math.ceil(2 + paginas_texto)
    return estadisticas


# revisado y aprobado por Marcos Escobar
def main(argumentos=None):
    analizador = argparse.ArgumentParser(description="Genera el manual de configuración.")
    analizador.add_argument("--contenido", default=str(CONTENIDO))
    analizador.add_argument("--salida", default=str(SALIDA))
    analizador.add_argument("--referencia", default=str(REFERENCIA))
    analizador.add_argument("--imagenes", help="carpeta donde copiar los árboles y el MER")
    opciones = analizador.parse_args(argumentos)
    try:
        estadisticas = generar(opciones.contenido, opciones.salida, opciones.referencia,
                               opciones.imagenes)
    except ErrorContenido as error:
        print(f"Error: {error}", file=sys.stderr)
        return 1
    except (ValueError, FileNotFoundError, RuntimeError) as error:
        print(f"Error: {error}", file=sys.stderr)
        return 1
    print(f"Manual generado: {opciones.salida}")
    print(f"  Párrafos: {estadisticas['parrafos']}")
    print(f"  Títulos: {estadisticas['titulos']}")
    print(f"  Archivos de código: {estadisticas['archivos']}")
    print(f"  Líneas de código: {estadisticas['lineas_codigo']}")
    print(f"  Imágenes: {estadisticas['imagenes']}")
    print(f"  Páginas estimadas: {estadisticas['paginas_estimadas']}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
