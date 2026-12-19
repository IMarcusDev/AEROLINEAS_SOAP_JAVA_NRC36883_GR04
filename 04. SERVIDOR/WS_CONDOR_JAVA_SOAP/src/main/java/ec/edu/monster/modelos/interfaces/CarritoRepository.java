package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.PasajeroCarrito;
import ec.edu.monster.modelos.data.Retencion;
import ec.edu.monster.modelos.data.VueloCarrito;
import ec.edu.monster.modelos.dto.AsientoDTO;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

// revisado y aprobado por Marcos Escobar
// Todas las operaciones usan la conexión del controlador, que controla la transacción.
public interface CarritoRepository {
    void crear(Connection conexion, Carrito carrito) throws SQLException;

    // Bloquea la fila del carrito con FOR UPDATE; devuelve null si no existe.
    Carrito bloquear(Connection conexion, String idCarrito) throws SQLException;

    List<String> listarAbiertos(Connection conexion, int idCliente) throws SQLException;

    void actualizar(Connection conexion, Carrito carrito) throws SQLException;

    // Vuelo con su avión; null si no existe.
    VueloCarrito buscarVuelo(Connection conexion, int idVuelo) throws SQLException;

    // Tramos en orden 1 a 4.
    List<VueloCarrito> listarTramos(Connection conexion, String idCarrito) throws SQLException;

    void agregarTramo(Connection conexion, String idCarrito, int orden, int idVuelo) throws SQLException;

    // Quita el tramo y renumera los siguientes para que el orden siga continuo.
    void quitarTramo(Connection conexion, String idCarrito, int idVuelo) throws SQLException;

    List<PasajeroCarrito> listarPasajeros(Connection conexion, String idCarrito) throws SQLException;

    void guardarPasajeros(Connection conexion, String idCarrito, List<PasajeroCarrito> pasajeros) throws SQLException;

    List<Retencion> listarRetenciones(Connection conexion, String idCarrito) throws SQLException;

    // Borra las retenciones del carrito en un vuelo, o en todos si idVuelo es null.
    void borrarRetenciones(Connection conexion, String idCarrito, Integer idVuelo) throws SQLException;

    void borrarRetencionesVencidas(Connection conexion, int idVuelo, LocalDateTime ahora) throws SQLException;

    // Bloquea con FOR UPDATE, en orden de código, los asientos que existen en el vuelo.
    List<AsientoDTO> bloquearAsientos(Connection conexion, int idVuelo, List<String> codigos) throws SQLException;

    // Códigos vendidos o retenidos por otro carrito con una retención vigente.
    List<String> asientosTomados(Connection conexion, int idVuelo, List<String> codigos, String idCarrito,
            LocalDateTime ahora) throws SQLException;

    // La llave primaria (vuelo, asiento) rechaza con el error 1062 un asiento ya retenido.
    void insertarRetencion(Connection conexion, String idCarrito, Retencion retencion) throws SQLException;

    void extenderRetenciones(Connection conexion, String idCarrito, LocalDateTime vence) throws SQLException;

    // Mapa del vuelo con el estado de cada asiento visto desde el carrito (null para el mapa público).
    List<AsientoDTO> mapa(Connection conexion, int idVuelo, String idCarrito, LocalDateTime ahora) throws SQLException;
}
