package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.CiudadDTO;
import ec.edu.monster.modelos.dto.OficinaDTO;
import ec.edu.monster.modelos.interfaces.CiudadRepository;
import ec.edu.monster.modelos.repositorios.CiudadImplRepository;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.TokenService;
import ec.edu.monster.servicios.Validaciones;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

public final class CiudadController {
    private static final CiudadRepository CIUDADES = new CiudadImplRepository();

    private CiudadController() {
    }

    public static List<CiudadDTO> listarCiudades() throws SQLException {
        return CIUDADES.listarCiudades();
    }

    public static List<OficinaDTO> listarOficinas(String token, boolean soloActivas) throws SQLException {
        if (!soloActivas) {
            TokenService.validarTipo(token, "EMPLEADO");
        }
        return CIUDADES.listarOficinas(soloActivas);
    }

    public static OficinaDTO guardar(String token, OficinaDTO oficina, boolean nueva) throws SQLException {
        TokenService.validarTipo(token, "EMPLEADO");
        if (oficina == null || !nueva && oficina.idOficina <= 0) {
            throw new ErrorNegocio("Ingrese los datos de la oficina");
        }

        oficina.idOficina = nueva ? 0 : oficina.idOficina;
        oficina.nombre = Validaciones.texto(oficina.nombre, 120, "Nombre");
        oficina.direccion = Validaciones.texto(oficina.direccion, 180, "Dirección");
        oficina.ciudad = Validaciones.codigo(oficina.ciudad);
        oficina.tipo = Validaciones.texto(oficina.tipo, 12, "Tipo").toUpperCase(Locale.ROOT);
        oficina.horario = Validaciones.texto(oficina.horario, 80, "Horario");
        oficina.telefono = Validaciones.texto(oficina.telefono, 25, "Teléfono");
        if (!List.of("OFICINA", "AEROPUERTO").contains(oficina.tipo)) {
            throw new ErrorNegocio("Tipo de oficina no válido");
        }
        if (oficina.latitud == null || oficina.longitud == null
                || oficina.latitud.abs().compareTo(BigDecimal.valueOf(90)) > 0
                || oficina.longitud.abs().compareTo(BigDecimal.valueOf(180)) > 0) {
            throw new ErrorNegocio("Coordenadas no válidas");
        }
        return CIUDADES.guardar(oficina);
    }

    public static OficinaDTO cambiarEstado(String token, int id, String estado) throws SQLException {
        TokenService.validarTipo(token, "EMPLEADO");
        estado = Validaciones.texto(estado, 8, "Estado").toUpperCase(Locale.ROOT);
        if (!List.of("ACTIVA", "INACTIVA").contains(estado)) {
            throw new ErrorNegocio("Estado de oficina no válido");
        }
        return CIUDADES.cambiarEstado(id, estado);
    }
}
