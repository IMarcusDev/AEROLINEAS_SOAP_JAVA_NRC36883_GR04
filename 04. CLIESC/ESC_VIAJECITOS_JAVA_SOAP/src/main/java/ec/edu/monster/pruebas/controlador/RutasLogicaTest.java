package ec.edu.monster.pruebas.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.controlador.RutasControlador;
import ec.edu.monster.controlador.RutasLogica;
import ec.edu.monster.integracion.ClienteHttp;
import ec.edu.monster.integracion.OsrmProveedor;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.ComparacionRutas;
import ec.edu.monster.modelos.data.Oficina;
import ec.edu.monster.modelos.data.OficinaUbicada;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.modelos.interfaces.VueloRepositorio;
import ec.edu.monster.pruebas.apoyo.Datos;
import ec.edu.monster.pruebas.apoyo.RespuestasOsrm;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import ec.edu.monster.integracion.LectorJson;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar: copiada del móvil y adaptada a JUnit 5
class RutasLogicaTest {

    @Test
    public void distinguenLaRutaMasCortaYLaMasRapida() throws Exception {
        ResumenRutas r = RutasLogica.resumirRutas(LectorJson.objeto(RespuestasOsrm.TRES_RUTAS));
        assertEquals(3, r.getRutas().size());
        assertEquals(0, r.getRecomendada());
        assertEquals(1, r.getMasCorta());
        assertEquals(3, r.getRutas().get(0).getPuntos().size());
        // GeoJSON llega como [longitud, latitud]; la ruta guarda {latitud, longitud}.
        assertEquals(-0.1807, r.getRutas().get(0).getPuntos().get(0)[0], 1e-9);
    }

    @Test
    public void conUnaSolaRutaEsLaMasCortaYLaMasRapida() throws Exception {
        ResumenRutas r = RutasLogica.resumirRutas(LectorJson.objeto(RespuestasOsrm.UNA_RUTA));
        assertEquals(0, r.getRecomendada());
        assertEquals(0, r.getMasCorta());
    }

    @Test
    public void noRouteDevuelveNullYUnaRespuestaAjenaFalla() throws Exception {
        assertNull(RutasLogica.resumirRutas(LectorJson.objeto(RespuestasOsrm.SIN_RUTA)));
        try {
            RutasLogica.resumirRutas(LectorJson.objeto(RespuestasOsrm.INVALIDA));
            throw new AssertionError("Debía fallar");
        } catch (IllegalArgumentException e) {
            assertEquals("No se pudo calcular la ruta", e.getMessage());
        }
    }

    @Test
    public void laUrlDeOsrmVaConLongitudPrimero() {
        String url = RutasLogica.urlRuta(-0.1807, -78.488, -2.1894, -79.8862, "https://osrm/");
        assertEquals("https://osrm/-78.488,-0.1807;-79.8862,-2.1894?alternatives=3&overview=full&steps=true"
                + "&geometries=geojson", url);
    }

    @Test
    public void elProveedorTraduceCualquierFalloAlMensajeDelEcud() {
        assertEquals("No se pudo calcular la ruta", proveedor(500, "{\"code\":\"Error\"}").calcular(0.1, 0.1, 1, 1).getMensaje());
        assertEquals("No se pudo calcular la ruta", proveedor(200, RespuestasOsrm.SIN_RUTA).calcular(0.1, 0.1, 1, 1).getMensaje());
        assertEquals("No se pudo calcular la ruta", proveedor(200, "no es json").calcular(0.1, 0.1, 1, 1).getMensaje());
        OsrmProveedor sinRed = new OsrmProveedor((url, espera) -> {
            throw new IOException("sin red");
        });
        assertFalse(sinRed.calcular(0.1, 0.1, 1, 1).isExito());
        assertTrue(proveedor(200, RespuestasOsrm.TRES_RUTAS).calcular(0.1, 0.1, 1, 1).isExito());
    }

    @Test
    public void laComparacionUsaElVueloMasCortoYConservaLosDatosSiOsrmFalla() {
        Ciudad uio = Datos.ciudad("UIO", "Quito", -0.1807, -78.488);
        Ciudad gye = Datos.ciudad("GYE", "Guayaquil", -2.1894, -79.8862);
        Vuelo largo = new Vuelo(1, "CO101", "UIO", "GYE", null, null, null, 0, "VENCIDO", "", 0, 70);
        Vuelo corto = new Vuelo(2, "CO102", "UIO", "GYE", null, null, null, 0, "DISPONIBLE", "", 0, 55);
        RutasControlador c = new RutasControlador(catalogo(Arrays.asList(largo, corto)),
                (a, b, d, e) -> Resultado.error("No se pudo calcular la ruta"));

        ComparacionRutas r = c.comparar(uio, gye).getDatos();

        assertEquals(55, r.getMinutosVuelo());
        assertNull(r.getRutas());
        assertEquals("No se pudo calcular la ruta", r.getErrorRuta());
        assertTrue(r.getDistanciaRectaKm() > 250 && r.getDistanciaRectaKm() < 300);
        assertEquals("Seleccione dos ciudades distintas", c.comparar(uio, uio).getMensaje());
        assertEquals("Seleccione dos ciudades distintas", c.comparar(null, gye).getMensaje());
    }

    @Test
    public void oficinasPorDistanciaConPuntoYPorNombreSinPunto() {
        Oficina norte = oficina(1, "Viajecitos Quito Norte", -0.1700, -78.4800);
        Oficina aeropuerto = oficina(2, "Aeropuerto Mariscal Sucre", -0.1250, -78.3580);
        Oficina guayaquil = oficina(3, "Viajecitos Guayaquil", -2.1900, -79.8800);
        Oficina sinCoordenadas = oficina(4, "Sin ubicación", Double.NaN, Double.NaN);
        List<Oficina> lista = Arrays.asList(guayaquil, norte, aeropuerto, sinCoordenadas);

        List<OficinaUbicada> cerca = RutasLogica.ordenar(lista, -0.18, -78.49);
        assertEquals(3, cerca.size());
        assertEquals(1, cerca.get(0).getOficina().getId());
        assertEquals(3, cerca.get(2).getOficina().getId());
        assertTrue(cerca.get(0).tieneDistancia());

        List<OficinaUbicada> porNombre = RutasLogica.ordenar(lista, Double.NaN, Double.NaN);
        assertEquals(2, porNombre.get(0).getOficina().getId());
        assertFalse(porNombre.get(0).tieneDistancia());
    }

    @Test
    public void coordenadasEscritasConComaOPunto() {
        assertEquals(-0.1807, RutasLogica.leerCoordenada("-0,1807"), 1e-9);
        assertNull(RutasLogica.leerCoordenada("abc"));
        assertFalse(RutasLogica.coordenadasValidas(0.0, 0.0));
        assertFalse(RutasLogica.coordenadasValidas(91.0, 0.5));
        assertTrue(RutasLogica.coordenadasValidas(-2.19, -79.88));
    }

    private static Oficina oficina(int id, String nombre, double lat, double lon) {
        return new Oficina(id, nombre, "Dirección", "UIO", id == 2 ? "AEROPUERTO" : "OFICINA", "", "", lat, lon);
    }

    private static OsrmProveedor proveedor(int estado, String cuerpo) {
        return new OsrmProveedor((url, espera) -> new ClienteHttp.Respuesta(estado, cuerpo));
    }

    private static VueloRepositorio catalogo(List<Vuelo> vuelos) {
        return new VueloRepositorio() {
            @Override
            public Resultado<List<Vuelo>> buscarPorFecha(String o, String d, LocalDate f) {
                return null;
            }

            @Override
            public Resultado<Vuelo> mayorValor(String o, String d, LocalDate f) {
                return null;
            }

            @Override
            public Resultado<List<Vuelo>> catalogo(String o, String d, LocalDate f) {
                return Resultado.ok(vuelos, "");
            }
        };
    }
}
