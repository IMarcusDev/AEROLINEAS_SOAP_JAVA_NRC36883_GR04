package ec.edu.monster.modelos.data;

import ec.edu.monster.modelos.dto.VueloDTO;

// revisado y aprobado por Marcos Escobar
// Vuelo con su avión y su estado en la base (PROGRAMADO o CANCELADO).
public record VueloCarrito(VueloDTO vuelo, Avion avion, String estado) {
}
