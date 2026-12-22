# revisado y aprobado por Marcos Escobar
"""Pruebas del lector de Java y de los scripts de diagramas de clases (solo biblioteca estándar).

Ejecución, desde la carpeta scripts/:
    python3 -B -m unittest discover -s generador
"""

import re
import sys
import unittest
from pathlib import Path

CARPETA = Path(__file__).resolve().parent
sys.path.insert(0, str(CARPETA))

import datos_clases as datos  # noqa: E402
import render_clases  # noqa: E402

JAVA_EJEMPLO = '''
package ec.edu.monster.demo;

import ec.edu.monster.modelos.data.Tramo;
import java.util.List;

// Una llave en un comentario { no cuenta
/** Otra llave } en javadoc. */
@WebService(serviceName = "Demo{", targetNamespace = Constantes.NS)
public class Demo extends Base<String> implements Uno, Dos<Integer> {
    private static final String TEXTO = "a { b } c";
    private final char llave = '{';
    protected List<Tramo> tramos, otros;
    int contador = 0;
    public final Runnable tarea = () -> { contador++; };
    private final Object anonimo = new Object() { public String toString() { return "x"; } };

    public Demo() { }

    public <T> List<T> convertir(@WebParam(name = "lista") final List<T> lista, int... valores) throws Exception {
        if (lista == null) { return null; }
        return lista;
    }

    private void oculto(String a) { }

    public static int sumar(int a, int b[]) { return a; }

    @Override
    public String toString() { return "Demo"; }

    private interface Interna { void metodoInterno(); }

    private record Pago(int cliente, String clave) { }
}
'''

ENUM_EJEMPLO = '''
package ec.edu.monster.demo;
public enum Estado {
    LIBRE("L") { @Override public String toString() { return "libre"; } },
    OCUPADO("O"),
    RETENIDO(x -> { return x; });
    private final String codigo;
    Estado(String codigo) { this.codigo = codigo; }
    public String codigo() { return codigo; }
}
'''

RECORD_EJEMPLO = '''
package ec.edu.monster.demo;
public record Punto(double latitud, double longitud) implements Comparable<Punto> {
    public double distancia(Punto otro) { return 0; }
}
'''

INTERFAZ_EJEMPLO = '''
package ec.edu.monster.demo;
public interface Repositorio<T> extends Base, Otra {
    int LIMITE = 9;
    List<T> listar(String token);
    default boolean vacio() { return true; }
    static Repositorio<String> crear() { return null; }
    private void ayuda() { }
}
'''


def _llamadas(texto, nombre):
    """Argumentos (como lista de cadenas) de cada llamada a un procedimiento del script."""
    resultado = []
    for linea in texto.split("\n"):
        m = re.match(r"^\s*{} (.*)$".format(nombre), linea)
        if m:
            argumentos = re.findall(r'"((?:[^"]|"")*)"|\b(True|False)\b', m.group(1))
            resultado.append([cad.replace('""', '"') if cad or not booleano else booleano
                              for cad, booleano in argumentos])
    return resultado


class PruebasLector(unittest.TestCase):

    def test_clase_con_herencia_campos_y_metodos(self):
        t = datos.leer_tipo(JAVA_EJEMPLO, "demo")
        self.assertEqual((t.nombre, t.clase, t.padres, t.interfaces), ("Demo", "clase", ["Base"], ["Uno", "Dos"]))
        self.assertIn("WebService", t.anotaciones)
        campos = [(a.nombre, a.tipo, a.visibilidad) for a in t.atributos]
        self.assertEqual(campos, [
            ("TEXTO", "String", "-"), ("llave", "char", "-"), ("tramos", "List<Tramo>", "#"),
            ("otros", "List<Tramo>", "#"), ("contador", "int", "*"), ("tarea", "Runnable", "+"),
            ("anonimo", "Object", "-")])
        operaciones = {o.nombre: o for o in t.operaciones}
        self.assertEqual(set(operaciones), {"convertir", "sumar"}, "sin constructor, privados, toString ni anidados")
        self.assertEqual(operaciones["convertir"].retorno, "List<T>")
        self.assertEqual(operaciones["convertir"].parametros, [("lista", "List<T>"), ("valores", "int...")])
        self.assertEqual(operaciones["sumar"].parametros, [("a", "int"), ("b", "int[]")])
        self.assertEqual(operaciones["sumar"].visibilidad, "+")

    def test_enum_con_constantes_con_cuerpo_y_argumentos(self):
        t = datos.leer_tipo(ENUM_EJEMPLO, "demo")
        self.assertEqual(t.clase, "enum")
        self.assertEqual([a.nombre for a in t.atributos], ["LIBRE", "OCUPADO", "RETENIDO", "codigo"])
        self.assertEqual(t.atributos[0].tipo, "Estado")
        self.assertEqual([o.nombre for o in t.operaciones], ["codigo"])
        self.assertIn("Enumeración", datos.comentario(t))

    def test_record_con_componentes(self):
        t = datos.leer_tipo(RECORD_EJEMPLO, "demo")
        self.assertEqual((t.clase, t.interfaces), ("record", ["Comparable"]))
        self.assertEqual([(a.nombre, a.tipo) for a in t.atributos], [("latitud", "double"), ("longitud", "double")])
        self.assertEqual([o.nombre for o in t.operaciones], ["distancia"])

    def test_interfaz_publica_por_omision(self):
        t = datos.leer_tipo(INTERFAZ_EJEMPLO, "demo")
        self.assertEqual((t.clase, t.interfaces, t.padres), ("interfaz", ["Base", "Otra"], []))
        self.assertEqual([o.nombre for o in t.operaciones], ["listar", "vacio", "crear"])
        self.assertTrue(all(o.visibilidad == "+" for o in t.operaciones))
        self.assertEqual([(a.nombre, a.visibilidad) for a in t.atributos], [("LIMITE", "+")])

    def test_multiplicidad_por_tipo_de_campo(self):
        self.assertEqual(datos.destinos_de_campo("List<TramoDTO>"), [("TramoDTO", "0..*")])
        self.assertEqual(datos.destinos_de_campo("Set<Asiento>"), [("Asiento", "0..*")])
        self.assertEqual(datos.destinos_de_campo("Map<String, List<X>>"), [("List", "0..*")])
        self.assertEqual(datos.destinos_de_campo("Map<String, Vuelo>"), [("Vuelo", "0..*")])
        self.assertEqual(datos.destinos_de_campo("Asiento[]"), [("Asiento", "0..*")])
        self.assertEqual(datos.destinos_de_campo("Optional<Sesion>"), [("Sesion", "0..1")])
        self.assertEqual(datos.destinos_de_campo("CarritoController"), [("CarritoController", "1")])


class PruebasCodigoReal(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        cls.servidor = datos.servidor()
        cls.clientes = {m.clave: m for m in datos.clientes()}
        archivos = render_clases.generar()
        cls.dc_servidor = archivos["04_clases/DC_Servidor.vbs"]
        cls.dc_clientes = archivos["04_clases/DC_Clientes.vbs"]

    def test_carrito_web_service_con_sus_11_operaciones(self):
        t = self.servidor.tipos["ws.CarritoWebService"]
        self.assertIn("WebService", t.anotaciones)
        self.assertEqual([o.nombre for o in t.operaciones], [
            "crearCarrito", "agregarTramo", "quitarTramo", "registrarPasajeros", "listarAsientosCarrito",
            "sugerirAsientos", "asignarAsientos", "extenderRetencion", "consultarCarrito", "pagarCarrito",
            "cancelarCarrito"])
        crear = t.operaciones[0]
        self.assertEqual((crear.retorno, crear.parametros), ("CarritoResponseDTO", [("token", "String")]))
        self.assertIn('Operacion "crearCarrito", "crearCarrito", "CarritoResponseDTO", "+"', self.dc_servidor)
        self.assertIn('Asociar "p:srv:ws", "c:srv:ws.CarritoWebService", "c:srv:controladores.CarritoController", "1"',
                      self.dc_servidor)

    def test_carrito_controller_solo_metodos_publicos(self):
        t = self.servidor.tipos["controladores.CarritoController"]
        nombres = [o.nombre for o in t.operaciones]
        for n in ("crear", "agregarTramo", "registrarPasajeros", "asignarAsientos", "pagar", "cancelar"):
            self.assertIn(n, nombres)
        for n in ("revisarEdades", "armar", "enTransaccion", "metodoInterno"):
            self.assertNotIn(n, nombres)
        self.assertNotIn("CarritoController", nombres, "el constructor no es una operación")
        atributos = {a.nombre: (a.tipo, a.visibilidad) for a in t.atributos}
        self.assertEqual(atributos["carritos"], ("CarritoRepository", "-"))
        self.assertEqual(atributos["VENCIDO"], ("String", "*"))
        self.assertNotIn("controladores.Trabajo", self.servidor.tipos, "los tipos anidados no son clases")

    def test_compra_ws_repositorio_del_escritorio(self):
        esc = self.clientes["esc"]
        t = esc.tipos["modelos.repositorios.CompraWsRepositorio"]
        self.assertEqual([o.nombre for o in t.operaciones], ["misCompras", "factura", "consultar"])
        self.assertEqual(t.operaciones[1].parametros, [("token", "String"), ("numeroFactura", "long")])
        self.assertEqual(t.operaciones[0].retorno, "Resultado<List<Factura>>")
        self.assertEqual((t.padres, t.interfaces), (["RepositorioWs"], ["CompraRepositorio", "BoletoRepositorio"]))
        clave = '"c:esc:modelos.repositorios.CompraWsRepositorio"'
        p = '"p:esc:modelos.repositorios"'
        self.assertIn("Realizar {}, {}, \"c:esc:modelos.interfaces.CompraRepositorio\"".format(p, clave), self.dc_clientes)
        self.assertIn("Realizar {}, {}, \"c:esc:modelos.interfaces.BoletoRepositorio\"".format(p, clave), self.dc_clientes)
        self.assertIn("Heredar {}, {}, \"c:esc:modelos.repositorios.RepositorioWs\"".format(p, clave), self.dc_clientes)

    def test_multiplicidad_de_listas(self):
        self.assertIn('Asociar "p:srv:modelos.dto", "c:srv:modelos.dto.CarritoDTO", "c:srv:modelos.dto.TramoDTO", "0..*"',
                      self.dc_servidor)

    def test_sin_clases_de_wsimport_ni_de_pruebas(self):
        for modulo in [self.servidor] + list(self.clientes.values()):
            for clave, t in modulo.todos.items():
                with self.subTest(modulo=modulo.clave, clave=clave):
                    self.assertNotIn("pruebas", clave.split("."))
                    self.assertNotIn("/target/", t.ruta.replace("\\", "/"))
                    self.assertIn("/src/main/java/", t.ruta.replace("\\", "/"))
            if modulo is not self.servidor:
                self.assertFalse([c for c in modulo.tipos if c.startswith("ws.")], "paquete ws de wsimport")
        for texto in (self.dc_servidor, self.dc_clientes):
            claves = [a[1] for a in _llamadas(texto, "NuevaClase")]
            self.assertFalse([c for c in claves if ".pruebas." in c or ":pruebas." in c or c.endswith("Test")])
            self.assertNotIn("_Service", texto)
            self.assertNotIn("ObjectFactory", texto)
            self.assertNotIn("BaseEnMemoria", texto)

    def test_un_paquete_y_diagrama_por_paquete_java_del_servidor(self):
        raiz = datos.SERVIDOR.raiz
        esperados = {".".join(p.parent.relative_to(raiz).parts) for p in raiz.rglob("*.java")
                     if "pruebas" not in p.relative_to(raiz).parts}
        creados = {a[0] for a in _llamadas(self.dc_servidor, "NuevoPaquete")}
        self.assertEqual(creados, {"p:srv:" + p for p in esperados})
        self.assertEqual(len(_llamadas(self.dc_servidor, "NuevaClase")), len(self.servidor.tipos))
        for p in esperados:
            self.assertIn('Ordenar Sim("p:srv:{}")'.format(p), self.dc_servidor)

    def test_extremos_de_los_enlaces_son_clases_generadas(self):
        for nombre, texto in (("DC_Servidor", self.dc_servidor), ("DC_Clientes", self.dc_clientes)):
            clases = {a[1]: a for a in _llamadas(texto, "NuevaClase")}
            paquetes = {a[0] for a in _llamadas(texto, "NuevoPaquete")} | {"modelo"}
            self.assertEqual(len(clases), len(_llamadas(texto, "NuevaClase")), "clases repetidas en " + nombre)
            for p, *_ in _llamadas(texto, "NuevaClase"):
                self.assertIn(p, paquetes)
            for procedimiento in ("Asociar", "Realizar", "Heredar"):
                for args in _llamadas(texto, procedimiento):
                    with self.subTest(script=nombre, enlace=args):
                        self.assertIn(args[0], paquetes)
                        self.assertIn(args[1], clases)
                        self.assertIn(args[2], clases)
                        self.assertEqual(clases[args[1]][0], args[0], "el enlace va en el paquete de su origen")
                        if procedimiento == "Realizar":
                            self.assertEqual(clases[args[2]][3], "True", "una realización apunta a una interfaz")
            for args in _llamadas(texto, "DependerPaquete"):
                self.assertTrue(set(args) <= paquetes, args)
            self.assertTrue(_llamadas(texto, "Asociar") and _llamadas(texto, "Realizar") and _llamadas(texto, "Heredar"))

    def test_tope_de_atributos_y_operaciones(self):
        for texto in (self.dc_servidor, self.dc_clientes):
            bloques = re.split(r"(?m)^\s*NuevaClase ", texto)[1:]
            for bloque in bloques:
                bloque = re.split(r"(?m)^\s*(?:End Sub|NuevoPaquete )", bloque)[0]
                with self.subTest(clase=bloque.split(",")[2]):
                    self.assertLessEqual(len(re.findall(r"(?m)^\s*Atributo ", bloque)), datos.MAXIMO_ATRIBUTOS)
                    self.assertLessEqual(len(re.findall(r"(?m)^\s*Operacion ", bloque)), datos.MAXIMO_OPERACIONES)
        factura = self.servidor.tipos["modelos.dto.FacturaDTO"]
        self.assertGreater(len(factura.atributos), datos.MAXIMO_ATRIBUTOS)
        self.assertIn("Se muestran 12 de {} atributos «…».".format(len(factura.atributos)), datos.comentario(factura))
        self.assertIn("«…»", self.dc_servidor)

    def test_clientes_un_paquete_cada_uno_sin_enlaces_entre_clientes(self):
        self.assertEqual([a[0] for a in _llamadas(self.dc_clientes, "NuevoPaquete") if a[1] == "modelo"],
                         ["p:mov", "p:con", "p:esc", "p:web"])
        carritos = [a for a in _llamadas(self.dc_clientes, "NuevaClase") if a[2] == "CarritoControlador"]
        self.assertEqual([a[1] for a in carritos], ["c:{}:controlador.CarritoControlador".format(c)
                                                    for c in ("mov", "con", "esc", "web")])
        for procedimiento in ("Asociar", "Realizar", "Heredar", "DependerPaquete"):
            for args in _llamadas(self.dc_clientes, procedimiento):
                clientes = {re.match(r"^[pc]:(\w+)", a).group(1) for a in args if re.match(r"^[pc]:", a)}
                self.assertEqual(len(clientes), 1, args)
        for clave, capa in (("mov", "vista"), ("con", "vista"), ("esc", "vista.pantallas"), ("web", "controladores")):
            self.assertTrue(self.clientes[clave].tipos_de(capa), "faltan las vistas de " + clave)
        for m in self.clientes.values():
            self.assertTrue(m.tipos_de("controlador") and m.tipos_de("servicios") and m.tipos_de("modelos.repositorios"))

    def test_operaciones_sobrecargadas_con_codigo_distinto(self):
        for texto in (self.dc_servidor, self.dc_clientes):
            for bloque in re.split(r"(?m)^\s*NuevaClase ", texto)[1:]:
                codigos = [a[1] for a in _llamadas(re.split(r"(?m)^\s*End Sub", bloque)[0], "Operacion")]
                self.assertEqual(len(codigos), len(set(codigos)))

    def test_api_extra_declarada(self):
        self.assertEqual(render_clases.API_EXTRA, {"Comment", "Visibility"})
        self.assertIn("o.Comment = texto", self.dc_servidor)
        self.assertIn("o.Visibility = visibilidad", self.dc_servidor)


if __name__ == "__main__":
    unittest.main()
