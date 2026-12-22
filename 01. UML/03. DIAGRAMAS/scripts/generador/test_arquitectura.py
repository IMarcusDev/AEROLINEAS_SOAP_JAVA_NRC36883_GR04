# revisado y aprobado por Marcos Escobar
"""Pruebas de los scripts de arquitectura (EAM y respaldo en OOM), solo biblioteca estándar.

Ejecución, desde la carpeta scripts/:
    python3 -B -m unittest discover -s generador
"""

import re
import sys
import unittest
from pathlib import Path

CARPETA = Path(__file__).resolve().parent
sys.path.insert(0, str(CARPETA))

import datos_arquitectura as datos  # noqa: E402
import render_arquitectura  # noqa: E402

# Los 7 servicios del servidor según CLAUDE.md («enlaza los siete WSDL»).
SERVICIOS = {"LoginWebService", "VueloWebService", "CiudadWebService", "CompraWebService", "CreditoWebService",
             "ConversionWebService", "CarritoWebService"}
CLIENTES = {"e:cliente_mov", "e:cliente_con", "e:cliente_esc", "e:cliente_web"}


def _llamadas(texto, nombre):
    resultado = []
    for linea in texto.split("\n"):
        m = re.match(r"^\s*{} (.*)$".format(nombre), linea)
        if m:
            argumentos = re.findall(r'"((?:[^"]|"")*)"|\b(True|False)\b', m.group(1))
            resultado.append([cad.replace('""', '"') if cad or not booleano else booleano
                              for cad, booleano in argumentos])
    return resultado


class PruebasArquitectura(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        archivos = render_arquitectura.generar()
        cls.eam = archivos["05_arquitectura/ARQ_Aerolineas.vbs"]
        cls.oom = archivos["05_arquitectura/ARQ_Aerolineas_OOM.vbs"]
        cls.areas, cls.elementos, cls.enlaces = datos.construir()

    def test_los_7_servicios_salen_del_codigo(self):
        self.assertEqual({t.nombre for t in datos.servicios_soap()}, SERVICIOS)
        servicios = {a[1]: a for a in _llamadas(self.eam, "NuevoElemento") if a[0] == "servicio"}
        self.assertEqual(set(servicios), {"s:" + s for s in SERVICIOS})
        for s in SERVICIOS:
            self.assertEqual(servicios["s:" + s][2], "a:contrato")
            self.assertEqual(servicios["s:" + s][3], "Servicio SOAP " + s)
            self.assertIn('NuevoElemento "formulario", "f:{}", "a:ws", "{}"'.format(s, s), self.eam)
        carrito = servicios["s:CarritoWebService"][4]
        self.assertIn("11 operaciones: crearCarrito", carrito)
        interfaces = {a[0] for a in _llamadas(self.oom, "NuevoComponente") if a[2] == "True"}
        self.assertEqual(interfaces, {"s:" + s for s in SERVICIOS})

    def test_areas_de_viajecitos_condor_y_externos(self):
        areas = {a[0]: a for a in _llamadas(self.eam, "NuevaArea")}
        self.assertEqual(areas["a:viajecitos"][1:3], ["", datos.AREA_VIAJECITOS])
        self.assertEqual(areas["a:condor"][1:3], ["", datos.AREA_CONDOR])
        self.assertEqual(areas["a:externos"][1:3], ["", datos.AREA_EXTERNOS])
        for a in areas.values():
            self.assertTrue(a[1] == "" or a[1] in areas, a)
        claves = list(areas)
        for a in areas.values():
            if a[1]:
                self.assertLess(claves.index(a[1]), claves.index(a[0]), "el área padre se crea antes")
        elementos = {e.clave: e for e in self.elementos}

        def dentro(area, raiz):
            while area:
                if area == raiz:
                    return True
                area = areas[area][1]
            return False

        for c in CLIENTES:
            self.assertTrue(dentro(elementos[c].area, "a:viajecitos"), c)
        for c in ("e:servidor", "e:bd", "s:CarritoWebService", "k:CarritoController", "k:DBConfig"):
            self.assertTrue(dentro(elementos[c].area, "a:condor"), c)
        for c in ("e:frankfurter", "e:osrm"):
            self.assertTrue(dentro(elementos[c].area, "a:externos"), c)
        nombres = {e.nombre for e in self.elementos}
        for n in ("Cliente Móvil Android", "Cliente Consola", "Cliente Escritorio Swing", "Cliente Web JSP",
                  "WS_CONDOR_JAVA_SOAP", "Navegador web"):
            self.assertIn(n, nombres)
        self.assertIn("MariaDB 11.4", elementos["e:bd"].comentario)
        self.assertIn("MySQL 8.4 en AWS RDS", elementos["e:bd"].comentario)

    def test_enlaces_soap_http_jdbc_y_externos(self):
        pares = {(l.origen, l.destino): l.nombre for l in self.enlaces}
        for c in CLIENTES:
            for s in SERVICIOS:
                self.assertEqual(pares.get((c, "s:" + s)), "SOAP", (c, s))
            self.assertEqual(pares.get((c, "e:osrm")), "HTTPS", c)
        self.assertEqual(pares.get(("e:navegador", "e:cliente_web")), "HTTP")
        self.assertEqual(pares.get(("k:DBConfig", "e:bd")), "JDBC")
        self.assertEqual(pares.get(("k:ConversionService", "e:frankfurter")), "HTTPS")
        self.assertIn(("f:CarritoWebService", "k:CarritoController"), pares)
        self.assertIn(("k:CarritoController", "k:CarritoImplRepository"), pares, "la interfaz se resuelve a su clase")
        self.assertFalse([p for p in pares if p[0] == p[1]])
        self.assertEqual(len(pares), len(self.enlaces), "enlaces repetidos")

    def test_extremos_de_cada_enlace_existen_en_el_script(self):
        creados = {a[1] for a in _llamadas(self.eam, "NuevoElemento")}
        areas = {a[0] for a in _llamadas(self.eam, "NuevaArea")}
        for a in _llamadas(self.eam, "NuevoElemento"):
            self.assertIn(a[2], areas)
        enlaces = _llamadas(self.eam, "NuevoEnlace")
        self.assertEqual(len(enlaces), len(self.enlaces))
        for origen, destino, _, cod in enlaces:
            self.assertIn(origen, creados)
            self.assertIn(destino, creados)
        codigos = [a[3] for a in enlaces]
        self.assertEqual(len(codigos), len(set(codigos)), "códigos de enlace repetidos")
        componentes = {a[0] for a in _llamadas(self.oom, "NuevoComponente")}
        for origen, destino, estereotipo in _llamadas(self.oom, "Depender"):
            self.assertIn(origen, componentes)
            self.assertIn(destino, componentes)
            self.assertIn(estereotipo, {"SOAP", "HTTP", "HTTPS", "JDBC", "implementa"})

    def test_respaldo_oom_resume_el_servidor(self):
        elementos, enlaces = datos.respaldo()
        claves = {e.clave for e in elementos}
        self.assertFalse([c for c in claves if c.startswith(("k:", "f:"))], "lo interno del servidor no va al OOM")
        pares = {(l.origen, l.destino): l.nombre for l in enlaces}
        for s in SERVICIOS:
            self.assertEqual(pares.get(("e:servidor", "s:" + s)), "implementa")
        self.assertEqual(pares.get(("e:servidor", "e:bd")), "JDBC")
        self.assertEqual(pares.get(("e:servidor", "e:frankfurter")), "HTTPS")
        for c in CLIENTES:
            self.assertEqual(pares.get((c, "s:CarritoWebService")), "SOAP")

    def test_modelos_y_archivos(self):
        self.assertIn('CrearModelo(PdEAM.cls_Model, "|Diagram=ApplicationArchitectureDiagram", ""', self.eam)
        self.assertIn('modelo.Save CARPETA_SALIDA & SUBCARPETA & "ARQ_Aerolineas.eam"', self.eam)
        self.assertIn('Const NOMBRE_MODELO = "ARQ_Aerolineas"', self.eam)
        self.assertIn('CrearModelo(PdOOM.cls_Model, "|Language=Java|Diagram=ComponentDiagram"', self.oom)
        self.assertIn('modelo.Save CARPETA_SALIDA & SUBCARPETA & "ARQ_Aerolineas_OOM.oom"', self.oom)
        self.assertIn('Const NOMBRE_MODELO = "ARQ_Aerolineas_OOM"', self.oom)

    def test_si_falla_el_eam_indica_el_respaldo(self):
        lineas = self.eam.split("\n")
        principal = lineas[lineas.index("Sub Principal()"):]
        salidas = [i for i, l in enumerate(principal) if l.strip() == "Exit Sub"]
        self.assertEqual(len(salidas), 2)
        for i in salidas:
            self.assertIn("ARQ_Aerolineas_OOM.vbs", principal[i - 1])
        self.assertIn("If gFallas > 0 Then", self.eam)

    def test_api_extra_declarada(self):
        self.assertEqual(render_arquitectura.API_EXTRA, {"Comment", "SubAreas", "AttachedObjects", "ComponentDiagrams"})
        self.assertIn("Set col = Obj(padre).SubAreas", self.eam)
        self.assertIn("Obj(area).AttachedObjects.Add o", self.eam)


if __name__ == "__main__":
    unittest.main()
