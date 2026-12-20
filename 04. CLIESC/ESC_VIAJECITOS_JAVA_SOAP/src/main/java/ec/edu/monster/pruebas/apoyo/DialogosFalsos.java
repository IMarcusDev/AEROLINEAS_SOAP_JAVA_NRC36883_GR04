package ec.edu.monster.pruebas.apoyo;

import ec.edu.monster.vista.base.Dialogos;
import java.awt.Component;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Diálogos sin ventanas: guardan lo que se mostró y responden con lo que la prueba dejó preparado. */
public class DialogosFalsos implements Dialogos {

    private final List<String> mostrados = new ArrayList<>();
    private final Deque<Boolean> confirmaciones = new ArrayDeque<>();
    private final Deque<Integer> elecciones = new ArrayDeque<>();

    /** Próximas respuestas de confirmar; sin respuestas preparadas, se acepta. */
    public DialogosFalsos confirmar(Boolean... respuestas) {
        confirmaciones.addAll(List.of(respuestas));
        return this;
    }

    /** Índices de las próximas opciones elegidas; sin respuestas, se cierra la ventana (null). */
    public DialogosFalsos elegir(Integer... indices) {
        elecciones.addAll(List.of(indices));
        return this;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public boolean confirmar(Component padre, String titulo, String mensaje) {
        mostrados.add(titulo + ": " + mensaje);
        return confirmaciones.isEmpty() || confirmaciones.poll();
    }

    @Override
    public void mensaje(Component padre, String titulo, String mensaje) {
        mostrados.add(titulo + ": " + mensaje);
    }

    @Override
    public <T> T elegir(Component padre, String titulo, String mensaje, List<T> opciones) {
        mostrados.add(titulo + ": " + mensaje);
        Integer i = elecciones.poll();
        return i == null ? null : opciones.get(i);
    }

    /** Todo lo mostrado, como «título: mensaje». */
    public List<String> mostrados() {
        return mostrados;
    }

    public String ultimo() {
        return mostrados.isEmpty() ? null : mostrados.get(mostrados.size() - 1);
    }
}
