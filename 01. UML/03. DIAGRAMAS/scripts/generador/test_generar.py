# revisado y aprobado por Marcos Escobar
"""Pruebas del generador de scripts de PowerDesigner (solo biblioteca estándar).

Ejecución, desde la raíz del repositorio:
    python3 -B -m unittest discover -s "01. UML/03. DIAGRAMAS/scripts/generador" -v
"""

import html
import re
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

CARPETA = Path(__file__).resolve().parent
sys.path.insert(0, str(CARPETA))

import datos_casos_uso as datos  # noqa: E402
import generar  # noqa: E402
from vbs_comun import FIRMA_VBS, codigo, leer_vbs  # noqa: E402

CARPETA_SCRIPTS = CARPETA.parent
RAIZ = CARPETA.parents[3]
ECUD = RAIZ / "01. UML" / "02. ECUD" / "ECUD_JAVA_SOAP_AEROLINEAS_ESCOBAR.docx"
CLAUDE = RAIZ / "CLAUDE.md"
TAREA = RAIZ / "odd" / "tasks" / "diagramas-powerdesigner.md"

# Miembros verificados en la nota L3 (documentación y XML de los .oom de PowerDesigner 16.5).
API_L3 = {
    "Save", "Close", "CreateNew", "CreateObject", "AttachObject", "AttachLinkObject",
    "AutoLayoutWithOptions", "Position", "HasAttribute", "Attributes", "Operations", "Parameters",
    "DataType", "ReturnType", "Object1", "Object2", "ArchitectureAreas",
    "UseCaseDiagrams", "Actors", "UseCases", "UseCaseAssociations", "Dependencies", "Stereotype",
    "ActivityDiagrams", "Activities", "Starts", "Ends", "Decisions", "Flows", "ConditionAlias",
    "OrganizationUnits", "OrganizationUnit",
    "SequenceDiagrams", "Objects", "Messages", "ControlFlow", "InteractionFragments", "FragmentType",
    "Regions", "Condition",
    "Classes", "Interfaces", "Packages", "Associations", "RoleAMultiplicity", "RoleBMultiplicity",
    "Realizations",
    "ApplicationArchitectureDiagrams", "EnterpriseApplications", "ApplicationServices",
    "ApplicationLinks", "Components", "Forms",
    "SourceSymbol", "DestinationSymbol", "Object",
}
# Fuera de L3: se usan solo dentro de procedimientos con On Error Resume Next y aviso en Output.
API_DEFENSIVA = {"DefaultDiagram", "Generalizations", "ClassDiagrams", "Name", "Code"}
# Objetos propios de VBScript (Err, Scripting.Dictionary y Scripting.FileSystemObject).
RUNTIME = {"Number", "Description", "Clear", "Exists", "Add", "Remove", "Item",
           "FolderExists", "GetParentFolderName", "CreateFolder"}
CONSTANTES_L3 = {"PdOOM.cls_Model"}
CONSTANTES_DEFENSIVAS = {"PdEAM.cls_Model"}

FUNCIONES_GLOBALES = {"CreateModel", "CreateObject", "NewPoint", "Output", "ChrW", "Replace", "Mid", "Len",
                      "Left", "Right"}
PALABRAS_CLAVE = {"Dim", "Set", "If", "Else", "ElseIf", "End", "Exit", "For", "Next", "Do", "Loop", "With",
                  "Select", "Case", "On", "Const", "Sub", "Function", "Call", "While", "Wend"}


def quitar_cadenas_y_comentarios(linea):
    """Devuelve la línea sin el contenido de las cadenas ni el comentario final."""
    resultado = []
    en_cadena = False
    for c in linea:
        if c == '"':
            en_cadena = not en_cadena
            resultado.append('""' if not en_cadena else "")
            continue
        if en_cadena:
            continue
        if c == "'":
            break
        resultado.append(c)
    return "".join(resultado).rstrip()


def texto_docx(ruta):
    with zipfile.ZipFile(ruta) as z:
        xml = z.read("word/document.xml").decode("utf-8")
    xml = xml.replace("</w:p>", "\n")
    texto = html.unescape(re.sub(r"<[^>]*>", "", xml))
    return [linea.strip() for linea in texto.split("\n") if linea.strip()]


def secciones_ecud(lineas):
    """{nombre: {identificador, rqf, incluidos, extendidos}} de cada especificación."""
    secciones = {}
    rqf = ""
    actual = None
    for i, linea in enumerate(lineas):
        m = re.search(r"que da cumplimiento al requisito (RQF-\d+)", linea)
        if m:
            rqf = m.group(1)
        if linea == "Nombre Caso de Uso:":
            actual = {"rqf": rqf, "identificador": "", "incluidos": "", "extendidos": ""}
            secciones[lineas[i + 1]] = actual
        elif actual is not None and linea == "Identificador:":
            actual["identificador"] = lineas[i + 1]
        elif actual is not None and linea.startswith("Casos de uso incluidos:"):
            actual["incluidos"] = linea
        elif actual is not None and linea.startswith("Casos de uso extendidos:"):
            actual["extendidos"] = linea
    return secciones


def procedimientos(lineas):
    """[(nombre, primera línea, última línea)] de cada Sub o Function."""
    resultado = []
    inicio = None
    nombre = None
    for i, linea in enumerate(lineas):
        codigo_linea = quitar_cadenas_y_comentarios(linea).strip()
        m = re.match(r"^(?:Public |Private )?(?:Sub|Function) (\w+)", codigo_linea)
        if m:
            inicio, nombre = i, m.group(1)
        elif re.match(r"^End (Sub|Function)$", codigo_linea):
            resultado.append((nombre, inicio, i))
            inicio = nombre = None
    return resultado


class PruebasGenerador(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        cls.archivos = generar.generar_todo()
        cls.casos_uso = {r: t for r, t in cls.archivos.items() if r.startswith("01_casos_uso/")}

    def test_genera_general_y_un_script_por_caso(self):
        self.assertEqual(len(datos.casos_principales()), 24)
        esperados = {"01_casos_uso/CU_Sistema_General.vbs"}
        esperados |= {"01_casos_uso/CU_{}.vbs".format(codigo(c.nombre)) for c in datos.casos_principales()}
        self.assertEqual(set(self.casos_uso), esperados)
        self.assertEqual(len(self.casos_uso), 25)
        self.assertIn("00_sondeo.vbs", self.archivos)
        self.assertIn("01_casos_uso/CU_Iniciar_Sesion.vbs", self.casos_uso)

    def test_cada_script_guarda_con_su_nombre(self):
        for ruta, texto in self.casos_uso.items():
            nombre = Path(ruta).stem
            with self.subTest(ruta=ruta):
                self.assertIn('Const NOMBRE_MODELO = "{}"'.format(nombre), texto)
                self.assertIn('modelo.Save CARPETA_SALIDA & SUBCARPETA & "{}.oom"'.format(nombre), texto)
                self.assertIn("AutoLayoutWithOptions 2", texto)
                self.assertIn("InteractiveMode = im_Batch", texto)
                self.assertIn("ValidationMode = True", texto)
                self.assertIn('Const CARPETA_SALIDA = "C:\\Viajecitos\\diagramas\\"', texto)

    def test_general_tiene_todos_los_actores_y_casos(self):
        texto = self.casos_uso["01_casos_uso/CU_Sistema_General.vbs"]
        for a in datos.ACTORES:
            self.assertIn('NuevoActor "{}"'.format(a.nombre), texto)
        for c in datos.casos_principales():
            self.assertIn('NuevoCaso "{}"'.format(c.nombre), texto)
        for c in datos.CASOS_SECUNDARIOS:
            self.assertNotIn('NuevoCaso "{}"'.format(c.nombre), texto)

    def test_destinos_de_las_relaciones_existen(self):
        casos = {c.nombre for c in datos.todos_los_casos()}
        actores = {a.nombre for a in datos.ACTORES}
        self.assertEqual(len(casos), len(datos.todos_los_casos()), "hay casos repetidos")
        for r in datos.RELACIONES:
            self.assertIn(r.tipo, ("include", "extend"))
            self.assertIn(r.origen, casos)
            self.assertIn(r.destino, casos)
            self.assertNotEqual(r.origen, r.destino)
        for a in datos.ASOCIACIONES:
            self.assertIn(a.actor, actores)
            self.assertIn(a.caso, casos)
        for h, p in datos.GENERALIZACIONES:
            self.assertIn(h, actores)
            self.assertIn(p, actores)
        for c in datos.CASOS_SECUNDARIOS:
            self.assertIn(c.ver_en, {p.nombre for p in datos.casos_principales()})

    def test_cada_enlace_usa_objetos_creados_en_el_mismo_script(self):
        for ruta, texto in self.archivos.items():
            if not ruta.startswith("01_casos_uso/"):
                continue
            creados = set(re.findall(r'^\s*Nuevo(?:Actor|Caso) "([^"]+)"', texto, re.M))
            with self.subTest(ruta=ruta):
                for a, b in re.findall(r'^\s*(?:Asociar|Generalizar) "([^"]+)", "([^"]+)"', texto, re.M):
                    self.assertIn(a, creados)
                    self.assertIn(b, creados)
                for _, a, b in re.findall(r'^\s*Relacionar "(\w+)", "([^"]+)", "([^"]+)"', texto, re.M):
                    self.assertIn(a, creados)
                    self.assertIn(b, creados)
                self.assertEqual(len(creados), len(re.findall(r'^\s*Nuevo(?:Actor|Caso) ', texto, re.M)))

    def test_diagrama_individual_incluye_casos_relacionados(self):
        # revisado y aprobado por Marcos Escobar
        texto = self.casos_uso["01_casos_uso/CU_Iniciar_Sesion.vbs"]
        self.assertIn('NuevoCaso "Cerrar Sesión"', texto)
        self.assertIn('Relacionar "include", "Iniciar Sesión", "Generar Respuesta Estructurada"', texto)

    def test_explosiones_iguales_al_ers(self):
        # revisado y aprobado por Marcos Escobar
        texto = self.casos_uso["01_casos_uso/CU_Comprar_Boleto.vbs"]
        for n in ("Reservar Vuelo", "Elegir Forma de Pago", "Seleccionar Asiento", "Validar Token",
                  "Consultar Tipo de Cambio", "Generar y Consultar Factura",
                  "Generar Tabla de Amortización"):
            self.assertIn('NuevoCaso "{}"'.format(n), texto)
        self.assertNotIn('NuevoCaso "Generar Respuesta Estructurada"', texto)
        self.assertIn('Asociar "Cliente", "Reservar Vuelo"', texto)
        self.assertIn('Asociar "Servicio de tipos de cambio", "Consultar Tipo de Cambio"', texto)
        self.assertIn('Relacionar "extend", "Generar Tabla de Amortización", "Elegir Forma de Pago"', texto)
        oficinas = self.casos_uso["01_casos_uso/CU_Gestionar_Oficinas.vbs"]
        self.assertIn('Asociar "Empleado", "Listar Oficinas"', oficinas)
        self.assertIn('Relacionar "include", "Listar Oficinas", "Validar Token"', oficinas)
        self.assertIn('Relacionar "extend", "Registrar Oficina", "Listar Oficinas"', oficinas)
        self.assertNotIn('NuevoCaso "Gestionar Oficinas"', oficinas)

    def test_nombres_iguales_al_ecud(self):
        if not ECUD.exists():
            self.skipTest("No está el ECUD: " + str(ECUD))
        secciones = secciones_ecud(texto_docx(ECUD))
        self.assertEqual(set(secciones), {c.nombre for c in datos.CASOS_ECUD})
        for c in datos.CASOS_ECUD:
            with self.subTest(caso=c.nombre):
                self.assertEqual(secciones[c.nombre]["identificador"], c.identificador)
                self.assertEqual(secciones[c.nombre]["rqf"], c.rqf)

    def test_include_y_extend_iguales_al_ecud(self):
        if not ECUD.exists():
            self.skipTest("No está el ECUD: " + str(ECUD))
        secciones = secciones_ecud(texto_docx(ECUD))
        principales_ecud = {c.nombre for c in datos.CASOS_ECUD}
        for r in datos.RELACIONES:
            if not r.fuente.startswith("ECUD"):
                continue
            ident = r.fuente
            seccion = next(s for s in secciones.values() if s["identificador"] == ident)
            with self.subTest(relacion=r):
                if r.tipo == "include":
                    self.assertIn(r.destino, seccion["incluidos"])
                else:
                    caso_seccion = next(c.nombre for c in datos.CASOS_ECUD if c.identificador == ident)
                    if caso_seccion == r.destino:
                        buscados = [r.origen]
                    elif caso_seccion == r.origen:
                        buscados = [r.destino]
                    else:
                        buscados = [r.origen, r.destino]
                    for n in buscados:
                        self.assertIn(datos.ALIAS_ECUD.get(n, n), seccion["extendidos"])
        # Cada caso del ECUD nombrado en una línea «incluidos» está en los datos.
        for nombre, s in secciones.items():
            for otro in principales_ecud - {nombre}:
                if otro in s["incluidos"]:
                    with self.subTest(base=nombre, incluido=otro):
                        self.assertTrue(any(r.tipo == "include" and r.origen == nombre and r.destino == otro
                                            for r in datos.RELACIONES))

    def test_casos_del_carrito_iguales_a_claude_md(self):
        if not CLAUDE.exists():
            self.skipTest("No está CLAUDE.md")
        texto = CLAUDE.read_text(encoding="utf-8")
        self.assertEqual(len(datos.CASOS_CARRITO), 7)
        for c in datos.CASOS_CARRITO:
            self.assertIn(c.nombre, texto)

    def test_api_solo_de_la_lista_permitida(self):
        extra, constantes_extra = generar.api_extra()
        permitidos = API_L3 | API_DEFENSIVA | RUNTIME | extra
        for ruta, texto in self.archivos.items():
            codigo_vbs = "\n".join(quitar_cadenas_y_comentarios(l) for l in texto.split("\n"))
            constantes = set(re.findall(r"\bPd\w+\.cls_\w+", codigo_vbs))
            with self.subTest(ruta=ruta):
                self.assertLessEqual(constantes, CONSTANTES_L3 | CONSTANTES_DEFENSIVAS | constantes_extra)
                sin_constantes = re.sub(r"\bPd\w+\.cls_\w+", "", codigo_vbs)
                miembros = set(re.findall(r"\.([A-Za-z_]\w*)", sin_constantes))
                self.assertLessEqual(miembros, permitidos, miembros - permitidos)

    def test_api_de_powerdesigner_siempre_con_manejo_de_errores(self):
        pd = API_L3 | API_DEFENSIVA | generar.api_extra()[0]
        for ruta, texto in self.archivos.items():
            lineas = texto.split("\n")
            procs = procedimientos(lineas)
            for i, linea in enumerate(lineas):
                codigo_linea = quitar_cadenas_y_comentarios(linea)
                usados = set(re.findall(r"\.([A-Za-z_]\w*)", re.sub(r"\bPd\w+\.cls_\w+", "", codigo_linea)))
                if not usados & pd and "CreateModel(" not in codigo_linea and "NewPoint(" not in codigo_linea:
                    continue
                with self.subTest(ruta=ruta, linea=i + 1):
                    proc = [p for p in procs if p[1] < i < p[2]]
                    self.assertTrue(proc, "llamada fuera de un procedimiento: " + linea)
                    _, inicio, _ = proc[0]
                    self.assertTrue(any("On Error Resume Next" in l for l in lineas[inicio:i]),
                                    "sin On Error Resume Next antes de: " + linea)

    def test_lista_l3_esta_en_la_tarea(self):
        if not TAREA.exists():
            self.skipTest("No está la nota de la tarea")
        texto = TAREA.read_text(encoding="utf-8")
        l3 = texto[texto.index("- L3"):]
        for nombre in API_L3:
            self.assertRegex(l3, r"\b{}\b".format(nombre))
        self.assertIn("PdOOM.cls_Model", l3)

    def test_sintaxis_vbscript(self):
        aperturas = {"Sub": "Sub", "Function": "Function", "With": "With", "Select": "Select"}
        for ruta, texto in self.archivos.items():
            lineas = texto.split("\n")
            definidos = {p[0] for p in procedimientos(lineas)}
            pila = []
            for n, linea in enumerate(lineas, 1):
                donde = "{}:{}".format(ruta, n)
                self.assertEqual(linea, linea.rstrip(), "espacio al final en " + donde)
                self.assertNotIn("\t", linea, donde)
                self.assertEqual(linea.count('"') % 2, 0, "comillas sin cerrar en " + donde)
                self.assertFalse(re.search(r"[\x00-\x08\x0b-\x1f]", linea), donde)
                c = quitar_cadenas_y_comentarios(linea).strip()
                if not c:
                    continue
                self.assertTrue(c.isascii(), "código no ASCII en " + donde)
                self.assertNotIn(";", c, donde)
                self.assertFalse(c.endswith(" _"), "continuación de línea en " + donde)
                m = re.match(r"^(?:Public |Private )?(Sub|Function) \w+", c)
                fin = re.match(r"^End (Sub|Function|If|With|Select)$", c)
                if m:
                    pila.append(m.group(1))
                elif fin:
                    self.assertTrue(pila, "End sin apertura en " + donde)
                    self.assertEqual(pila.pop(), fin.group(1), donde)
                elif re.match(r"^If\b.*\bThen$", c):
                    pila.append("If")
                elif re.match(r"^(Else|ElseIf\b.*\bThen)$", c):
                    self.assertEqual(pila[-1], "If", donde)
                elif re.match(r"^With\b", c):
                    pila.append(aperturas["With"])
                elif re.match(r"^Select Case\b", c):
                    pila.append("Select")
                elif re.match(r"^For\b", c):
                    pila.append("For")
                elif c == "Next":
                    self.assertEqual(pila.pop(), "For", donde)
                elif c.startswith("Case"):
                    self.assertEqual(pila[-1], "Select", donde)
                # Una sentencia que empieza con un nombre y no es asignación es una llamada.
                primera = re.match(r"^([A-Za-z_]\w*)\b(.*)$", c)
                if primera and primera.group(1) not in PALABRAS_CLAVE and not re.match(r"^\s*=", primera.group(2)) \
                        and "." not in primera.group(1) and not primera.group(2).startswith("."):
                    self.assertIn(primera.group(1), definidos | FUNCIONES_GLOBALES, "llamada desconocida en " + donde)
                for llamada in re.findall(r"=\s*([A-Za-z_]\w*)\(", c):
                    self.assertIn(llamada, definidos | FUNCIONES_GLOBALES, "función desconocida en " + donde)
            self.assertEqual(pila, [], "bloques sin cerrar en " + ruta)

    def test_archivos_del_repositorio_estan_al_dia(self):
        for ruta, texto in self.archivos.items():
            archivo = CARPETA_SCRIPTS / ruta
            with self.subTest(ruta=ruta):
                self.assertTrue(archivo.exists(), "falta generar " + ruta)
                datos_archivo = archivo.read_bytes()
                self.assertTrue(datos_archivo.startswith(b"\xff\xfe"), "no es UTF-16 LE con BOM")
                contenido = leer_vbs(archivo)
                self.assertNotIn("\r\n", contenido.replace("\r\n", ""), "fin de línea mixto")
                self.assertEqual(contenido.replace("\r\n", "\n"), texto)
                self.assertTrue(contenido.startswith(FIRMA_VBS))
        generados = {str(p.relative_to(CARPETA_SCRIPTS)).replace("\\", "/")
                     for p in CARPETA_SCRIPTS.rglob("*.vbs")}
        self.assertEqual(generados, set(self.archivos), "hay .vbs que el generador ya no produce")

    def test_firma_en_los_archivos_python(self):
        for py in CARPETA.glob("*.py"):
            self.assertEqual(py.read_text(encoding="utf-8").split("\n")[0],
                             "# revisado y aprobado por Marcos Escobar", py.name)

    def test_codigo_sin_tildes(self):
        self.assertEqual(codigo("Iniciar Sesión"), "Iniciar_Sesion")
        self.assertEqual(codigo("Generar Tabla de Amortización"), "Generar_Tabla_de_Amortizacion")
        self.assertEqual(codigo("Leer QR con la cámara"), "Leer_QR_con_la_camara")

    def test_escribe_en_las_dos_codificaciones(self):
        for codificacion in ("utf-16", "cp1252"):
            with tempfile.TemporaryDirectory() as tmp:
                escritos = generar.escribir(tmp, codificacion)
                self.assertEqual(len(escritos), len(self.archivos))
                ruta = Path(tmp) / "01_casos_uso" / "CU_Iniciar_Sesion.vbs"
                self.assertIn("Iniciar Sesión", leer_vbs(ruta))
                self.assertIn(b"\r\n" if codificacion == "cp1252" else "\r\n".encode("utf-16-le"),
                              ruta.read_bytes())


if __name__ == "__main__":
    unittest.main()
