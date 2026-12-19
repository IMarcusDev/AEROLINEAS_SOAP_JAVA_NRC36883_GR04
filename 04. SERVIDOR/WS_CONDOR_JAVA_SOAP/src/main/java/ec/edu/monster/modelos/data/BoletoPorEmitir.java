package ec.edu.monster.modelos.data;

import ec.edu.monster.modelos.dto.DetalleFacturaDTO;

// revisado y aprobado por Marcos Escobar
// Boleto que se va a emitir para un pasajero en un tramo, con su línea de precio.
public record BoletoPorEmitir(int numeroPasajero, int idVuelo, String asiento, DetalleFacturaDTO precio) {
}
