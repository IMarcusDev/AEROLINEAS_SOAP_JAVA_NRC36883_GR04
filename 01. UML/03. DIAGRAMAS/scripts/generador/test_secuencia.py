# revisado y aprobado por Marcos Escobar
"""Pruebas de los diagramas de secuencia (solo biblioteca estándar).

Ejecución, desde la carpeta scripts/:
    python3 -B -m unittest discover -s generador
"""

import re
import sys
import unittest
from pathlib import Path

CARPETA = Path(__file__).resolve().parent
sys.path.insert(0, str(CARPETA))

import datos_casos_uso  # noqa: E402
import datos_secuencia as datos  # noqa: E402
import render_secuencia  # noqa: E402
from test_generar import texto_docx  # noqa: E402
from vbs_comun import codigo, leer_vbs  # noqa: E402

CARPETA_SCRIPTS = CARPETA.parent
RAIZ = CARPETA.parents[3]
ECUD = RAIZ / "01. UML" / "02. ECUD" / "ECUD_JAVA_SOAP_AEROLINEAS_ESCOBAR.docx"
CLAUDE = RAIZ / "CLAUDE.md"
SERVIDOR = RAIZ / "04. SERVIDOR" / "WS_CONDOR_JAVA_SOAP" / "src" / "main" / "java" / "ec" / "edu" / "monster"
DDL = RAIZ / "03. BDD" / "Condor_MySQL.sql"

RE_PARTICIPANTE = re.compile(r'^\s*NuevoParticipante "(actor|objeto)", "([^"]+)", (\d+)$', re.M)
RE_MENSAJE = re.compile(r'^\s*NuevoMensaje "(\w+)", "([^"]+)", "([^"]+)", "((?:[^"]|"")*)", (\d+), (\d+), [\d.]+$', re.M)
RE_FRAGMENTO = re.compile(r'^\s*NuevoFragmento "(\w+)", "((?:[^"]|"")*)", (\d+), (\d+), (\d+), (\d+), [\d.]+$', re.M)
RE_REGION = re.compile(r'^\s*NuevaRegion "((?:[^"]|"")*)", (\d+), (\d+), (\d+), (\d+)$', re.M)


def declaracion_java(nombre):
    """Declaración de un método (no una llamada) con ese nombre."""
    return re.compile(r"^\s+(?!return\b|throw\b|new\b)(?:[\w<>\[\],.?]+\s+)+" + re.escape(nombre) + r"\s*\(", re.M)


def comillas(texto):
    return re.findall(r"«([^»]*)»", texto)


class PruebasSecuencia(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        cls.archivos = render_secuencia.generar()
        cls.servidor = {p.relative_to(SERVIDOR).as_posix(): p.read_text(encoding="utf-8")
                        for p in SERVIDOR.rglob("*.java")} if SERVIDOR.exists() else {}

    def scripts(self):
        for caso in datos_casos_uso.casos_principales():
            ruta = "03_secuencia/DS_{}.vbs".format(codigo(caso.nombre))
            yield caso.nombre, ruta, self.archivos[ruta]

    def test_un_script_por_cada_uno_de_los_24_casos(self):
        esperados = {"03_secuencia/DS_{}.vbs".format(codigo(c.nombre)) for c in datos_casos_uso.casos_principales()}
        self.assertEqual(len(esperados), 24)
        self.assertEqual(set(self.archivos), esperados)
        self.assertEqual([s.caso for s in datos.SECUENCIAS],
                         [c.nombre for c in datos_casos_uso.casos_principales()])
        self.assertIn("03_secuencia/DS_Iniciar_Sesion.vbs", self.archivos)

    def test_cada_script_crea_un_diagrama_de_secuencia_y_guarda_con_su_nombre(self):
        for _, ruta, texto in self.scripts():
            nombre = Path(ruta).stem
            with self.subTest(ruta=ruta):
                self.assertIn('Const NOMBRE_MODELO = "{}"'.format(nombre), texto)
                self.assertIn('Const SUBCARPETA = "03_secuencia\\"', texto)
                self.assertIn('"|Language=Java|Diagram=SequenceDiagram"', texto)
                self.assertIn("Crear(modelo.SequenceDiagrams, NOMBRE_MODELO)", texto)
                self.assertIn('modelo.Save CARPETA_SALIDA & SUBCARPETA & "{}.oom"'.format(nombre), texto)
                self.assertEqual(texto.count("modelo.Save "), 1)

    def test_emisor_y_receptor_son_lineas_de_vida_declaradas(self):
        for caso, ruta, texto in self.scripts():
            declarados = [n for _, n, _ in RE_PARTICIPANTE.findall(texto)]
            mensajes = RE_MENSAJE.findall(texto)
            with self.subTest(ruta=ruta):
                self.assertEqual(len(declarados), len(set(declarados)), "línea de vida repetida")
                self.assertEqual(len(mensajes), len(datos.mensajes(datos.secuencia(caso))))
                usados = set()
                for tipo, origen, destino, _, _, _ in mensajes:
                    self.assertIn(tipo, ("llamada", "retorno", "propio"))
                    self.assertIn(origen, declarados)
                    self.assertIn(destino, declarados)
                    usados |= {origen, destino}
                self.assertEqual(usados, set(declarados), "línea de vida sin mensajes")
                actores = [n for t, n, _ in RE_PARTICIPANTE.findall(texto) if t == "actor"]
                self.assertEqual(len(actores), 1)
                self.assertIn(datos.APP, declarados)
                self.assertEqual(declarados[0], actores[0], "el actor va en la primera columna")

    def test_cada_llamada_tiene_un_retorno_despues(self):
        for _, ruta, texto in self.scripts():
            mensajes = RE_MENSAJE.findall(texto)
            with self.subTest(ruta=ruta):
                for i, (tipo, origen, destino, texto_msj, _, _) in enumerate(mensajes):
                    if tipo == "propio":
                        self.assertEqual(origen, destino)
                        continue
                    self.assertNotEqual(origen, destino)
                    if tipo == "llamada":
                        self.assertTrue(any(t == "retorno" and o == destino and d == origen
                                            for t, o, d, _, _, _ in mensajes[i + 1:]),
                                        "llamada sin retorno: " + texto_msj)

    def test_mensajes_numerados_en_orden_y_con_altura_decreciente(self):
        for _, ruta, texto in self.scripts():
            mensajes = RE_MENSAJE.findall(texto)
            with self.subTest(ruta=ruta):
                self.assertTrue(8 <= len(mensajes) <= 30, len(mensajes))
                numeros = [int(m[4]) for m in mensajes]
                filas = [int(m[5]) for m in mensajes]
                self.assertEqual(numeros, list(range(1, len(mensajes) + 1)))
                self.assertEqual(filas, sorted(set(filas)), "dos mensajes en la misma fila o fuera de orden")
                self.assertIn('m.ControlFlow = "R"', texto)
                self.assertIn("Y_PRIMER_MENSAJE - fila * ALTO_FILA", texto)

    def test_fragmentos_alt_u_opt_con_condicion_y_aviso_manual(self):
        for caso, ruta, texto in self.scripts():
            fragmentos = RE_FRAGMENTO.findall(texto)
            esperados = [p for p in datos.secuencia(caso).pasos if isinstance(p, datos.Fragmento)]
            with self.subTest(ruta=ruta):
                self.assertTrue(fragmentos, "sin fragmentos alt u opt")
                self.assertEqual(len(fragmentos), len(esperados))
                self.assertEqual(len(RE_REGION.findall(texto)), sum(len(f.regiones) - 1 for f in esperados))
                for tipo, condicion, inicio, fin, primero, ultimo in fragmentos:
                    self.assertIn(tipo, ("alt", "opt"))
                    self.assertTrue(condicion.strip())
                    self.assertLessEqual(int(inicio), int(fin))
                    self.assertLessEqual(int(primero), int(ultimo))
                for f in esperados:
                    if f.tipo == "opt":
                        self.assertEqual(len(f.regiones), 1)
                self.assertIn('Aviso "Agregue el fragmento " & tipo & " a mano: " & condicion & rango', texto)

    def test_clases_y_metodos_existen_en_el_servidor(self):
        if not self.servidor:
            self.skipTest("No está el código del servidor: " + str(SERVIDOR))
        dto = {Path(r).stem for r in self.servidor if r.startswith("modelos/dto/")}
        for s in datos.SECUENCIAS:
            for m in datos.mensajes(s):
                with self.subTest(caso=s.caso, mensaje=m.texto):
                    for n in (m.origen, m.destino):
                        java = datos.PARTICIPANTES[n].java
                        if java:
                            self.assertIn(java, self.servidor, "no existe " + java)
                            self.assertEqual(Path(java).stem, n)
                    destino = datos.PARTICIPANTES[m.destino]
                    llamada = re.match(r"^(\w+)\(", m.texto)
                    if m.tipo in ("llamada", "propio") and destino.java and llamada:
                        self.assertRegex(self.servidor[destino.java], declaracion_java(llamada.group(1)),
                                         "{} no declara {}".format(m.destino, llamada.group(1)))
                    for clase in re.findall(r"\b\w+DTO\b", m.texto):
                        self.assertIn(clase, dto)

    def test_operacion_del_servicio_web_viene_del_cliente(self):
        for s in datos.SECUENCIAS:
            for m in datos.mensajes(s):
                if m.tipo == "llamada" and datos.PARTICIPANTES[m.destino].java.startswith("ws/") \
                        and m.destino != "RespuestaSoap":
                    with self.subTest(caso=s.caso, mensaje=m.texto):
                        self.assertEqual(m.origen, datos.APP)
                if m.destino == datos.BD and m.tipo == "llamada":
                    with self.subTest(caso=s.caso, mensaje=m.texto):
                        self.assertTrue(datos.PARTICIPANTES[m.origen].java.startswith("modelos/repositorios/"))
                if datos.OSRM in (m.origen, m.destino):
                    with self.subTest(caso=s.caso, mensaje=m.texto):
                        self.assertIn(datos.APP, (m.origen, m.destino), "OSRM lo consulta el cliente")
                if datos.FRANKFURTER in (m.origen, m.destino):
                    with self.subTest(caso=s.caso, mensaje=m.texto):
                        self.assertIn("ConversionService", (m.origen, m.destino), "Frankfurter lo consulta el servidor")

    def test_tablas_existen_y_las_usa_un_repositorio(self):
        if not DDL.exists() or not self.servidor:
            self.skipTest("Falta el DDL o el código del servidor")
        tablas = set(re.findall(r"CREATE TABLE (\w+)", DDL.read_text(encoding="utf-8")))
        self.assertIn("RETENCIONES_ASIENTO", tablas)
        repositorios = "\n".join(t for r, t in self.servidor.items() if r.startswith("modelos/repositorios/"))
        for s in datos.SECUENCIAS:
            for m in datos.mensajes(s):
                if datos.BD not in (m.origen, m.destino):
                    continue
                with self.subTest(caso=s.caso, mensaje=m.texto):
                    if m.tipo == "llamada":
                        nombradas = [p for p in re.findall(r"\b[A-Z][A-Z_]{3,}\b", m.texto) if p in tablas]
                        self.assertTrue(nombradas, "la consulta no nombra una tabla del DDL")
                    for t in re.findall(r"\b[A-Z][A-Z_]{3,}\b", m.texto):
                        if t in tablas:
                            self.assertIn(t, repositorios)

    def test_mensajes_entre_comillas_salen_del_ecud_del_codigo_o_de_claude_md(self):
        if not ECUD.exists() or not self.servidor or not CLAUDE.exists():
            self.skipTest("Falta el ECUD, el código del servidor o CLAUDE.md")
        fuentes = "\n".join(texto_docx(ECUD)) + "\n".join(self.servidor.values()) + CLAUDE.read_text(encoding="utf-8")
        for caso, ruta, texto in self.scripts():
            citas = []
            for _, _, _, t, _, _ in RE_MENSAJE.findall(texto):
                citas += comillas(t)
            for _, condicion, _, _, _, _ in RE_FRAGMENTO.findall(texto):
                citas += comillas(condicion)
            with self.subTest(ruta=ruta):
                for cita in citas:
                    for parte in re.split(r"<[^>]*>", cita):
                        if parte.strip():
                            self.assertIn(parte.strip(), fuentes, "«{}» no está en las fuentes".format(cita))

    def test_cada_caso_del_ecud_muestra_un_mensaje_de_su_flujo_alternativo(self):
        if not ECUD.exists():
            self.skipTest("No está el ECUD: " + str(ECUD))
        lineas = texto_docx(ECUD)
        alternos = {}
        actual = None
        en_alterno = False
        for i, linea in enumerate(lineas):
            if linea == "Nombre Caso de Uso:":
                actual, en_alterno = lineas[i + 1], False
                alternos[actual] = set()
            elif actual and linea == "Flujo Alternativo":
                en_alterno = True
            elif actual and (linea.startswith("Casos de uso") or linea == "Flujo básico"):
                en_alterno = False
            elif en_alterno:
                alternos[actual] |= set(comillas(linea))
        for c in datos_casos_uso.CASOS_ECUD:
            texto = self.archivos["03_secuencia/DS_{}.vbs".format(codigo(c.nombre))]
            citas = set(comillas(texto))
            with self.subTest(caso=c.nombre):
                self.assertTrue(alternos[c.nombre], "el ECUD no tiene mensajes alternos")
                self.assertTrue(citas & alternos[c.nombre],
                                "ningún mensaje del flujo alternativo: {}".format(sorted(alternos[c.nombre])))

    def test_api_extra_declarada(self):
        self.assertEqual(render_secuencia.API_EXTRA, {"Size"})
        self.assertEqual(render_secuencia.CONSTANTES_EXTRA, set())
        for _, ruta, texto in self.scripts():
            with self.subTest(ruta=ruta):
                self.assertIn('hay = fr.HasAttribute("Size")', texto)

    def test_textos_validos_en_windows_1252(self):
        for _, ruta, texto in self.scripts():
            with self.subTest(ruta=ruta):
                texto.encode("cp1252")

    def test_archivos_de_secuencia_estan_al_dia(self):
        for _, ruta, texto in self.scripts():
            archivo = CARPETA_SCRIPTS / ruta
            with self.subTest(ruta=ruta):
                self.assertTrue(archivo.exists(), "falta generar " + ruta)
                self.assertTrue(archivo.read_bytes().startswith(b"\xff\xfe"))
                self.assertEqual(leer_vbs(archivo).replace("\r\n", "\n"), texto)
        en_carpeta = {p.relative_to(CARPETA_SCRIPTS).as_posix() for p in (CARPETA_SCRIPTS / "03_secuencia").glob("*")} \
            if (CARPETA_SCRIPTS / "03_secuencia").exists() else set()
        self.assertEqual(en_carpeta, set(self.archivos))


if __name__ == "__main__":
    unittest.main()
