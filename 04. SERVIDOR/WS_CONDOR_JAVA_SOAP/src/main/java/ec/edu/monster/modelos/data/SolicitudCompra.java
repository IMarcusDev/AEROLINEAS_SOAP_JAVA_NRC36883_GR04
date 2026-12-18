package ec.edu.monster.modelos.data;

import ec.edu.monster.modelos.enums.FormaPago;

public record SolicitudCompra(int idCliente, int idVuelo, String asiento, FormaPago formaPago, int plazoMeses,
        String moneda, String clave) {
}
