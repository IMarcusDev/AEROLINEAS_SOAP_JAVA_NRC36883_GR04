# revisado y aprobado por Marcos Escobar
"""Pruebas de generar_manual.py. Uso: python3 -B test_generar_manual.py"""

import importlib.util
import re
import shutil
import sys
import tempfile
import unittest
import zipfile
import xml.etree.ElementTree as ET
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import generar_manual as gm  # noqa: E402


# revisado y aprobado por Marcos Escobar
def crear_proyecto(raiz):
    """Carpeta de ejemplo con código, pruebas, archivos generados y binarios."""
    archivos = {
        "Main.java": "package demo;\n\tpublic class Main {}\n",
        "config/Config.java": "class Config { String a = \"<&>\"; }\n",
        "modelos/data/Vuelo.java": "class Vuelo {}\n",
        "modelos/dto/VueloDTO.java": "class VueloDTO {}\n",
        "pruebas/VueloTest.java": "class VueloTest {}\n",
        "target/generated/Generado.java": "class Generado {}\n",
        "build/Salida.java": "class Salida {}\n",
        "modelos/README.md": "documento\n",
        "modelos/logo.png": None,
    }
    for nombre, texto in archivos.items():
        ruta = raiz / nombre
        ruta.parent.mkdir(parents=True, exist_ok=True)
        if texto is None:
            Image.new("RGB", (4, 4), (255, 0, 0)).save(ruta)
        else:
            ruta.write_text(texto, encoding="utf-8")


class PruebasGenerador(unittest.TestCase):

    # revisado y aprobado por Marcos Escobar
    @classmethod
    def setUpClass(cls):
        if not gm.REFERENCIA.is_file():
            raise unittest.SkipTest(f"No está el docx de referencia: {gm.REFERENCIA}")
        cls.temporal = Path(tempfile.mkdtemp(prefix="prueba-manual-"))
        cls.proyecto = cls.temporal / "demo"
        crear_proyecto(cls.proyecto)
        cls.captura = cls.temporal / "captura.png"
        Image.new("RGB", (300, 200), (0, 0, 255)).save(cls.captura)
        p = cls.proyecto
        cls.contenido = cls.temporal / "contenido.md"
        cls.contenido.write_text("\n".join([
            "@portada titulo=MANUAL DE PRUEBA AEROLÍNEAS|fecha=22/12/2026",
            "@indice",
            "# Introducción",
            "Texto con **negrita** y <símbolos> & más.",
            "## Objetivos",
            "- Una viñeta.",
            "### Pasos",
            "1. Primer paso.",
            "2. Segundo paso.",
            "1. Otro grupo.",
            f"@arbol {p}",
            f"@arbol {p} DEMO\\SRC",
            f"@lista {p / 'config'}",
            f"@codigos {p}",
            f"@codigo {p / 'modelos' / 'README.md'}",
            "@imagen ref:image3.png",
            f"@imagen {cls.captura}",
            "@mer",
            "# Conclusiones",
            "Una conclusión.",
        ]), encoding="utf-8")
        cls.salida = cls.temporal / "manual.docx"
        cls.estadisticas = gm.generar(cls.contenido, cls.salida)
        with zipfile.ZipFile(cls.salida) as paquete:
            cls.partes = {n: paquete.read(n) for n in paquete.namelist()}
        with zipfile.ZipFile(gm.REFERENCIA) as paquete:
            cls.referencia = {n: paquete.read(n) for n in paquete.namelist()}
        cls.documento = cls.partes["word/document.xml"].decode("utf-8")

    # revisado y aprobado por Marcos Escobar
    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.temporal, ignore_errors=True)

    # revisado y aprobado por Marcos Escobar
    def test_zip_valido_y_xml_bien_formado(self):
        with zipfile.ZipFile(self.salida) as paquete:
            self.assertIsNone(paquete.testzip())
        for nombre, datos in self.partes.items():
            if nombre.endswith((".xml", ".rels")):
                ET.fromstring(datos)

    # revisado y aprobado por Marcos Escobar
    def test_secciones_y_margenes_iguales_a_la_referencia(self):
        ref = self.referencia["word/document.xml"].decode("utf-8")
        patron = r"<w:pgMar [^>]*/>|<w:pgSz [^>]*/>|<w:headerReference [^>]*/>|<w:footerReference [^>]*/>"
        self.assertEqual(re.findall(patron, self.documento), re.findall(patron, ref))
        self.assertIn('w:left="1440" w:right="1440"', self.documento)

    # revisado y aprobado por Marcos Escobar
    def test_partes_de_formato_copiadas(self):
        for parte in ("word/styles.xml", "word/theme/theme1.xml", "word/fontTable.xml",
                      "word/header1.xml", "word/footer1.xml"):
            self.assertEqual(self.partes[parte], self.referencia[parte], parte)
        self.assertIn(b'<w:updateFields w:val="true"/><w:compat>', self.partes["word/settings.xml"])

    # revisado y aprobado por Marcos Escobar
    def test_portada_con_titulo_fecha_y_sus_dos_imagenes(self):
        self.assertIn(">MANUAL DE PRUEBA AEROLÍNEAS<", self.documento)
        self.assertIn(">22/12/2026<", self.documento)
        self.assertNotIn("EUREKABANK", self.documento.upper())
        self.assertIn(">CARLOS ISAAC ÑATO CAIZA<", self.documento)
        rels = self.partes["word/_rels/document.xml.rels"].decode("utf-8")
        for rid, media in (("rId9", "image34.png"), ("rId10", "image31.jpg")):
            self.assertIn(f'r:embed="{rid}"', self.documento)
            self.assertIn(f'Id="{rid}"', rels)
            self.assertIn(f"word/media/{media}", self.partes)

    # revisado y aprobado por Marcos Escobar
    def test_titulos_usan_heading_1_a_3_y_el_indice_apunta_a_ellos(self):
        estilos = re.findall(r'<w:pStyle w:val="(Heading\d)"/>', self.documento)
        # El primer Heading1 es el salto de página de la referencia después del índice.
        self.assertEqual(estilos, ["Heading1", "Heading1", "Heading2", "Heading3", "Heading1"])
        self.assertIn('TOC \\o "1-3" \\h \\z \\u', self.documento)
        anclas = re.findall(r'w:anchor="([^"]+)"', self.documento)
        self.assertEqual(len(anclas), 4)
        for ancla in anclas:
            self.assertIn(f'w:name="{ancla}"', self.documento)
        self.assertIn(">1.1.1 Pasos<", self.documento)

    # revisado y aprobado por Marcos Escobar
    def test_lineas_de_codigo_con_el_formato_de_la_referencia(self):
        ref = self.referencia["word/document.xml"].decode("utf-8")
        tabla_ref = ref[ref.index("<w:tbl>"):ref.index("</w:tbl>")]
        rpr_ref = re.search(r"<w:r [^>]*>(<w:rPr>.*?</w:rPr>)", tabla_ref).group(1)
        self.assertIn('<w:rFonts w:ascii="Calibri"', rpr_ref)
        self.assertIn('<w:sz w:val="22"/>', rpr_ref)
        tablas = re.findall(r"<w:tbl>.*?</w:tbl>", self.documento)
        # Main.java, Config.java, Vuelo.java, VueloDTO.java y README.md.
        self.assertEqual(len(tablas), 5)
        rprs = [m for t in tablas for m in re.findall(r"<w:r [^>]*>(<w:rPr>.*?</w:rPr>)", t)]
        self.assertTrue(rprs)
        self.assertEqual(set(rprs), {rpr_ref})
        self.assertIn('<w:t xml:space="preserve">    public class Main {}</w:t>', self.documento)
        self.assertIn("&lt;&amp;&gt;", self.documento)

    # revisado y aprobado por Marcos Escobar
    def test_codigos_excluye_pruebas_generados_binarios_y_documentos(self):
        titulos = re.findall(r'<w:t xml:space="preserve">([\w.]+\.(?:java|md))</w:t>', self.documento)
        self.assertEqual(titulos, ["Main.java", "Config.java", "Vuelo.java", "VueloDTO.java",
                                   "README.md"])
        self.assertEqual(self.estadisticas["archivos"], 5)

    # revisado y aprobado por Marcos Escobar
    def test_una_imagen_por_directiva_con_relacion_y_proporcion(self):
        rels = {r.get("Id"): r.get("Target")
                for r in ET.fromstring(self.partes["word/_rels/document.xml.rels"])}
        inline = re.findall(r'<wp:inline .*?<wp:extent cx="(\d+)" cy="(\d+)"/>.*?r:embed="([^"]+)"',
                            self.documento)
        # Dos @arbol, un @lista, dos @imagen y un @mer.
        self.assertEqual(len(inline), 6)
        self.assertEqual(self.estadisticas["imagenes"], 6)
        for cx, cy, rid in inline:
            self.assertIn(rid, rels)
            datos = self.partes["word/" + rels[rid]]
            with Image.open(gm._bytes_io(datos)) as imagen:
                ancho, alto = imagen.size
            self.assertAlmostEqual(int(cx) / int(cy), ancho / alto, delta=0.01 * ancho / alto)
            self.assertLessEqual(int(cx), gm.ANCHO_MAXIMO)
        self.assertTrue(any(t == "media/image3.png" for t in rels.values()))
        ids = re.findall(r'<wp:docPr id="(\d+)"', self.documento)
        self.assertEqual(len(ids), len(set(ids)))

    # revisado y aprobado por Marcos Escobar
    def test_pasos_numerados_reinician_en_cada_grupo(self):
        listas = re.findall(r'<w:numId w:val="(\d+)"/>', self.documento)
        pasos = [n for n in listas if int(n) >= gm.PRIMER_NUM_LISTA]
        self.assertEqual(len(pasos), 3)
        self.assertEqual(pasos[0], pasos[1])
        self.assertNotEqual(pasos[1], pasos[2])
        self.assertIn('<w:numId w:val="5"/>', self.documento)

    # revisado y aprobado por Marcos Escobar
    def test_negrita_y_escape_en_parrafos(self):
        self.assertIn('<w:b w:val="1"/><w:sz w:val="22"/><w:szCs w:val="22"/><w:rtl w:val="0"/>'
                      '</w:rPr><w:t xml:space="preserve">negrita</w:t>', self.documento)
        self.assertIn("&lt;símbolos&gt; &amp; más.", self.documento)
        # Las conclusiones usan el párrafo con sangría de la referencia.
        self.assertRegex(self.documento, r'w:left="360" w:firstLine="0"/>.*?Una conclusión')


class PruebasArbol(unittest.TestCase):

    # revisado y aprobado por Marcos Escobar
    def setUp(self):
        self.temporal = Path(tempfile.mkdtemp(prefix="prueba-arbol-"))
        self.proyecto = self.temporal / "demo"
        crear_proyecto(self.proyecto)

    # revisado y aprobado por Marcos Escobar
    def tearDown(self):
        shutil.rmtree(self.temporal, ignore_errors=True)

    # revisado y aprobado por Marcos Escobar
    def test_tree_con_archivos(self):
        self.assertEqual(gm.lineas_arbol(self.proyecto), [
            "DEMO",
            "│   Main.java",
            "│",
            "├───config",
            "│       Config.java",
            "│",
            "└───modelos",
            "    ├───data",
            "    │       Vuelo.java",
            "    │",
            "    └───dto",
            "            VueloDTO.java",
        ])

    # revisado y aprobado por Marcos Escobar
    def test_tree_solo_carpetas_con_etiqueta(self):
        self.assertEqual(gm.lineas_arbol(self.proyecto, "demo\\src"), [
            "DEMO\\SRC",
            "├───config",
            "└───modelos",
            "    ├───data",
            "    └───dto",
        ])

    # revisado y aprobado por Marcos Escobar
    def test_lista_sin_subcarpetas(self):
        self.assertEqual(gm.lineas_lista(self.proyecto / "config"),
                         ["    Config.java", "", "No existe ninguna subcarpeta"])

    # revisado y aprobado por Marcos Escobar
    def test_etiqueta_desde_la_carpeta_del_modulo(self):
        carpeta = gm.RAIZ / "04. SERVIDOR" / "WS_CONDOR_JAVA_SOAP" / "src" / "main"
        self.assertEqual(gm.etiqueta_raiz(carpeta), "WS_CONDOR_JAVA_SOAP\\SRC\\MAIN")

    # revisado y aprobado por Marcos Escobar
    def test_imagen_con_el_estilo_de_la_referencia(self):
        destino = self.temporal / "arbol.png"
        gm.dibujar_lineas(["DEMO", "└───config"], destino)
        with Image.open(destino) as imagen:
            self.assertEqual(imagen.size[1], 2 * gm.ALTO_LINEA_ARBOL + 2 * gm.MARGEN_Y_ARBOL)
            self.assertEqual(imagen.getpixel((1, 1)), gm.FONDO_ARBOL)
            colores = {c for _, c in imagen.getcolors(10000)}
            self.assertIn(gm.TEXTO_ARBOL, colores)


class PruebasErrores(unittest.TestCase):

    # revisado y aprobado por Marcos Escobar
    def setUp(self):
        if not gm.REFERENCIA.is_file():
            self.skipTest("No está el docx de referencia")
        self.temporal = Path(tempfile.mkdtemp(prefix="prueba-errores-"))

    # revisado y aprobado por Marcos Escobar
    def tearDown(self):
        shutil.rmtree(self.temporal, ignore_errors=True)

    # revisado y aprobado por Marcos Escobar
    def generar(self, lineas):
        contenido = self.temporal / "contenido.md"
        contenido.write_text("\n".join(lineas), encoding="utf-8")
        salida = self.temporal / "manual.docx"
        with self.assertRaises(gm.ErrorContenido) as error:
            gm.generar(contenido, salida)
        self.assertFalse(salida.exists())
        return str(error.exception)

    # revisado y aprobado por Marcos Escobar
    def test_directiva_desconocida_con_numero_de_linea(self):
        self.assertEqual(self.generar(["# Título", "", "@tabla x"]),
                         "contenido.md:3: Directiva desconocida: @tabla")

    # revisado y aprobado por Marcos Escobar
    def test_ruta_inexistente_con_numero_de_linea(self):
        self.assertIn("contenido.md:2: No existe el archivo",
                      self.generar(["Texto", "@codigo no/existe.java"]))
        self.assertIn("contenido.md:1: No existe la carpeta",
                      self.generar(["@arbol no/existe"]))
        self.assertIn("contenido.md:1: La referencia no tiene la imagen",
                      self.generar(["@imagen ref:no_existe.png"]))


class PruebasContenidoReal(unittest.TestCase):

    # revisado y aprobado por Marcos Escobar
    def test_misma_seleccion_de_archivos_que_verificar_contenido(self):
        verificador = gm.CARPETA_MANUAL / "verificar_contenido.py"
        if not verificador.is_file() or not gm.CONTENIDO.is_file():
            self.skipTest("Falta verificar_contenido.py o contenido.md")
        especificacion = importlib.util.spec_from_file_location("verificar_contenido", verificador)
        verificar = importlib.util.module_from_spec(especificacion)
        especificacion.loader.exec_module(verificar)
        incluidos = set()
        for linea in gm.CONTENIDO.read_text(encoding="utf-8").splitlines():
            if linea.startswith("@codigos "):
                carpeta, _ = gm.separar_ruta(linea[len("@codigos "):])
                propios = gm.archivos_de_codigo(carpeta)
                self.assertEqual(set(propios), set(verificar.fuentes(carpeta)), linea)
                incluidos.update(propios)
            elif linea.startswith("@codigo "):
                incluidos.add(gm.resolver(linea[len("@codigo "):]))
        self.assertEqual(len(incluidos), 611)


if __name__ == "__main__":
    unittest.main(verbosity=2)
