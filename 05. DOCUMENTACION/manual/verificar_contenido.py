# revisado y aprobado por Marcos Escobar
"""Verifica contenido.md del manual de configuración antes de generar el docx.

Falla (código de salida 1) si una ruta de una directiva no existe, si a un módulo le falta la
sección de una de sus carpetas principales, si los títulos están fuera de orden, si queda código
fuente sin transcribir o transcrito dos veces, o si quedan restos del manual de EurekaBank.

Uso, desde la raíz del proyecto: python3 -B "05. DOCUMENTACION/manual/verificar_contenido.py"
"""
import re
import sys
import zipfile
from pathlib import Path

MANUAL = Path(__file__).resolve().parent
RAIZ = MANUAL.parents[1]
CONTENIDO = MANUAL / "contenido.md"
REFERENCIA = (RAIZ / "../../PARCIAL_1/CONBDD/TG.2.1. PAO202651_SOAP_JAVA_BDDNUBE_NRC36883_GR04"
              "/05. DOCUMENTACION/MANUAL_SOAP_JAVA_CONBDD_GR4.docx").resolve()

PAQUETE = "src/main/java/ec/edu/monster"
# Título de nivel 2 de cada módulo, su carpeta y las secciones que exige además de sus paquetes.
MODULOS = {
    "Servidor": ("04. SERVIDOR/WS_CONDOR_JAVA_SOAP", ["WEB-INF", "index.html"]),
    "Cliente Consola": ("04. CLICON/CONSOLE_VIAJECITOS_JAVA_SOAP", []),
    "Cliente Móvil": ("04. CLIMOV/MOV_VIAJECITOS_JAVA_SOAP", ["res"]),
    "Cliente Escritorio": ("04. CLIESC/ESC_VIAJECITOS_JAVA_SOAP", ["resources"]),
    "Cliente Web": ("04. CLIWEB/web_viajecitos_soap_java",
                    ["resources", "vista", "css", "js", "WEB-INF", "index.jsp"]),
}
NIVEL1 = ["Introducción", "Objetivos", "Marco Teórico", "Desarrollo", "Conclusiones",
          "Recomendaciones", "Referencias Bibliográficas"]
DESARROLLO = ["Base de Datos", "Servidor", "Cliente Consola", "Cliente Móvil",
              "Cliente Escritorio", "Cliente Web"]
BASE_DATOS = ["02. MER", "03. BDD"]

# Lo que no se transcribe (S2): pruebas, archivos generados, binarios, documentos y, como en la
# referencia, los íconos y dibujos de Android.
CARPETAS_EXCLUIDAS = {"target", "build", ".gradle", "pruebas", "wrapper", "node_modules", ".git",
                      ".idea", "drawable", "drawable-nodpi", "mipmap", "mipmap-anydpi-v26"}
EXTENSIONES_EXCLUIDAS = {".wsdl", ".xsd", ".png", ".jpg", ".jpeg", ".webp", ".gif", ".jar",
                         ".class", ".md"}
NOMBRES_EXCLUIDOS = {".gitkeep", ".gitignore", "gradlew", "gradlew.bat"}

RESTOS = re.compile(r"\b(eurekabank|cuentas?|movimientos?)\b", re.IGNORECASE)
RESTOS_PERMITIDOS = re.compile(r"\bcuenta regresiva\b", re.IGNORECASE)


def excluido(ruta):
    relativa = ruta.relative_to(RAIZ)
    return (any(parte in CARPETAS_EXCLUIDAS for parte in relativa.parts[:-1])
            or ruta.suffix.lower() in EXTENSIONES_EXCLUIDAS or ruta.name in NOMBRES_EXCLUIDOS)


def fuentes(carpeta):
    return sorted(p for p in carpeta.rglob("*") if p.is_file() and not excluido(p))


def subcarpetas(carpeta):
    return [p for p in carpeta.iterdir() if p.is_dir() and p.name not in CARPETAS_EXCLUIDAS]


def resolver(resto):
    """Ruta más larga del inicio de la línea que existe; lo demás son argumentos."""
    palabras = resto.split(" ")
    for fin in range(len(palabras), 0, -1):
        ruta = RAIZ / " ".join(palabras[:fin])
        if ruta.exists():
            return ruta, " ".join(palabras[fin:])
    return None, resto


def identificadores():
    """Nombres de clases del proyecto, que pueden coincidir con las palabras vigiladas."""
    nombres = set()
    for carpeta, _ in MODULOS.values():
        nombres.update(p.stem for p in (RAIZ / carpeta).rglob("*.java"))
    return nombres


def medios_referencia(errores):
    if not REFERENCIA.is_file():
        errores.append(f"No existe el manual de referencia: {REFERENCIA}")
        return set()
    with zipfile.ZipFile(REFERENCIA) as docx:
        return {n.removeprefix("word/media/") for n in docx.namelist() if n.startswith("word/media/")}


def verificar():
    errores = []
    lineas = CONTENIDO.read_text(encoding="utf-8").splitlines()
    medios = medios_referencia(errores)
    clases = identificadores()

    if not lineas or not lineas[0].startswith("@portada "):
        errores.append("La primera línea debe ser @portada")
    else:
        campos = dict(c.split("=", 1) for c in lineas[0][len("@portada "):].split("|") if "=" in c)
        if not campos.get("titulo") or not campos.get("fecha"):
            errores.append("@portada necesita titulo= y fecha=")
    if len(lineas) < 2 or lineas[1].strip() != "@indice":
        errores.append("@indice debe ir justo después de @portada")

    titulos = []            # (número de línea, nivel, texto, título de nivel 2 vigente)
    secciones = {}          # título de nivel 2 -> títulos de nivel 3, en orden
    incluidos = {}          # archivo transcrito -> línea de la directiva
    nivel_previo, h1, h2 = 0, None, None
    meres = 0

    for numero, linea in enumerate(lineas, 1):
        texto = linea.strip()
        encabezado = re.match(r"^(#{1,3}) (.+)$", texto)
        if encabezado:
            nivel, nombre = len(encabezado.group(1)), encabezado.group(2).strip()
            if nivel > nivel_previo + 1:
                errores.append(f"Línea {numero}: título de nivel {nivel} sin el nivel {nivel - 1}")
            nivel_previo = nivel
            if nivel == 1:
                h1, h2 = nombre, None
                titulos.append(nombre)
            elif nivel == 2:
                h2 = nombre
                if (h1, h2) in secciones:
                    errores.append(f"Línea {numero}: sección repetida «{nombre}»")
                secciones.setdefault((h1, h2), [])
            else:
                hijos = secciones.setdefault((h1, h2), [])
                if nombre in hijos:
                    errores.append(f"Línea {numero}: sección repetida «{nombre}» en «{h2}»")
                hijos.append(nombre)
            continue

        if texto.startswith("@"):
            directiva, _, resto = texto.partition(" ")
            if directiva in ("@portada", "@indice") and numero <= 2:
                continue
            if directiva == "@mer":
                meres += 1
                if not (RAIZ / "03. BDD/Condor_MySQL.sql").is_file():
                    errores.append(f"Línea {numero}: @mer necesita 03. BDD/Condor_MySQL.sql")
                continue
            if directiva == "@imagen":
                if resto.startswith("ref:"):
                    if medios and resto[4:] not in medios:
                        errores.append(f"Línea {numero}: la referencia no tiene la imagen {resto[4:]}")
                elif not (RAIZ / resto).is_file():
                    errores.append(f"Línea {numero}: no existe la imagen {resto}")
                continue
            if directiva not in ("@codigo", "@codigos", "@arbol", "@lista"):
                errores.append(f"Línea {numero}: directiva desconocida {directiva}")
                continue
            ruta, argumentos = resolver(resto)
            if ruta is None:
                errores.append(f"Línea {numero}: no existe {resto}")
                continue
            if directiva == "@codigo":
                if not ruta.is_file() or argumentos:
                    errores.append(f"Línea {numero}: @codigo necesita un solo archivo: {resto}")
                    continue
                archivos = [ruta]
            else:
                if not ruta.is_dir():
                    errores.append(f"Línea {numero}: {directiva} necesita una carpeta: {resto}")
                    continue
                if directiva == "@lista" and subcarpetas(ruta):
                    errores.append(f"Línea {numero}: {resto} tiene subcarpetas; use @arbol")
                if directiva == "@arbol" and not subcarpetas(ruta):
                    errores.append(f"Línea {numero}: {resto} no tiene subcarpetas; use @lista")
                if directiva != "@codigos":
                    continue
                archivos = fuentes(ruta)
                if not archivos:
                    errores.append(f"Línea {numero}: {resto} no tiene código que transcribir")
            for archivo in archivos:
                if archivo in incluidos:
                    errores.append(f"Línea {numero}: {archivo.relative_to(RAIZ)} ya se transcribió "
                                   f"en la línea {incluidos[archivo]}")
                incluidos.setdefault(archivo, numero)
            continue

        for resto in RESTOS.finditer(RESTOS_PERMITIDOS.sub("", texto)):
            if resto.group(0) not in clases:
                errores.append(f"Línea {numero}: resto del manual de EurekaBank «{resto.group(0)}»")

    if titulos != NIVEL1:
        errores.append(f"Títulos de nivel 1 fuera de orden: {titulos}")
    desarrollo = [h2 for (h1, h2) in secciones if h1 == "Desarrollo"]
    if desarrollo != DESARROLLO:
        errores.append(f"Secciones de Desarrollo fuera de orden: {desarrollo}")
    if secciones.get(("Desarrollo", "Base de Datos")) != BASE_DATOS:
        errores.append("Base de Datos debe tener 02. MER y 03. BDD, en ese orden")
    if meres != 1:
        errores.append(f"Debe haber un @mer y hay {meres}")

    for titulo, (carpeta, extras) in MODULOS.items():
        hijos = secciones.get(("Desarrollo", titulo), [])
        if not hijos or hijos[0] != "Creación" or hijos[-1] != "Ejecución":
            errores.append(f"«{titulo}» debe empezar con Creación y terminar con Ejecución")
        raiz_java = RAIZ / carpeta / PAQUETE
        esperados = sorted(p.name for p in raiz_java.iterdir()
                           if (p.is_dir() and p.name not in CARPETAS_EXCLUIDAS) or p.suffix == ".java")
        for nombre in esperados + extras:
            if nombre not in hijos:
                errores.append(f"«{titulo}» no tiene la sección «{nombre}»")
        for archivo in fuentes(RAIZ / carpeta):
            if archivo not in incluidos:
                errores.append(f"«{titulo}»: falta transcribir {archivo.relative_to(RAIZ)}")
    for archivo in fuentes(RAIZ / "03. BDD"):
        if archivo not in incluidos:
            errores.append(f"«Base de Datos»: falta transcribir {archivo.relative_to(RAIZ)}")

    return errores, len(titulos), sum(len(h) for h in secciones.values()), len(incluidos)


def main():
    errores, n1, n3, archivos = verificar()
    for error in errores:
        print(f"ERROR: {error}")
    if errores:
        print(f"{len(errores)} errores en {CONTENIDO.relative_to(RAIZ)}")
        return 1
    print(f"contenido.md correcto: {n1} títulos de nivel 1, {n3} secciones de nivel 3, "
          f"{archivos} archivos transcritos")
    return 0


if __name__ == "__main__":
    sys.exit(main())
