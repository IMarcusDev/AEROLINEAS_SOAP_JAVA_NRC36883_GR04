package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.Resultado;

import java.util.List;

// revisado y aprobado por Marcos Escobar
/** CompraWebService para Mis viajes: compras del cliente y factura completa de una de ellas. */
public interface CompraRepositorio {

    Resultado<List<Factura>> misCompras(String token);

    Resultado<Factura> factura(String token, long numeroFactura);
}
