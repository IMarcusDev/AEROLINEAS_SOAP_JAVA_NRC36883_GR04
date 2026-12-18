package ec.edu.monster.modelos.data;

import java.time.LocalDateTime;

// revisado y aprobado por Marcos Escobar
public record Carrito(String idCarrito, int idCliente, String estado, LocalDateTime creado, LocalDateTime vence,
        boolean extendido) {
    public Carrito con(String nuevoEstado, LocalDateTime nuevoVence, boolean nuevoExtendido) {
        return new Carrito(idCarrito, idCliente, nuevoEstado, creado, nuevoVence, nuevoExtendido);
    }
}
