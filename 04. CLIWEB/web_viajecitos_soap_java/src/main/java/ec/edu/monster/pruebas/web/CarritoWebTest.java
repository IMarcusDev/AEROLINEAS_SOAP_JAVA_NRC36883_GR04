package ec.edu.monster.pruebas.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.controladores.CarritoWeb;
import ec.edu.monster.filtros.AuthFilter;
import ec.edu.monster.modelos.data.Asiento;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.FormularioPasajero;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.Pasajero;
import ec.edu.monster.modelos.data.Tramo;
import ec.edu.monster.modelos.enums.EstadoAsiento;
import ec.edu.monster.modelos.enums.TipoDocumento;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.pruebas.apoyo.Datos;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/** Pruebas de T6c: pasajeros, mapa de cabina, retención, extensión y permisos de /carrito. */
class CarritoWebTest {

    @Test
    void leePasajerosConTitularEInfante() {
        Map<String, String> p = Map.ofEntries(
                Map.entry("titular_0", "1"),
                Map.entry("nacimiento_0", "1990-05-10"),
                Map.entry("nombres_1", "Emilia Torres"),
                Map.entry("tipoDoc_1", "PASAPORTE"),
                Map.entry("documento_1", "ab12345"),
                Map.entry("nacimiento_1", "2026-01-15"),
                Map.entry("acompanante_1", "1"));

        List<FormularioPasajero> lista = CarritoWeb.leerPasajeros(2, p::get);
        assertEquals(2, lista.size());
        assertTrue(lista.get(0).esTitular());
        assertEquals(LocalDate.of(1990, 5, 10), lista.get(0).getFechaNacimiento());
        assertFalse(lista.get(1).esTitular());
        assertEquals("Emilia Torres", lista.get(1).getNombres());
        assertEquals(TipoDocumento.PASAPORTE, lista.get(1).getTipoDocumento());
        assertEquals("AB12345", lista.get(1).getNumeroDocumento());
        assertEquals(1, lista.get(1).getAcompanante());
    }

    @Test
    void leeAsignacionesYNormalizaCodigoDeAsiento() {
        Pasajero adulto = new Pasajero(1, "Ana", "CEDULA", "1710034065",
                LocalDate.of(1990, 1, 1), TipoPasajero.ADULTO, null, true);
        Pasajero infante = new Pasajero(2, "Emi", "CEDULA", "1710034066",
                LocalDate.of(2026, 1, 1), TipoPasajero.INFANTE, 1, false);
        Carrito carrito = new Carrito("c1", Carrito.ABIERTO, null, 0, false,
                List.of(new Tramo(1, Datos.vuelo(3, "CO103", "178.00", 120), Map.of())),
                List.of(adulto, infante), "ana", 1, List.of(),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, "");

        Map<String, String> map = Map.of("asiento_1", " 7e ", "asiento_2", "1A");
        Map<Integer, String> leidas = CarritoWeb.leerAsignaciones(carrito, map::get);
        assertEquals(Map.of(1, "7E"), leidas);
    }

    @Test
    void construyeFilasConPasilloAlasSalidaYPreferente() {
        List<Asiento> asientos = List.of(
                new Asiento("1A", "PREFERENTE", EstadoAsiento.LIBRE, 1, "A", false, true, null),
                new Asiento("1D", "PREFERENTE", EstadoAsiento.OCUPADO, 1, "D", false, false, null),
                new Asiento("12A", "ECONOMICA", EstadoAsiento.LIBRE, 12, "A", true, true, null),
                new Asiento("12D", "ECONOMICA", EstadoAsiento.RETENIDO, 12, "D", true, false, null));
        MapaAvion mapa = new MapaAvion(3, "A320", 12, "ABCDEF", 'C', 10, 15, Set.of(12), 4,
                new BigDecimal("0.30"), asientos);

        List<CarritoWeb.FilaMapa> filas = CarritoWeb.construirFilas(mapa);
        assertEquals(2, filas.size());

        CarritoWeb.FilaMapa f1 = filas.get(0);
        assertEquals(1, f1.getNumero());
        assertTrue(f1.isPreferente());
        assertFalse(f1.isEmergencia());
        assertFalse(f1.isAla());
        assertEquals(List.of("1A"), f1.getIzquierda().stream().map(Asiento::getCodigo).toList());
        assertEquals(List.of("1D"), f1.getDerecha().stream().map(Asiento::getCodigo).toList());

        CarritoWeb.FilaMapa f12 = filas.get(1);
        assertEquals(12, f12.getNumero());
        assertFalse(f12.isPreferente());
        assertTrue(f12.isEmergencia());
        assertTrue(f12.isAla());
    }

    @Test
    void evaluaExtensionYDestinoAlRetomar() {
        LocalDateTime vence = LocalDateTime.of(2026, 12, 20, 10, 10);
        Tramo tramo = new Tramo(1, Datos.vuelo(3, "CO103", "178.00", 120), Map.of());
        Pasajero adulto = new Pasajero(1, "Ana", "CEDULA", "1710034065",
                LocalDate.of(1990, 1, 1), TipoPasajero.ADULTO, null, true);

        Carrito sinPasajeros = new Carrito("c1", Carrito.ABIERTO, null, 0, false,
                List.of(tramo), List.of(), "ana", 0, List.of(),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, "");
        assertEquals("/carrito?paso=pasajeros", CarritoWeb.destinoRetomar(sinPasajeros));

        Carrito retenido = new Carrito("c1", Carrito.ABIERTO, vence, 180, false,
                List.of(tramo), List.of(adulto), "ana", 1, List.of(),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, "");
        assertEquals("/carrito?paso=asientos", CarritoWeb.destinoRetomar(retenido));
        assertTrue(CarritoWeb.puedeExtender(retenido, 180));
        assertFalse(CarritoWeb.puedeExtender(retenido, 181));
        assertFalse(CarritoWeb.puedeExtender(retenido, 0));

        Carrito extendido = new Carrito("c1", Carrito.ABIERTO, vence, 120, true,
                List.of(tramo), List.of(adulto), "ana", 1, List.of(),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, true, "");
        assertFalse(CarritoWeb.puedeExtender(extendido, 120));
        assertEquals("/carrito?paso=pago", CarritoWeb.destinoRetomar(extendido));
        assertEquals("/vuelos", CarritoWeb.destinoRetomar(null));
    }

    @Test
    void validaDestinoLoginYPermisoDeCarrito() {
        assertTrue(AuthFilter.permitido("/carrito", "CLIENTE"));
        assertFalse(AuthFilter.permitido("/carrito", "EMPLEADO"));
        assertEquals("/carrito?ida=3&regreso=15", CarritoWeb.destinoCarrito("3", "15"));
        assertEquals("/carrito?ida=3", CarritoWeb.destinoCarrito("3", null));
        assertNull(CarritoWeb.destinoCarrito("abc", null));
        assertNull(CarritoWeb.destinoCarrito("0", null));
    }
}
