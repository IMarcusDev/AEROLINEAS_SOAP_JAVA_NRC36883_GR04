package ec.edu.monster.modelos.data;

import java.time.Instant;

public record Sesion(int idUsuario, String usuario, String tipo, Instant vencimiento) {
}
