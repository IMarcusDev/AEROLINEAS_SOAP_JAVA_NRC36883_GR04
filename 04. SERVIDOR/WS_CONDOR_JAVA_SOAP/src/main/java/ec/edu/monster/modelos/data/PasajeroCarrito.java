package ec.edu.monster.modelos.data;

import java.time.LocalDate;

// revisado y aprobado por Marcos Escobar
// Pasajero de un carrito. Acompanante es el número del adulto con el que viaja un infante.
public record PasajeroCarrito(int numero, String nombres, String tipoDocumento, String numeroDocumento,
        LocalDate fechaNacimiento, String tipoPasajero, Integer acompanante, boolean esTitular) {
    public boolean llevaAsiento() {
        return !"INFANTE".equals(tipoPasajero);
    }
}
