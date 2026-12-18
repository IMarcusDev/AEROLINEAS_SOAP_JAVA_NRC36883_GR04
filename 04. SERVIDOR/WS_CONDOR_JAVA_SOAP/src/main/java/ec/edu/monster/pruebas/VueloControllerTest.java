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
        public List<VueloDTO> buscar(String origen, String destino, LocalDate fecha) {
            if (!"UIO".equals(origen) || !"GYE".equals(destino)) {
                return List.of();
            }
            VueloDTO caro = new VueloDTO();
            caro.valor = new BigDecimal("180.00");
            VueloDTO barato = new VueloDTO();
            barato.valor = new BigDecimal("95.00");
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
