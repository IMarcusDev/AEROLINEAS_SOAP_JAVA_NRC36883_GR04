# revisado y aprobado por Marcos Escobar
"""Pruebas de los diagramas de actividad (solo biblioteca estándar).

Ejecución, desde la carpeta scripts/:
    python3 -B -m unittest discover -s generador -p "test_actividad.py" -v

Las pruebas leen el grafo desde los .vbs generados (las llamadas NuevoCarril, NuevoInicio,
NuevaActividad, NuevaDecision, NuevoFin y Fluir), no desde los datos, para comprobar lo que
PowerDesigner recibirá.
"""

import html
import re
import sys
import unittest
import zipfile
from pathlib import Path

CARPETA = Path(__file__).resolve().parent
sys.path.insert(0, str(CARPETA))

import datos_actividad  # noqa: E402
import datos_casos_uso  # noqa: E402
import render_actividad  # noqa: E402
from vbs_comun import codigo  # noqa: E402

RAIZ = CARPETA.parents[3]
ECUD = RAIZ / "01. UML" / "02. ECUD" / "ECUD_JAVA_SOAP_AEROLINEAS_ESCOBAR.docx"
CLAUDE = RAIZ / "CLAUDE.md"
SERVIDOR = RAIZ / "04. SERVIDOR" / "WS_CONDOR_JAVA_SOAP" / "src" / "main" / "java"

CADENA = r'"((?:[^"]|"")*)"'
NODO = re.compile(r"^\s*(NuevoInicio|NuevaActividad|NuevaDecision|NuevoFin) {0}, {0}, {0}$".format(CADENA), re.M)
CARRIL = re.compile(r"^\s*NuevoCarril {}$".format(CADENA), re.M)
FLUJO = re.compile(r"^\s*Fluir {0}, {0}, {0}$".format(CADENA), re.M)
TIPO = {"NuevoInicio": "inicio", "NuevaActividad": "actividad", "NuevaDecision": "decision", "NuevoFin": "fin"}
MAXIMO_SIN_MENSAJES = 70
MAXIMO_NOMBRE = 254


def _texto(valor):
    return valor.replace('""', '"')


def grafo(texto):
    """(carriles, {id: (tipo, nombre, carril)}, [(origen, destino, condición)]) de un script."""
    carriles = [_texto(c) for c in CARRIL.findall(texto)]
    nodos = {}
    for creador, clave, nombre, carril in NODO.findall(texto):
        if clave in nodos:
            raise AssertionError("nodo repetido: " + clave)
        nodos[clave] = (TIPO[creador], _texto(nombre), _texto(carril))
    flujos = [(o, d, _texto(c)) for o, d, c in FLUJO.findall(texto)]
    return carriles, nodos, flujos


def alcanzables(inicio, aristas):
    vistos, pendientes = {inicio}, [inicio]
    while pendientes:
        actual = pendientes.pop()
        for siguiente in aristas.get(actual, ()):
            if siguiente not in vistos:
                vistos.add(siguiente)
                pendientes.append(siguiente)
    return vistos


def mensajes(nombre):
    return re.findall("«([^»]+)»", nombre)


def texto_docx(ruta):
    with zipfile.ZipFile(ruta) as z:
        xml = z.read("word/document.xml").decode("utf-8")
    return html.unescape(re.sub(r"<[^>]*>", "", xml.replace("</w:p>", "\n")))


def seccion_ecud(texto, nombre):
    """Texto de la especificación del caso, desde su nombre hasta la siguiente."""
    partes = texto.split("Nombre Caso de Uso:")
    for parte in partes[1:]:
        if parte.strip().split("\n")[0].strip() == nombre:
            return parte
    raise KeyError(nombre)


class PruebasActividad(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        cls.archivos = render_actividad.generar()
        cls.grafos = {ruta: grafo(texto) for ruta, texto in cls.archivos.items()}

    def _caso(self, ruta):
        return next(c for c in datos_casos_uso.casos_principales()
                    if ruta == "02_actividad/DA_{}.vbs".format(codigo(c.nombre)))

    def test_un_script_por_cada_uno_de_los_24_casos(self):
        casos = datos_casos_uso.casos_principales()
        self.assertEqual(len(casos), 24)
        esperados = {"02_actividad/DA_{}.vbs".format(codigo(c.nombre)) for c in casos}
        self.assertEqual(set(self.archivos), esperados)
        self.assertIn("02_actividad/DA_Iniciar_Sesion.vbs", self.archivos)
        self.assertIn("02_actividad/DA_Mis_viajes.vbs", self.archivos)
        self.assertEqual({d.caso for d in datos_actividad.DIAGRAMAS}, {c.nombre for c in casos})
        self.assertEqual(len(datos_actividad.DIAGRAMAS), 24)

    def test_cada_script_crea_un_diagrama_de_actividad_y_lo_guarda(self):
        for ruta, texto in self.archivos.items():
            nombre = Path(ruta).stem
            caso = self._caso(ruta)
            with self.subTest(ruta=ruta):
                self.assertIn('Const NOMBRE_MODELO = "{}"'.format(nombre), texto)
                self.assertIn('Const SUBCARPETA = "02_actividad\\"', texto)
                self.assertIn('modelo.Save CARPETA_SALIDA & SUBCARPETA & "{}.oom"'.format(nombre), texto)
                self.assertIn('"|Language=Java|Diagram=ActivityDiagram"', texto)
                self.assertIn("Crear(modelo.ActivityDiagrams, NOMBRE_MODELO)", texto)
                self.assertIn("' Diagrama de actividad «{}»".format(caso.nombre), texto)
                if caso.identificador:
                    self.assertIn("' Origen: {} ({})".format(caso.identificador, caso.rqf), texto)

    def test_un_inicio_y_al_menos_un_final(self):
        for ruta, (_, nodos, flujos) in self.grafos.items():
            tipos = [t for t, _, _ in nodos.values()]
            with self.subTest(ruta=ruta):
                self.assertEqual(tipos.count("inicio"), 1)
                self.assertGreaterEqual(tipos.count("fin"), 1)
                self.assertGreaterEqual(tipos.count("actividad"), 3)
                self.assertGreaterEqual(tipos.count("decision"), 1, "sin flujos alternativos")
                inicio = next(k for k, v in nodos.items() if v[0] == "inicio")
                self.assertFalse([f for f in flujos if f[1] == inicio], "el inicio tiene flujos de entrada")
                for k, (t, _, _) in nodos.items():
                    if t == "fin":
                        self.assertFalse([f for f in flujos if f[0] == k], "el final {} tiene salidas".format(k))

    def test_flujos_unen_nodos_creados_y_no_se_repiten(self):
        for ruta, (_, nodos, flujos) in self.grafos.items():
            with self.subTest(ruta=ruta):
                for o, d, _ in flujos:
                    self.assertIn(o, nodos)
                    self.assertIn(d, nodos)
                    self.assertNotEqual(o, d)
                pares = [(o, d) for o, d, _ in flujos]
                self.assertEqual(len(pares), len(set(pares)), "flujo repetido")

    def test_cada_decision_tiene_dos_salidas_con_condicion(self):
        for ruta, (_, nodos, flujos) in self.grafos.items():
            for k, (t, nombre, _) in nodos.items():
                salidas = [f for f in flujos if f[0] == k]
                with self.subTest(ruta=ruta, nodo=k):
                    if t == "decision":
                        self.assertTrue(nombre.startswith("¿") and nombre.endswith("?"), nombre)
                        self.assertGreaterEqual(len(salidas), 2)
                        condiciones = [c for _, _, c in salidas]
                        self.assertTrue(all(condiciones), "salida sin condición")
                        self.assertEqual(len(condiciones), len(set(condiciones)), "condiciones repetidas")
                    elif t != "fin":
                        self.assertEqual(len(salidas), 1, "una actividad o un inicio debe tener una salida")
                        self.assertEqual(salidas[0][2], "", "condición fuera de una decisión")

    def test_todo_se_alcanza_desde_el_inicio_y_llega_a_un_final(self):
        for ruta, (_, nodos, flujos) in self.grafos.items():
            adelante, atras = {}, {}
            for o, d, _ in flujos:
                adelante.setdefault(o, []).append(d)
                atras.setdefault(d, []).append(o)
            inicio = next(k for k, v in nodos.items() if v[0] == "inicio")
            finales = [k for k, v in nodos.items() if v[0] == "fin"]
            llegan = set()
            for f in finales:
                llegan |= alcanzables(f, atras)
            with self.subTest(ruta=ruta):
                self.assertEqual(alcanzables(inicio, adelante), set(nodos), "nodos inalcanzables")
                self.assertEqual(llegan, set(nodos), "nodos que no llegan a un final")

    def test_carriles_asignados(self):
        actores = {a.nombre for a in datos_casos_uso.ACTORES}
        permitidos = actores | set(datos_actividad.CARRILES_PROPIOS)
        for ruta, (carriles, nodos, _) in self.grafos.items():
            caso = self._caso(ruta)
            propios = {a.actor for a in datos_casos_uso.ASOCIACIONES
                       if a.caso == caso.nombre and not datos_casos_uso.actor(a.actor).externo}
            with self.subTest(ruta=ruta):
                self.assertEqual(len(carriles), len(set(carriles)))
                self.assertLessEqual(set(carriles), permitidos)
                self.assertTrue(set(carriles) & set(datos_actividad.CARRILES_PROPIOS))
                self.assertLessEqual(propios, set(carriles), "falta el carril del actor del caso")
                usados = {c for _, _, c in nodos.values()}
                self.assertLessEqual(usados, set(carriles), "nodo en un carril que no existe")
                self.assertEqual(usados, set(carriles), "carril vacío")

    def test_nombres_cortos_y_unicos(self):
        for ruta, (_, nodos, _) in self.grafos.items():
            nombres = [n for _, n, _ in nodos.values()]
            with self.subTest(ruta=ruta):
                self.assertEqual(len({codigo(n) for n in nombres}), len(nombres), "código repetido")
                for n in nombres:
                    self.assertLessEqual(len(re.sub("«[^»]*»", "", n)), MAXIMO_SIN_MENSAJES, n)
                    self.assertLessEqual(len(n), MAXIMO_NOMBRE, n)
                    self.assertEqual(n.count("«"), n.count("»"), n)

    def test_condiciones_en_conditionalias(self):
        texto = self.archivos["02_actividad/DA_Iniciar_Sesion.vbs"]
        self.assertIn("f.ConditionAlias = condicion", texto)
        self.assertIn('Fluir "d2", "a5e", "No"', texto)
        self.assertIn('Fluir "d3", "a9", "No, es EMPLEADO"', texto)
        self.assertIn('NuevaActividad "a5e", "Devolver ERROR «Usuario o clave incorrectos»", "Servidor Cóndor"',
                      texto)
        self.assertIn('NuevoCarril "Empleado"', texto)
        self.assertIn("Set o.OrganizationUnit = ou", texto)

    def test_mensajes_iguales_al_ecud(self):
        if not ECUD.exists():
            self.skipTest("No está el ECUD: " + str(ECUD))
        ecud = texto_docx(ECUD)
        nombres_ecud = {c.nombre for c in datos_casos_uso.CASOS_ECUD}
        for c in datos_casos_uso.CASOS_ECUD:
            # Un mensaje puede venir de la sección del caso o de la de un caso que incluye (ECUD14).
            incluidos = [r.destino for r in datos_casos_uso.RELACIONES
                         if r.tipo == "include" and r.origen == c.nombre and r.destino in nombres_ecud]
            seccion = "\n".join(seccion_ecud(ecud, n) for n in [c.nombre] + incluidos)
            _, nodos, _ = self.grafos["02_actividad/DA_{}.vbs".format(codigo(c.nombre))]
            for _, nombre, _ in nodos.values():
                for m in mensajes(nombre):
                    with self.subTest(caso=c.nombre, mensaje=m):
                        self.assertIn("«" + m + "»", seccion)

    def test_mensajes_del_carrito_iguales_al_codigo(self):
        if not SERVIDOR.exists() or not CLAUDE.exists():
            self.skipTest("No está el código del servidor o CLAUDE.md")
        fuentes = "\n".join(p.read_text(encoding="utf-8") for p in SERVIDOR.rglob("*.java"))
        claude = CLAUDE.read_text(encoding="utf-8")
        ecud = texto_docx(ECUD) if ECUD.exists() else ""
        for c in datos_casos_uso.CASOS_CARRITO:
            _, nodos, _ = self.grafos["02_actividad/DA_{}.vbs".format(codigo(c.nombre))]
            for _, nombre, _ in nodos.values():
                for m in mensajes(nombre):
                    with self.subTest(caso=c.nombre, mensaje=m):
                        self.assertTrue('"' + m + '"' in fuentes or "«" + m + "»" in claude
                                        or "«" + m + "»" in ecud or m in claude, m)

    def test_casos_del_carrito_siguen_el_servidor(self):
        pagar = self.archivos["02_actividad/DA_Pagar_Carrito.vbs"]
        # La tasa se consulta antes de abrir la transacción, y la clave se revisa dentro de ella.
        self.assertLess(pagar.index('NuevaDecision "d3"'), pagar.index('NuevaActividad "a6"'))
        self.assertIn("«Ya se realizó en otra compra»", pagar)
        retener = self.archivos["02_actividad/DA_Retener_Asientos.vbs"]
        self.assertIn("«Asiento ocupado: <código>»", retener)
        self.assertIn("«La reserva ya fue extendida»", retener)
        carrito = self.archivos["02_actividad/DA_Gestionar_Carrito.vbs"]
        self.assertIn("«Su reserva venció y los asientos fueron liberados»", carrito)
        self.assertIn("«El carrito admite hasta 4 vuelos»", carrito)
        sugerir = self.archivos["02_actividad/DA_Sugerir_Asientos.vbs"]
        self.assertIn("«No hay asientos suficientes en este vuelo»", sugerir)

    def test_datos_iguales_al_script(self):
        for d in datos_actividad.DIAGRAMAS:
            ruta = "02_actividad/DA_{}.vbs".format(codigo(d.caso))
            carriles, nodos, flujos = self.grafos[ruta]
            with self.subTest(caso=d.caso):
                self.assertEqual(carriles, list(d.carriles))
                self.assertEqual(nodos, {n.id: (n.tipo, n.texto, n.carril) for n in d.nodos})
                self.assertEqual(flujos, [(f.origen, f.destino, f.condicion) for f in d.flujos])

    def test_solo_api_de_l3(self):
        self.assertEqual(render_actividad.API_EXTRA, set())
        self.assertEqual(render_actividad.CONSTANTES_EXTRA, set())


if __name__ == "__main__":
    unittest.main()
