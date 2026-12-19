package ec.edu.monster.pruebas;

import ec.edu.monster.controladores.VueloController;
import ec.edu.monster.modelos.dto.AsientoDTO;
import ec.edu.monster.modelos.dto.VueloDTO;
import ec.edu.monster.modelos.interfaces.VueloRepository;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.ws.VueloWebService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VueloControllerTest {
    private final VueloController vuelos = new VueloController(new VueloRepository() {
        @Override
        // revisado y aprobado por Marcos Escobar
        // UIO-GYE tiene asientos en los dos vuelos, GYE-UIO tiene agotado el más caro y CUE-UIO ambos.
        public List<VueloDTO> buscar(String origen, String destino, LocalDate fecha) {
            String ruta = origen + "-" + destino;
            if (!List.of("UIO-GYE", "GYE-UIO", "CUE-UIO").contains(ruta)) {
                return List.of();
            }
            VueloDTO caro = new VueloDTO();
            caro.valor = new BigDecimal("180.00");
            caro.asientosLibres = "UIO-GYE".equals(ruta) ? 12 : 0;
            VueloDTO barato = new VueloDTO();
            barato.valor = new BigDecimal("95.00");
            barato.asientosLibres = "CUE-UIO".equals(ruta) ? 0 : 40;
            return List.of(caro, barato);
        }

        @Override
        public List<VueloDTO> listarCatalogo(String origen, String destino, LocalDate fecha) {
            assertEquals("UIO", origen);
            assertNull(destino);
            assertEquals(LocalDate.of(2020, 1, 10), fecha);
            VueloDTO vencido = new VueloDTO();
            vencido.situacion = "VENCIDO";
            return List.of(vencido);
        }

        @Override
        public List<AsientoDTO> listarAsientos(int idVuelo) {
            return List.of();
        }
    });

    @Test
    void devuelveElVueloDeMayorValor() throws Exception {
        VueloDTO resultado = vuelos.mayorValor("uio", "GYE", null);
        assertEquals(new BigDecimal("180.00"), resultado.valor);
    }

    @Test
    void devuelveElMensajeExactoCuandoNoHayVuelo() {
        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> vuelos.mayorValor("GPS", "GYE", null));
        assertEquals("Vuelo no Disponible", error.getMessage());
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void elMayorValorExcluyeLosVuelosAgotados() throws Exception {
        assertEquals(new BigDecimal("95.00"), vuelos.mayorValor("GYE", "UIO", null).valor);
        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> vuelos.mayorValor("CUE", "UIO", null));
        assertEquals("Vuelo no Disponible", error.getMessage());
    }

    @Test
    void rechazaRutaConLaMismaCiudad() {
        assertThrows(ErrorNegocio.class, () -> vuelos.buscar("uio", "UIO", null));
    }

    @Test
    void soapRespondeErrorDeValidacionSinAccederALaBase() {
        var respuesta = new VueloWebService().buscarVuelosPorFecha("UIO", "GYE", "2026-30-30");
        assertEquals("ERROR", respuesta.estado.name());
        assertEquals("Ingrese la fecha en formato AAAA-MM-DD", respuesta.mensaje);
    }

    @Test
    void elCatalogoAceptaUnaFechaPasadaYUnSoloCodigoDeCiudad() throws Exception {
        assertEquals("VENCIDO", vuelos.listarCatalogo("uio", "", "2020-01-10").get(0).situacion);
    }
}
