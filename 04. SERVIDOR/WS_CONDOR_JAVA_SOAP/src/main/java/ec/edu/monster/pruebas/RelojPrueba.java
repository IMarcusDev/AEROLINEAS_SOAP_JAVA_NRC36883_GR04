package ec.edu.monster.pruebas;

import ec.edu.monster.servicios.Validaciones;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

// revisado y aprobado por Marcos Escobar
// Reloj que la prueba adelanta a mano para comprobar el vencimiento de las retenciones.
final class RelojPrueba extends Clock {
    private volatile Instant instante;

    RelojPrueba(LocalDateTime inicio) {
        instante = inicio.atZone(Validaciones.ZONA).toInstant();
    }

    void avanzar(Duration tiempo) {
        instante = instante.plus(tiempo);
    }

    @Override
    public ZoneId getZone() {
        return Validaciones.ZONA;
    }

    @Override
    public Clock withZone(ZoneId zona) {
        return this;
    }

    @Override
    public Instant instant() {
        return instante;
    }
}
