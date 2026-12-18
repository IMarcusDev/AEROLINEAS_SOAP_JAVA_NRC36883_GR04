package ec.edu.monster.modelos.data;

import java.time.LocalDateTime;

// revisado y aprobado por Marcos Escobar
// Asiento retenido por un carrito para un pasajero; clase viene de ASIENTOS.
public record Retencion(int idVuelo, String codigoAsiento, int numeroPasajero, LocalDateTime vence, String clase) {
}
