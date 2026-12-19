package ec.edu.monster.pruebas;

import ec.edu.monster.modelos.data.Avion;
import ec.edu.monster.modelos.data.PasajeroCarrito;
import ec.edu.monster.modelos.dto.AsientoDTO;
import ec.edu.monster.modelos.dto.AsignacionAsientoDTO;
import ec.edu.monster.modelos.dto.SugerenciaDTO;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.SugerenciaService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

// revisado y aprobado por Marcos Escobar
// En el A320 el centro de las alas está entre las filas 10 y 18 (fila 14), las filas 1 a 4 son preferentes
// y las 12 y 13 son de emergencia. El pasillo está entre C y D.
class SugerenciaServiceTest {
    private static final Avion A320 = BaseEnMemoria.A320;

    @Test
    void grupoDeUnoVaEnElCentroDeLasAlas() {
        SugerenciaDTO sugerencia = SugerenciaService.sugerir(A320, BaseEnMemoria.mapaVacio(A320), adultos(1), false);
        assertEquals(Map.of(1, "14A"), asientos(sugerencia));
        assertTrue(sugerencia.juntos);
        assertNull(sugerencia.aviso);
    }

    @Test
    void grupoDeTresQuedaJuntoSinCruzarElPasillo() {
        SugerenciaDTO sugerencia = SugerenciaService.sugerir(A320, BaseEnMemoria.mapaVacio(A320), adultos(3), false);
        assertEquals(Map.of(1, "14A", 2, "14B", 3, "14C"), asientos(sugerencia));
    }

    @Test
    void grupoDeCuatroConNinosTieneUnAdultoAlLadoDeCadaNino() {
        List<PasajeroCarrito> familia = List.of(persona(1, "ADULTO"), persona(2, "ADULTO"), persona(3, "NINO"),
                persona(4, "NINO"));
        SugerenciaDTO sugerencia = SugerenciaService.sugerir(A320, BaseEnMemoria.mapaVacio(A320), familia, false);
        assertEquals(Map.of(1, "14B", 2, "14D", 3, "14A", 4, "14C"), asientos(sugerencia));
        assertTrue(sugerencia.juntos);
    }

    @Test
    void ningunNinoNiAdultoConInfanteVaEnEmergencia() {
        List<AsientoDTO> mapa = ocupar(BaseEnMemoria.mapaVacio(A320),
                a -> !(a.fila == 13 || a.fila == 25 && "ABC".contains(a.letra)));
        List<PasajeroCarrito> grupo = List.of(persona(1, "ADULTO"), persona(2, "NINO"),
                new PasajeroCarrito(3, "Bebé", "CEDULA", "1751234566", LocalDate.of(2026, 3, 1), "INFANTE", 1, false));
        SugerenciaDTO sugerencia = SugerenciaService.sugerir(A320, mapa, grupo, false);
        assertEquals(Map.of(1, "25B", 2, "25A"), asientos(sugerencia));
    }

    @Test
    void conElAvionCasiLlenoReparteAlGrupoConAviso() {
        Set<String> libres = Set.of("5A", "9F", "20C", "25D");
        List<AsientoDTO> mapa = ocupar(BaseEnMemoria.mapaVacio(A320), a -> !libres.contains(a.codigo));
        SugerenciaDTO sugerencia = SugerenciaService.sugerir(A320, mapa, adultos(3), false);
        assertEquals(Set.of("9F", "20C", "5A"), Set.copyOf(asientos(sugerencia).values()));
        assertFalse(sugerencia.juntos);
        assertEquals("No hay 3 asientos juntos; le sugerimos la mejor ubicación disponible", sugerencia.aviso);
    }

    @Test
    void usaPreferentesSoloSiLosPideOSiNoHayOtros() {
        List<AsientoDTO> mapa = ocupar(BaseEnMemoria.mapaVacio(A320), a -> a.fila > 4 && !a.codigo.equals("30F"));
        assertEquals(Map.of(1, "30F"), asientos(SugerenciaService.sugerir(A320, mapa, adultos(1), false)));
        assertEquals(Map.of(1, "4A", 2, "4B"), asientos(SugerenciaService.sugerir(A320, mapa, adultos(2), false)));
    }

    @Test
    void conElAvionLlenoNoHaySugerencia() {
        List<AsientoDTO> mapa = ocupar(BaseEnMemoria.mapaVacio(A320), a -> true);
        ErrorNegocio error = assertThrows(ErrorNegocio.class,
                () -> SugerenciaService.sugerir(A320, mapa, adultos(1), true));
        assertEquals("No hay asientos suficientes en este vuelo", error.getMessage());
    }

    @Test
    void respondeEnMenosDeCienMilisegundos() {
        List<PasajeroCarrito> nueve = new ArrayList<>();
        for (int i = 1; i <= 9; i++) {
            nueve.add(persona(i, i <= 5 ? "ADULTO" : "NINO"));
        }
        List<List<AsientoDTO>> mapas = List.of(BaseEnMemoria.mapaVacio(A320),
                ocupar(BaseEnMemoria.mapaVacio(A320), a -> (a.fila + a.letra.charAt(0)) % 2 == 0),
                ocupar(BaseEnMemoria.mapaVacio(A320), a -> "DEF".contains(a.letra)),
                ocupar(BaseEnMemoria.mapaVacio(A320), a -> (a.fila * 7 + a.letra.charAt(0)) % 3 == 0));
        for (List<AsientoDTO> mapa : mapas) {
            SugerenciaService.sugerir(A320, mapa, nueve, false);
        }
        for (List<AsientoDTO> mapa : mapas) {
            long inicio = System.nanoTime();
            SugerenciaDTO sugerencia = SugerenciaService.sugerir(A320, mapa, nueve, false);
            long milisegundos = (System.nanoTime() - inicio) / 1_000_000;
            assertTrue(milisegundos < 100, "Tardó " + milisegundos + " ms");
            assertEquals(9, sugerencia.asignaciones.size());
            assertEquals(9, Set.copyOf(asientos(sugerencia).values()).size());
        }
    }

    private static Map<Integer, String> asientos(SugerenciaDTO sugerencia) {
        return sugerencia.asignaciones.stream()
                .collect(Collectors.toMap(a -> a.numeroPasajero, (AsignacionAsientoDTO a) -> a.codigoAsiento));
    }

    private static List<AsientoDTO> ocupar(List<AsientoDTO> mapa, Predicate<AsientoDTO> ocupado) {
        for (AsientoDTO asiento : mapa) {
            if (ocupado.test(asiento)) {
                asiento.estado = "OCUPADO";
                asiento.ocupado = true;
            }
        }
        return mapa;
    }

    private static List<PasajeroCarrito> adultos(int cantidad) {
        List<PasajeroCarrito> lista = new ArrayList<>();
        for (int i = 1; i <= cantidad; i++) {
            lista.add(persona(i, "ADULTO"));
        }
        return lista;
    }

    private static PasajeroCarrito persona(int numero, String tipo) {
        LocalDate nacimiento = "NINO".equals(tipo) ? LocalDate.of(2018, 3, 1) : LocalDate.of(1985, 1, 1);
        return new PasajeroCarrito(numero, "Pasajero " + numero, "PASAPORTE", "EC" + (1000000 + numero), nacimiento,
                tipo, null, false);
    }
}
