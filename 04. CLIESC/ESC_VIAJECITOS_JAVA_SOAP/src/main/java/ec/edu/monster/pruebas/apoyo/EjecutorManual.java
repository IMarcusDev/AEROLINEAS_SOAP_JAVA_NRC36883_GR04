package ec.edu.monster.pruebas.apoyo;

import ec.edu.monster.vista.base.Ejecutor;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import java.util.function.Supplier;

// revisado y aprobado por Marcos Escobar
/** Ejecutor que guarda el trabajo hasta que la prueba lo libera, para ver la pantalla mientras procesa. */
public class EjecutorManual implements Ejecutor {

    private final Deque<Runnable> pendientes = new ArrayDeque<>();
    private boolean retener;

    /** Desde ahora el trabajo queda pendiente hasta llamar a liberar. */
    public void retener() {
        retener = true;
    }

    @Override
    public <T> void ejecutar(Supplier<T> trabajo, Consumer<T> alTerminar) {
        Runnable r = () -> alTerminar.accept(trabajo.get());
        if (retener) {
            pendientes.add(r);
        } else {
            r.run();
        }
    }

    public int pendientes() {
        return pendientes.size();
    }

    /** Ejecuta lo pendiente y vuelve a ejecutar de inmediato. */
    public void liberar() {
        retener = false;
        while (!pendientes.isEmpty()) {
            pendientes.poll().run();
        }
    }
}
