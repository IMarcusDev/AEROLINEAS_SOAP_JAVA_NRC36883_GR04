package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.FormularioPasajero;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sugerencia;
import ec.edu.monster.modelos.enums.FormaPago;

import java.util.List;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/** CarritoWebService: las 11 operaciones de la compra de varios pasajeros y varios vuelos. */
public interface CarritoRepositorio {

    Resultado<Carrito> crear(String token);

    Resultado<Carrito> agregarTramo(String token, String idCarrito, int idVuelo);

    Resultado<Carrito> quitarTramo(String token, String idCarrito, int idVuelo);

    Resultado<Carrito> registrarPasajeros(String token, String idCarrito, List<FormularioPasajero> pasajeros);

    Resultado<MapaAvion> mapa(String token, String idCarrito, int idVuelo);

    Resultado<Sugerencia> sugerir(String token, String idCarrito, int idVuelo, boolean incluirPreferente);

    /** Envía el asiento de cada pasajero con asiento de ese vuelo (el servidor exige la lista completa). */
    Resultado<Carrito> asignar(String token, String idCarrito, int idVuelo, Map<Integer, String> asignaciones);

    Resultado<Carrito> extender(String token, String idCarrito);

    Resultado<Carrito> consultar(String token, String idCarrito);

    Resultado<Factura> pagar(String token, String idCarrito, FormaPago formaPago, int plazoMeses,
                             String monedaReferencia, String claveIdempotencia);

    Resultado<Carrito> cancelar(String token, String idCarrito);
}
