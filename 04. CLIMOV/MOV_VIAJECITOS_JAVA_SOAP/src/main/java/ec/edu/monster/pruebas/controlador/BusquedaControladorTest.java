package ec.edu.monster.pruebas.controlador;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResultadoBusqueda;
import ec.edu.monster.modelos.data.SolicitudBusqueda;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.modelos.interfaces.VueloRepositorio;
import ec.edu.monster.pruebas.apoyo.Datos;
import ec.edu.monster.servicios.CatalogoServicio;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

// revisado y aprobado por Marcos Escobar
public class BusquedaControladorTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 18);
    private static final LocalDate VIAJE = LocalDate.of(2026, 12, 20);

    @Test
    public void validacionesDelBuscadorEnOrden() {
        BusquedaControlador c = controlador(repositorio(null, null, null));
        ConteoPasajeros uno = ConteoPasajeros.unAdulto();
        assertEquals("Seleccione las ciudades de origen y destino",
                c.validar(new SolicitudBusqueda(null, "GYE", VIAJE, null, uno)).getMensaje());
        assertEquals("Seleccione las ciudades de origen y destino",
                c.validar(new SolicitudBusqueda("UIO", " ", VIAJE, null, uno)).getMensaje());
        assertEquals("La ciudad de origen y destino deben ser distintas",
                c.validar(new SolicitudBusqueda("UIO", "uio", VIAJE, null, uno)).getMensaje());
        assertEquals("Ingrese una fecha de viaje válida",
                c.validar(new SolicitudBusqueda("UIO", "GYE", null, null, uno)).getMensaje());
        assertEquals("La fecha de viaje no puede ser pasada",
                c.validar(new SolicitudBusqueda("UIO", "GYE", HOY.minusDays(1), null, uno)).getMensaje());
        assertEquals("Los vuelos deben estar en orden de fecha",
                c.validar(new SolicitudBusqueda("UIO", "GYE", VIAJE, VIAJE.minusDays(1), uno)).getMensaje());
        assertEquals("Cada infante debe viajar con un adulto distinto",
                c.validar(new SolicitudBusqueda("UIO", "GYE", VIAJE, null, new ConteoPasajeros(1, 0, 2))).getMensaje());
        assertTrue(c.validar(new SolicitudBusqueda("UIO", "GYE", HOY, HOY, uno)).isValido());
    }

    @Test
    public void elMayorValorVieneDeObtenerVueloMayorValorYElRestoQuedaEnOrden() {
        Vuelo co103 = Datos.vuelo(3, "CO103", "178.00", 89);
        Vuelo co102 = Datos.vuelo(2, "CO102", "132.50", 0);
        Vuelo co101 = Datos.vuelo(1, "CO101", "89.00", 120);
        BusquedaControlador c = controlador(repositorio(
                Resultado.ok(Arrays.asList(co103, co102, co101), ""), Resultado.ok(co103, ""), null));

        Resultado<ResultadoBusqueda> r = c.buscarTramo("UIO", "GYE", VIAJE);

        assertTrue(r.isExito());
        assertEquals(3, r.getDatos().getMayorValor().getId());
        assertEquals(Arrays.asList(co102, co101), r.getDatos().getOtros());
        assertFalse(r.getDatos().sinVuelos());
    }

    @Test
    public void siTodosEstanAgotadosNoHayDestacadoPeroSeMuestranLosVuelos() {
        Vuelo lleno = Datos.vuelo(12, "CO112", "150.00", 0);
        BusquedaControlador c = controlador(repositorio(Resultado.ok(Collections.singletonList(lleno), ""),
                Resultado.error("Vuelo no Disponible"), null));

        ResultadoBusqueda r = c.buscarTramo("UIO", "OCC", VIAJE).getDatos();

        assertNull(r.getMayorValor());
        assertEquals(1, r.getOtros().size());
        assertEquals("Vuelo no Disponible", BusquedaControlador.motivoNoElegible(lleno, ConteoPasajeros.unAdulto()));
    }

    @Test
    public void sinVuelosElDiaSeSugierenLasFechasFuturasDisponiblesDeLaRuta() {
        List<Vuelo> catalogo = Arrays.asList(
                Datos.vuelo(1, "CO101", "89.00", 10, "VENCIDO", LocalDateTime.of(2026, 12, 10, 7, 0)),
                Datos.vuelo(2, "CO102", "89.00", 0, "AGOTADO", LocalDateTime.of(2026, 12, 21, 7, 0)),
                Datos.vuelo(3, "CO103", "89.00", 10, "DISPONIBLE", LocalDateTime.of(2026, 12, 23, 7, 0)),
                Datos.vuelo(4, "CO104", "89.00", 10, "DISPONIBLE", LocalDateTime.of(2026, 12, 22, 9, 0)),
                Datos.vuelo(5, "CO105", "89.00", 10, "DISPONIBLE", LocalDateTime.of(2026, 12, 22, 18, 0)));
        BusquedaControlador c = controlador(repositorio(Resultado.error("Vuelo no Disponible"), null,
                Resultado.ok(catalogo, "")));

        Resultado<ResultadoBusqueda> r = c.buscarTramo("GPS", "GYE", VIAJE);

        assertTrue(r.isExito());
        assertEquals("Vuelo no Disponible", r.getMensaje());
        assertTrue(r.getDatos().sinVuelos());
        assertEquals(Arrays.asList(LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 23)),
                r.getDatos().getFechasConVuelos());
    }

    @Test
    public void unErrorDeRedSePropagaConSuMensaje() {
        BusquedaControlador c = controlador(repositorio(Resultado.error("No se pudo conectar con el servidor."), null, null));
        Resultado<ResultadoBusqueda> r = c.buscarTramo("UIO", "GYE", VIAJE);
        assertFalse(r.isExito());
        assertEquals("No se pudo conectar con el servidor.", r.getMensaje());
    }

    @Test
    public void elCatalogoSoloMuestraSalidasDisponiblesYFiltraPorCiudadFechaOVuelo() {
        LocalDateTime salida = VIAJE.atTime(7, 0);
        Vuelo libre = Datos.vuelo(1, "CO101", "89.00", 10, "DISPONIBLE", salida);
        List<Vuelo> vuelos = Arrays.asList(libre,
                Datos.vuelo(2, "CO102", "89.00", 0, "AGOTADO", salida),
                Datos.vuelo(3, "CO103", "89.00", 10, "NO_DISPONIBLE", salida),
                Datos.vuelo(4, "CO104", "89.00", 10, "VENCIDO", HOY.minusDays(1).atTime(7, 0)));
        CatalogoServicio catalogo = new CatalogoServicio();
        catalogo.guardarCiudades(Collections.singletonList(Datos.ciudad("GYE", "Guayaquíl", -2.15, -79.88)));
        BusquedaControlador c = new BusquedaControlador(repositorio(null, null, Resultado.ok(vuelos, "")),
                null, catalogo, Datos.RELOJ);

        List<Vuelo> disponibles = c.vuelosDisponibles().getDatos();
        assertEquals(Collections.singletonList(libre), disponibles);
        assertEquals(disponibles, c.filtrarVuelos(disponibles, "guayaquil 20/12/2026 co101"));
        assertTrue(c.filtrarVuelos(disponibles, "CO102").isEmpty());
        assertEquals(disponibles, c.filtrarVuelos(disponibles, ""));
    }

    @Test
    public void unVueloConMenosAsientosQuePasajerosNoSePuedeElegir() {
        Vuelo casiLleno = Datos.vuelo(3, "CO103", "178.00", 2);
        assertEquals("No hay asientos suficientes en este vuelo",
                BusquedaControlador.motivoNoElegible(casiLleno, new ConteoPasajeros(2, 1, 0)));
        // Los infantes viajan en brazos y no ocupan asiento.
        assertNull(BusquedaControlador.motivoNoElegible(casiLleno, new ConteoPasajeros(2, 0, 2)));
    }

    @Test
    public void filtrarCiudadesSinDistinguirTildesNiMayusculas() {
        List<ec.edu.monster.modelos.data.Ciudad> ciudades = Arrays.asList(
                Datos.ciudad("UIO", "Quito", -0.12, -78.35), Datos.ciudad("GPS", "Galápagos", -0.45, -90.26));
        assertEquals(1, BusquedaControlador.filtrar(ciudades, "galapagos").size());
        assertEquals(1, BusquedaControlador.filtrar(ciudades, "uio").size());
        assertEquals(2, BusquedaControlador.filtrar(ciudades, "").size());
    }

    private static BusquedaControlador controlador(VueloRepositorio vuelos) {
        return new BusquedaControlador(vuelos, null, new CatalogoServicio(), Datos.RELOJ);
    }

    private static VueloRepositorio repositorio(Resultado<List<Vuelo>> lista, Resultado<Vuelo> mayor,
                                                Resultado<List<Vuelo>> catalogo) {
        return new VueloRepositorio() {
            @Override
            public Resultado<List<Vuelo>> buscarPorFecha(String origen, String destino, LocalDate fecha) {
                return lista;
            }

            @Override
            public Resultado<Vuelo> mayorValor(String origen, String destino, LocalDate fecha) {
                return mayor;
            }

            @Override
            public Resultado<List<Vuelo>> catalogo(String origen, String destino, LocalDate fecha) {
                return catalogo;
            }
        };
    }
}
