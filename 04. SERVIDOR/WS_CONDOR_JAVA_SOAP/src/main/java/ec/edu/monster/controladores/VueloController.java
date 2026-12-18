package ec.edu.monster.controladores;

import ec.edu.monster.modelos.dto.AsientoDTO;
import ec.edu.monster.modelos.dto.VueloDTO;
import ec.edu.monster.modelos.interfaces.VueloRepository;
import ec.edu.monster.modelos.repositorios.VueloImplRepository;
import ec.edu.monster.servicios.ErrorNegocio;
import ec.edu.monster.servicios.Validaciones;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class VueloController {
    private final VueloRepository vuelos;

    public VueloController() {
        this(new VueloImplRepository());
    }

    public VueloController(VueloRepository vuelos) {
        this.vuelos = vuelos;
    }

    public List<VueloDTO> buscar(String origen, String destino, LocalDate fecha) throws SQLException {
        origen = Validaciones.codigo(origen);
        destino = Validaciones.codigo(destino);
        if (origen.equals(destino)) {
            throw new ErrorNegocio("La ciudad de origen y destino deben ser distintas");
        }
        return vuelos.buscar(origen, destino, fecha);
    }

    public VueloDTO mayorValor(String origen, String destino, LocalDate fecha) throws SQLException {
        List<VueloDTO> encontrados = buscar(origen, destino, fecha);
        if (encontrados.isEmpty()) {
            throw new ErrorNegocio("Vuelo no Disponible");
        }
        return encontrados.get(0);
    }

    public List<VueloDTO> listarCatalogo(String origen, String destino, String fecha) throws SQLException {
        origen = origen == null || origen.isBlank() ? null : Validaciones.codigo(origen);
        destino = destino == null || destino.isBlank() ? null : Validaciones.codigo(destino);
        if (origen != null && origen.equals(destino)) {
            throw new ErrorNegocio("La ciudad de origen y destino deben ser distintas");
        }

        LocalDate dia = null;
        if (fecha != null && !fecha.isBlank()) {
            try {
                dia = LocalDate.parse(Validaciones.texto(fecha, 10, "Fecha de viaje"));
            } catch (DateTimeParseException e) {
                throw new ErrorNegocio("Ingrese la fecha en formato AAAA-MM-DD");
            }
        }
        return vuelos.listarCatalogo(origen, destino, dia);
    }

    public List<AsientoDTO> listarAsientos(int idVuelo) throws SQLException {
        List<AsientoDTO> resultado = vuelos.listarAsientos(idVuelo);
        if (resultado.isEmpty()) {
            throw new ErrorNegocio("Vuelo no Disponible");
        }
        return resultado;
    }
}
